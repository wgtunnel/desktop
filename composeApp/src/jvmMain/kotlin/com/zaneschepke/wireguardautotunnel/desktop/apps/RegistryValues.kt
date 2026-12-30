package com.zaneschepke.wireguardautotunnel.desktop.apps

/**
 * One registry key's values by name, typed as JNA reads them: a string for REG_SZ and
 * REG_EXPAND_SZ, an Int for REG_DWORD.
 */
class RegistryValues(private val values: Map<String, Any?>) {
    fun string(name: String): String? = values[name] as? String

    fun dword(name: String): Int? = values[name] as? Int

    operator fun contains(name: String): Boolean = name in values
}
