package com.zaneschepke.wireguardautotunnel.desktop.apps

import co.touchlab.kermit.Logger
import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg
import java.util.Locale

internal object WinRegistry {
    private val log = Logger.withTag("WinRegistry")

    /** The values of every subkey of [key]. Null when it can't be read. */
    fun subkeyValues(key: String): List<RegistryValues>? = runCatching {
        val [root, path] = splitKey(key) ?: return null
        if (!Advapi32Util.registryKeyExists(root, path)) return emptyList()
        Advapi32Util.registryGetKeys(root, path).mapNotNull { sub ->
            runCatching { Advapi32Util.registryGetValues(root, "$path\\$sub") }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?.let(::RegistryValues)
        }
    }
        .onFailure { log.w(it) { "Registry read $key failed" } }
        .getOrNull()

    private fun splitKey(key: String): Pair<WinReg.HKEY, String>? {
        val root =
            when (key.substringBefore('\\').uppercase(Locale.ROOT)) {
                "HKLM",
                "HKEY_LOCAL_MACHINE" -> WinReg.HKEY_LOCAL_MACHINE
                "HKCU",
                "HKEY_CURRENT_USER" -> WinReg.HKEY_CURRENT_USER
                else -> return null
            }
        return root to key.substringAfter('\\')
    }
}
