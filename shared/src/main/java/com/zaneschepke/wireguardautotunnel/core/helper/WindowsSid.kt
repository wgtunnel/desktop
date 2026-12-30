package com.zaneschepke.wireguardautotunnel.core.helper

import co.touchlab.kermit.Logger
import com.wgtunnel.backend.system.FileOwner
import com.wgtunnel.backend.system.WindowsSecurity
import java.nio.file.Path

/**
 * Resolves SIDs through the native backend, without ever needing to know or pass an account's
 * *name*. Account names containing non-ASCII characters can come back corrupted.
 */
object WindowsSid {
    private val log = Logger.withTag("WindowsSid")

    /** Built-in Administrators group: owns files created by an elevated process. */
    const val ADMINISTRATORS = "S-1-5-32-544"
    const val SYSTEM = "S-1-5-18"
    const val USERS = "S-1-5-32-545"
    const val EVERYONE = "S-1-1-0"
    const val GUESTS = "S-1-5-32-546"
    const val AUTHENTICATED_USERS = "S-1-5-11"

    private val SID_EXACT = Regex("^S-1-\\d+(?:-\\d+)+$")

    /**
     * SID of the account this process runs as. From the token, so it's the user's own SID even when
     * elevated (unlike a file owner).
     */
    fun currentUserSid(): String? {
        val sid =
            if (WindowsSecurity.available) WindowsSecurity.currentUserSid()
            else LegacyWindowsAcl.currentUserSid()
        if (sid == null || !SID_EXACT.matches(sid)) {
            log.w { "Failed to resolve current user SID" }
            return null
        }
        return sid
    }

    /** [path]'s owning SID, or null if unknown. */
    fun ownerOf(path: Path): String? = runCatching {
        FileOwner.sidOf(path.toString())
    }
        .onFailure { log.w(it) { "Failed to resolve owning SID of $path" } }
        .getOrNull()
        ?.takeIf { SID_EXACT.matches(it) }
}
