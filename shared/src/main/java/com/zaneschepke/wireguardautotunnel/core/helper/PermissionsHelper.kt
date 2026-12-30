package com.zaneschepke.wireguardautotunnel.core.helper

import co.touchlab.kermit.Logger
import com.github.michaelbull.retry.policy.binaryExponentialBackoff
import com.github.michaelbull.retry.policy.plus
import com.github.michaelbull.retry.policy.stopAtAttempts
import com.github.michaelbull.retry.retry
import com.wgtunnel.backend.system.WindowsSecurity
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.attribute.PosixFilePermissions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object PermissionsHelper {
    private val log = Logger.withTag("Permissions")

    private val osName by lazy { System.getProperty("os.name").lowercase() }
    private val isWindows: Boolean
        get() = osName.contains("win")

    val socketRetryPolicy =
        binaryExponentialBackoff<Throwable>(min = 10L, max = 250L) + stopAtAttempts(25)

    // unix
    const val WORLD_WRITABLE_OCTAL = "666"
    const val WORLD_READWRITE_SYMBOLIC = "rw-rw-rw-"
    const val OWNER_FULL_CONTROL_OCTAL = "755"
    const val OWNER_FULL_CONTROL_SYMBOLIC = "rwxr-xr-x"
    const val OWNER_ONLY_PRIVATE_FILE = "rw-------"
    const val OWNER_ONLY_PRIVATE_DIR = "rwx------"

    private const val MODIFY_HEX = "0x1301bf"
    private const val READ_EXECUTE_HEX = "0x1200a9"
    private const val MODIFY = 0x1301bf
    private const val FULL_CONTROL = 0x1f01ff
    private const val GENERIC_ALL = 0x10000000

    // Windows access lists in SDDL. Each (A;flags;rights;;;SID) entry allows an account those
    // rights, where FA is full control and FR is read. The OICI flags make a folder's entry apply
    // to the files and folders created inside it too.
    private const val DAEMON_DIR_DACL =
        "D:(A;OICI;FA;;;${WindowsSid.SYSTEM})(A;OICI;FA;;;${WindowsSid.ADMINISTRATORS})"
    private const val USERS_READ_EXECUTE_INHERIT =
        "(A;OICI;$READ_EXECUTE_HEX;;;${WindowsSid.USERS})"
    private const val RUNTIME_DIR_GRANTS =
        "D:$USERS_READ_EXECUTE_INHERIT" +
            "(A;OICI;FA;;;${WindowsSid.SYSTEM})(A;OICI;FA;;;${WindowsSid.ADMINISTRATORS})"
    private const val SOCKET_GRANTS =
        "D:(A;;$MODIFY_HEX;;;${WindowsSid.USERS})" +
            "(A;;FA;;;${WindowsSid.SYSTEM})(A;;FA;;;${WindowsSid.ADMINISTRATORS})"

    /**
     * Groups that must hold no access at all to the IPC key, because anyone in them could read the
     * secret and sign requests to the daemon.
     */
    private val BROAD_GROUPS =
        setOf(
            WindowsSid.EVERYONE,
            WindowsSid.USERS,
            WindowsSid.GUESTS,
            WindowsSid.AUTHENTICATED_USERS,
        )

    fun setupDirectoryPermissionsUnix(runtimeDirPath: String) {
        val path = Paths.get(runtimeDirPath)

        if (Files.exists(path)) {
            try {
                Files.setPosixFilePermissions(
                    path,
                    PosixFilePermissions.fromString(OWNER_FULL_CONTROL_SYMBOLIC),
                )
                log.d { "Successfully set daemon data directory permission" }
            } catch (e: Exception) {
                log.e { "POSIX native permissions failed: ${e.message} → falling back to chmod" }
                try {
                    val exitCode =
                        ProcessBuilder("chmod", OWNER_FULL_CONTROL_OCTAL, runtimeDirPath)
                            .start()
                            .waitFor()

                    if (exitCode == 0) {
                        log.d { "Successfully set directory permissions using chmod" }
                    } else {
                        log.e { "chmod failed with exit code $exitCode" }
                    }
                } catch (chmodEx: Exception) {
                    log.e { "Failed to execute chmod: ${chmodEx.message}" }
                }
            }
        } else {
            log.w { "Runtime directory $runtimeDirPath not found" }
        }
    }

    fun secureDaemonDataDirectory(path: Path) {
        val pathString = path.toString()
        try {
            if (isWindows) {
                // Only SYSTEM and Administrators, without the parent's inherited entries. The
                // whole list is replaced, which also drops the inheritable Users modify access
                // that earlier releases left on this folder and that let any user replace the
                // socket. When this folder also holds the socket, Users keep the read and execute
                // access [setupRuntimeDirectoryPermissionsWindows] gives. Otherwise, the daemon,
                // started for a firewall command while the service runs, would remove it and cut
                // the app off from the socket.
                val dacl =
                    if (isRuntimeDir(path)) DAEMON_DIR_DACL + USERS_READ_EXECUTE_INHERIT
                    else DAEMON_DIR_DACL
                WindowsSecurity.setDacl(pathString, dacl, replace = true)
                log.d { "Successfully secured Windows directory: $pathString" }
                logWindowsACLs(pathString)
            } else {
                try {
                    Files.setPosixFilePermissions(
                        path,
                        PosixFilePermissions.fromString(OWNER_ONLY_PRIVATE_DIR),
                    )
                    log.d { "Successfully set POSIX permissions for directory: $pathString" }
                } catch (e: Exception) {
                    log.e {
                        "POSIX native permissions failed: ${e.message} → falling back to chmod"
                    }
                    val exitCode = ProcessBuilder("chmod", "700", pathString).start().waitFor()
                    if (exitCode == 0) {
                        log.d { "Successfully set directory permissions using chmod: $pathString" }
                    } else {
                        log.e { "chmod failed with exit code $exitCode for: $pathString" }
                    }
                }
                val finalPerms = Files.getPosixFilePermissions(path)
                log.d { "Final directory permissions: $finalPerms for $pathString" }
            }
        } catch (e: Exception) {
            log.e(e) { "Error securing directory: $pathString" }
        }
    }

    private fun isRuntimeDir(path: Path): Boolean = runCatching {
        path
            .toAbsolutePath()
            .normalize()
            .toString()
            .equals(
                FilePathsHelper.getDaemonRuntimeDir().toAbsolutePath().normalize().toString(),
                ignoreCase = true,
            )
    }
        .getOrDefault(false)

    /**
     * Locks down the daemon's runtime directory before the socket file exists in it: `Users` only
     * gets traverse/list rights, not create/delete. Only the daemon (System/Administrators) can
     * place or replace files there.
     */
    fun setupRuntimeDirectoryPermissionsWindows(runtimeDirPath: String) {
        runCatching { WindowsSecurity.setDacl(runtimeDirPath, RUNTIME_DIR_GRANTS, replace = false) }
            .onFailure { log.e(it) { "Failed to set Windows runtime directory ACLs" } }
    }

    /**
     * Grants any local user read/write access to the socket file itself, once it exists. The
     * directory only gives Users read, and connecting to a socket needs write access.
     *
     * @return whether the socket now has the entry for Users
     */
    fun setupSocketFilePermissionsWindows(socketPath: String): Boolean {
        try {
            WindowsSecurity.setDacl(socketPath, SOCKET_GRANTS, replace = false)
        } catch (e: Exception) {
            log.e(e) { "Failed to set Windows socket file ACLs" }
            return false
        }
        // Confirms the entry set on the socket itself, not the read access it inherits from
        // the folder.
        val dacl = WindowsSecurity.dacl(socketPath).orEmpty()
        val applied = dacl.any { (val allow, val inherited, val mask, val sid) ->
            allow && !inherited && sid == WindowsSid.USERS && mask and MODIFY == MODIFY
        }
        if (!applied) {
            log.e {
                "Socket ACL was not applied, users cannot connect to the daemon: ${describe(dacl)}"
            }
        }
        return applied
    }

    suspend fun setupSocketPermissionsWithPollUnix(socketPath: String) =
        withContext(Dispatchers.IO) {
            val socketFile = File(socketPath)

            runCatching {
                retry(socketRetryPolicy) {
                    if (!socketFile.exists()) {
                        throw FileNotFoundException("Socket $socketPath not found yet")
                    }
                    setupSocketPermissionsUnix(socketPath)
                }

                val socketPerms = Files.getPosixFilePermissions(Paths.get(socketPath))
                log.d { "Final socket permissions: $socketPerms" }
            }
                .onFailure {
                    log.e {
                        "Socket $socketPath failed to appear. Daemon likely failed to start: ${it.message}"
                    }
                }
        }

    suspend fun setupSocketPermissionsWithPollWindows(socketPath: String) =
        withContext(Dispatchers.IO) {
            val socketFile = File(socketPath)
            runCatching {
                retry(socketRetryPolicy) {
                    if (!socketFile.exists()) throw FileNotFoundException("Socket not found yet")
                    if (!setupSocketFilePermissionsWindows(socketPath)) {
                        throw IOException("Socket ACL not applied yet")
                    }
                }
                logWindowsACLs(socketPath)
            }
                .onFailure {
                    log.e { "Could not set up the socket $socketPath on Windows: ${it.message}" }
                }
        }

    fun setupSocketPermissionsUnix(socketPath: String) {
        val path = Paths.get(socketPath)
        try {
            Files.setPosixFilePermissions(
                path,
                PosixFilePermissions.fromString(WORLD_READWRITE_SYMBOLIC),
            )
            log.d { "Successfully set socket permissions to 0666" }
        } catch (e: Exception) {
            log.e { "POSIX native permissions failed: ${e.message} → falling back to chmod" }

            try {
                val exitCode =
                    ProcessBuilder("chmod", WORLD_WRITABLE_OCTAL, socketPath).start().waitFor()

                if (exitCode == 0) {
                    log.d { "Successfully set socket permissions using chmod" }
                } else {
                    log.e { "chmod failed with exit code $exitCode" }
                    throw IllegalStateException("chmod exited with non-zero status")
                }
            } catch (chmodEx: Exception) {
                log.e { "All POSIX methods failed: ${chmodEx.message} → using JVM fallback" }

                //  try file API
                val socketFile = path.toFile()
                val readOk = socketFile.setReadable(true, false)
                val writeOk = socketFile.setWritable(true, false)

                if (readOk && writeOk) {
                    log.w { "Applied weak Java fallback permissions (readable/writable for all)" }
                } else {
                    log.e { "Failed to set any permissions on socket $socketPath" }
                }
            }
        }
    }

    /**
     * Creates the GUI data directory and restricts it to the calling account. Skipped on Windows,
     * where AppData is already per user and the IPC key in this folder must stay readable by the
     * daemon.
     */
    fun secureClientDataDirectory(): File =
        FilePathsHelper.getDatabaseDir().apply {
            mkdirs()
            if (!isWindows) setOwnerOnly(toPath())
        }

    /**
     * Writes a file only this user can read on Linux and macOS, as exports and backups can hold
     * private keys. Created owner-only so the content is never readable by others.
     */
    suspend fun writeOwnerOnly(path: Path, bytes: ByteArray): Unit =
        withContext(Dispatchers.IO) {
            if (!isWindows) {
                val ownerOnly = PosixFilePermissions.fromString(OWNER_ONLY_PRIVATE_FILE)
                if (Files.exists(path)) {
                    // Can fail on someone else's file or a FAT drive, the write still works
                    runCatching { Files.setPosixFilePermissions(path, ownerOnly) }
                        .onFailure { log.w(it) { "Could not restrict permissions of $path" } }
                } else {
                    Files.createFile(path, PosixFilePermissions.asFileAttribute(ownerOnly))
                }
            }
            Files.write(path, bytes)
        }

    private const val KEY_LOCKDOWN_ATTEMPTS = 3
    private const val KEY_LOCKDOWN_RETRY_MS = 300L

    /**
     * Makes a new IPC key file private before it holds the secret, and on Windows checks it the way
     * the daemon will. Tries a few times, as antivirus can hold a file it just saw created. Returns
     * whether the key is private. Elsewhere, the permissions are set and trusted, as the file was
     * created private.
     */
    fun makeKeyPrivate(path: Path): Boolean {
        if (!isWindows) {
            setOwnerOnly(path)
            return true
        }
        repeat(KEY_LOCKDOWN_ATTEMPTS) { attempt ->
            if (attempt > 0) Thread.sleep(KEY_LOCKDOWN_RETRY_MS)
            val private = runCatching {
                if (WindowsSecurity.available) applyWindowsOwnerOnlyPermissions(path)
                else check(LegacyWindowsAcl.setOwnerOnly(path)) { "icacls failed" }
                isOwnerOnlyWindows(path)
            }
                .onFailure { log.w(it) { "Making the IPC key private failed: $path" } }
                .getOrDefault(false)
            if (private) return true
        }
        log.e { "Could not make the IPC key private after $KEY_LOCKDOWN_ATTEMPTS tries: $path" }
        return false
    }

    /** Restricts [path] to the calling account. GUI only. */
    fun setOwnerOnly(path: Path) {
        try {
            if (isWindows) {
                applyWindowsOwnerOnlyPermissions(path)
            } else {
                applyPosixOwnerOnlyPermissions(path)
            }
        } catch (e: Exception) {
            log.e(e) { "Failed to set permissions for: $path" }
        }
    }

    private fun applyPosixOwnerOnlyPermissions(path: Path) {
        val isDir = Files.isDirectory(path)
        val permsString = if (isDir) OWNER_ONLY_PRIVATE_DIR else OWNER_ONLY_PRIVATE_FILE
        Files.setPosixFilePermissions(path, PosixFilePermissions.fromString(permsString))
    }

    private fun applyWindowsOwnerOnlyPermissions(path: Path) {
        if (!WindowsSecurity.available) {
            log.w { "Native backend unavailable, restricting $path with icacls" }
            LegacyWindowsAcl.setOwnerOnly(path)
            return
        }
        // By SID, so non-ASCII names don't matter. The token user, not the file owner, as an
        // elevated process's files are owned by Administrators.
        val owner = WindowsSid.currentUserSid() ?: WindowsSid.ownerOf(path)
        try {
            checkNotNull(owner) { "No SID to restrict $path to" }
            WindowsSecurity.setDacl(
                path.toString(),
                "D:(A;;FR;;;${WindowsSid.SYSTEM})(A;;FR;;;${WindowsSid.ADMINISTRATORS})" +
                    "(A;;FA;;;$owner)",
                replace = true,
            )
        } catch (e: Exception) {
            // Same result through icacls, as an unrestricted key breaks the daemon connection.
            log.e(e) { "Native owner-only ACL failed for $path, retrying with icacls" }
            LegacyWindowsAcl.setOwnerOnly(path)
        }
    }

    fun isOwnerOnly(path: Path): Boolean {
        if (!Files.exists(path) || !Files.isRegularFile(path)) {
            log.w { "isOwnerOnly check failed basic validation: $path" }
            return false
        }

        return try {
            if (isWindows) {
                isOwnerOnlyWindows(path)
            } else {
                isOwnerOnlyPosix(path)
            }
        } catch (e: Exception) {
            log.e(e) { "Failed to verify owner-only permissions for: $path" }
            false
        }
    }

    private fun isOwnerOnlyPosix(path: Path): Boolean {
        return try {
            val perms = Files.getPosixFilePermissions(path)
            // Exact match to what setOwnerOnly applies
            perms == PosixFilePermissions.fromString(OWNER_ONLY_PRIVATE_FILE)
        } catch (e: Exception) {
            log.w(e) { "POSIX permission read failed for $path" }
            false
        }
    }

    private fun isOwnerOnlyWindows(path: Path): Boolean {
        if (!WindowsSecurity.available) return LegacyWindowsAcl.isOwnerOnly(path)
        val dacl =
            WindowsSecurity.dacl(path.toString())
                ?: return false.also { log.w { "Could not read the ACL of $path" } }
        val problem = keyDaclProblem(dacl)
        if (problem != null) log.w { "IPC key $path isn't private: $problem" }
        else log.d { "IPC key ownership verified successfully: $path" }
        return problem == null
    }

    /**
     * Why a key with [dacl] isn't private, or null if it is: someone must hold full control, and no
     * broad group may hold any access, as reading the key is enough to sign requests.
     */
    internal fun keyDaclProblem(dacl: List<WindowsSecurity.Ace>): String? {
        val allows = dacl.filter { it.allow }
        val hasFullControl = allows.any {
            it.mask and FULL_CONTROL == FULL_CONTROL || it.mask and GENERIC_ALL != 0
        }
        if (!hasFullControl) return "no principal has full control"
        val broad = allows.firstOrNull { (val mask, val sid) -> sid in BROAD_GROUPS && mask != 0 }
        if (broad != null) {
            return "${broad.sid} has access 0x${broad.mask.toUInt().toString(16)}"
        }
        return null
    }

    private fun logWindowsACLs(path: String) {
        log.i { "Final ACLs for $path: ${describe(WindowsSecurity.dacl(path).orEmpty())}" }
    }

    private fun describe(dacl: List<WindowsSecurity.Ace>): String =
        dacl.joinToString(", ") { (val allow, val inherited, val mask, val sid) ->
            "${if (allow) "allow" else "deny"} $sid 0x${mask.toUInt().toString(16)}" +
                if (inherited) " (inherited)" else ""
        }
}
