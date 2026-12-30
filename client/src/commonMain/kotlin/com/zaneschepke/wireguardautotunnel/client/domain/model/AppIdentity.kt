package com.zaneschepke.wireguardautotunnel.client.domain.model

import kotlinx.serialization.Serializable

/**
 * An app as the daemon matches it. [kind] is exe (an absolute path), desktop (a desktop entry id),
 * flatpak (an app id) or snap (a snap name). A string, so rules saved by a newer version survive.
 *
 * @param app the desktop entry id of the app it was picked for, null for a program added by file.
 *   Only for counting and showing apps.
 */
@Serializable
data class AppIdentity(val kind: String, val value: String, val app: String? = null) {
    // The same identity whatever app it was picked for. The daemon only matches kind and value
    override fun equals(other: Any?): Boolean =
        other is AppIdentity && other.kind == kind && other.value == value

    override fun hashCode(): Int = 31 * kind.hashCode() + value.hashCode()

    companion object {
        const val EXECUTABLE = "exe"
        const val DESKTOP = "desktop"
        const val FLATPAK = "flatpak"
        const val SNAP = "snap"
    }
}
