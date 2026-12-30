package com.zaneschepke.wireguardautotunnel.desktop.util

import com.wgtunnel.parser.AmneziaPresets.Mimic
import com.wgtunnel.parser.Config
import com.wgtunnel.parser.ConfigQuickInclude
import com.wgtunnel.parser.InterfaceSection
import com.wgtunnel.parser.crypto.Key
import com.wgtunnel.parser.isAmneziaCompatibilitySet
import com.wgtunnel.parser.util.AllowedIpsCalculator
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

    fun canExcludeLan(text: String): Boolean? = runCatching {
        val config = Config.parseQuickString(text)
        val wanted = lanExclusion(config.`interface`.dns)
        config.peers.any { (val allowedIPs, val disallowedIPs) ->
            val have = disallowedIPs.cidrs()
            wanted.forFamilies(allowedIPs).any { it !in have }
        }
    }
        .getOrNull()

    fun excludeLan(text: String): String {
        val config = Config.parseQuickString(text)
        val wanted = lanExclusion(config.`interface`.dns)
        val peers =
            config.peers.map { peer ->
                val have = peer.disallowedIPs.cidrs()
                val added = wanted.forFamilies(peer.allowedIPs).filter { it !in have }
                if (added.isEmpty()) peer
                else peer.copy(disallowedIPs = (have + added).joinToString(", "))
            }
        return config.copy(peers = peers).asQuickString()
    }

    private fun lanExclusion(dns: String?): List<String> {
        val servers =
            dns.cidrs().mapNotNull { server ->
                when {
                    server.contains('/') -> null
                    server.contains(':') -> "$server/128"
                    server.contains('.') -> "$server/32"
                    else -> null
                }
            }
        return AllowedIpsCalculator.subtract(AllowedIpsCalculator.LOCAL_NETWORKS, servers)
    }

    /** The ranges of the families [allowedIPs] tunnels whole. */
    private fun List<String>.forFamilies(allowedIPs: String?): List<String> {
        val all = allowedIPs.cidrs()
        val v4 = "0.0.0.0/0" in all
        val v6 = "::/0" in all
        return filter { if (it.contains(':')) v6 else v4 }
    }

    private fun String?.cidrs(): List<String> =
        this?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()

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
