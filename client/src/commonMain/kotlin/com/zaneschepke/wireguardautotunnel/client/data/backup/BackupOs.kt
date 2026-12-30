package com.zaneschepke.wireguardautotunnel.client.data.backup

import com.wgtunnel.backup.BackupArchive

/**
 * This computer's OS, as backup manifests records it. App rules name programs by their path,
 * desktop entry or package on one system, so they only carry over to the same OS.
 */
object BackupOs {
    val current: String = of(System.getProperty("os.name").orEmpty())

    internal fun of(osName: String): String {
        val name = osName.lowercase()
        return when {
            name.startsWith("windows") -> BackupArchive.OS_WINDOWS
            name.startsWith("mac") || name.contains("darwin") -> BackupArchive.OS_MACOS
            else -> BackupArchive.OS_LINUX
        }
    }

    /** Whether app rules in a backup made on [os] apply here. Unknown counts as another system. */
    fun appRulesApply(os: String?): Boolean = os == current
}
