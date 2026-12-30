package com.zaneschepke.wireguardautotunnel.core.ipc.dto

import java.security.MessageDigest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AppSplitDto(
    val mode: Mode? = null,
    val apps: List<AppMatchDto> = emptyList(),
    val block: List<AppMatchDto> = emptyList(),
) {
    @Serializable
    enum class Mode {
        @SerialName("include") INCLUDE,
        @SerialName("exclude") EXCLUDE,
    }

    /**
     * A digest of these rules. The tunnel status carries it instead of the rules, as any local user
     * can read the status, and the app compares it to know when a running tunnel needs new rules.
     */
    fun fingerprint(): String {
        val canonical = fingerprintJson.encodeToString(serializer(), this)
        return MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray()).joinToString(
            "",
        ) {
            "%02x".format(it)
        }
    }

    companion object {
        val fingerprintJson = Json { encodeDefaults = true }
    }
}

/**
 * One app identity. [kind] stays a string so a daemon older than the client skips kinds it doesn't
 * know.
 */
@Serializable data class AppMatchDto(val kind: String, val value: String)

/** Whether the daemon's host can enforce [AppSplitDto]. [reason] is null when supported. */
@Serializable data class AppSplitSupportDto(val supported: Boolean, val reason: String? = null)
