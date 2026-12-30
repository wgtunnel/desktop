package com.zaneschepke.wireguardautotunnel.desktop.apps

import dev.nucleusframework.core.runtime.Platform
import java.io.File

interface AppCatalog {
    fun load(): List<InstalledApp>

    fun classify(file: File): ProgramKind

    companion object {
        fun forCurrentPlatform(): AppCatalog? =
            when (Platform.Current) {
                Platform.Linux -> LinuxAppCatalog()
                Platform.MacOS -> MacAppCatalog()
                Platform.Windows -> WindowsAppCatalog()
                else -> null
            }
    }
}
