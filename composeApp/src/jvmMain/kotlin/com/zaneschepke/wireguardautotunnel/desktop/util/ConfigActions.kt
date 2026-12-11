package com.zaneschepke.wireguardautotunnel.desktop.util

import com.wgtunnel.parser.AmneziaPresets.Mimic
import com.wgtunnel.parser.Config
import com.wgtunnel.parser.ConfigQuickInclude
import com.wgtunnel.parser.InterfaceSection
import com.wgtunnel.parser.crypto.Key
import com.wgtunnel.parser.isAmneziaCompatibilitySet
import com.wgtunnel.parser.withAmneziaCompatibility
import com.wgtunnel.parser.withMimic
import com.wgtunnel.parser.withoutAmnezia

object ConfigActions {

    fun rotateKeys(text: String): String =
        editInterface(text, amneziaOnly = false) {
            it.copy(privateKey = Key.generatePrivateKey().toBase64())
        }

    /** [amneziaOnly] is for text holding only Amnezia lines, as the global Amnezia editor does. */
    fun isAmneziaCompatibilitySet(text: String, amneziaOnly: Boolean = false): Boolean? =
        runCatching {
            parse(text, amneziaOnly).`interface`.isAmneziaCompatibilitySet()
        }
        .getOrNull()

    fun toggleAmneziaCompatibility(text: String, amneziaOnly: Boolean = false): String =
        editInterface(text, amneziaOnly) {
            if (it.isAmneziaCompatibilitySet()) it.withoutAmnezia()
            else it.withAmneziaCompatibility()
        }

    fun applyMimic(text: String, mimic: Mimic, amneziaOnly: Boolean = false): String =
        editInterface(text, amneziaOnly) { it.withMimic(mimic) }

    private fun parse(text: String, amneziaOnly: Boolean): Config =
        if (amneziaOnly) Config.parseInterfaceQuickString(text) else Config.parseQuickString(text)

    private fun editInterface(
        text: String,
        amneziaOnly: Boolean,
        transform: (InterfaceSection) -> InterfaceSection,
    ): String {
        val config = parse(text, amneziaOnly)
        val updated = config.copy(`interface` = transform(config.`interface`))
        return if (amneziaOnly) {
            updated.asQuickString(ConfigQuickInclude.global(dns = false, amnezia = true))
        } else {
            updated.asQuickString()
        }
    }
}
