package com.zaneschepke.wireguardautotunnel.core.helper

import co.touchlab.kermit.Logger
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.AclEntry
import java.nio.file.attribute.AclFileAttributeView
import java.util.concurrent.TimeUnit

/**
 * The IPC key's ACL work done by running `whoami` and `icacls` instead of the native backend. Used
 * only when the backend library can't load, so the IPC key keeps working.
 */
internal object LegacyWindowsAcl {
    private val log = Logger.withTag("LegacyWindowsAcl")
    private val SID_PATTERN = Regex("S-1-\\d+(?:-\\d+)+")

    fun currentUserSid(): String? = runCatching {
        val process =
            ProcessBuilder("whoami", "/user", "/fo", "csv", "/nh").redirectErrorStream(true).start()
        if (!process.waitFor(5, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            return@runCatching null
        }
        if (process.exitValue() != 0) return@runCatching null
        SID_PATTERN.find(process.inputStream.bufferedReader().readText())?.value
    }
        .onFailure { log.w(it) { "Failed to resolve current user SID" } }
        .getOrNull()

    /** Gives [path] only SYSTEM and Administrators read and the user full control. */
    fun setOwnerOnly(path: Path): Boolean {
        val ownerPrincipal =
            currentUserSid()?.let { "*$it" }
                ?: WindowsSid.ownerOf(path)?.let { "*$it" }
                ?: System.getProperty("user.name")
        return try {
            val process =
                ProcessBuilder(
                        "icacls",
                        path.toString(),
                        "/inheritance:r",
                        "/grant:r",
                        "*${WindowsSid.SYSTEM}:(R)",
                        "/grant:r",
                        "*${WindowsSid.ADMINISTRATORS}:(R)",
                        "/grant:r",
                        "$ownerPrincipal:(F)",
                    )
                    .redirectErrorStream(true)
                    .start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            if (!process.waitFor(10, TimeUnit.SECONDS)) {
                process.destroyForcibly()
                log.e { "icacls IPC key setup timed out: $path" }
                false
            } else if (process.exitValue() != 0) {
                log.e { "icacls IPC key setup failed: $output" }
                false
            } else true
        } catch (e: Exception) {
            log.e(e) { "Error applying owner-only Windows perms to $path" }
            false
        }
    }

    /**
     * Whether [path] has the ACL [setOwnerOnly] gives: a file in the same folder is restricted the
     * same way and the two ACLs compared. Accounts are compared by SID, never by name, so this
     * holds in any system language (icacls prints names in it). Any other entry, such as a group
     * that can read the key, fails it.
     */
    fun isOwnerOnly(path: Path): Boolean {
        val reference =
            try {
                Files.createTempFile(path.toAbsolutePath().parent, "acl-check.", ".tmp")
            } catch (e: Exception) {
                log.w(e) { "Could not create a reference file to check $path" }
                return false
            }
        return try {
            if (!setOwnerOnly(reference)) return false
            val same = acl(path) == acl(reference)
            if (!same) log.w { "IPC key $path has other permissions than a private key" }
            same
        } catch (e: Exception) {
            log.w(e) { "Windows ACL check failed for $path" }
            false
        } finally {
            val _ = runCatching { Files.deleteIfExists(reference) }
        }
    }

    private fun acl(path: Path): Set<AclEntry> =
        Files.getFileAttributeView(path, AclFileAttributeView::class.java).acl.toSet()
}
