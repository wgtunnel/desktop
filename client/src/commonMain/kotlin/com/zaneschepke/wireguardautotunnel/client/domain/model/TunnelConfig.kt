package com.zaneschepke.wireguardautotunnel.client.domain.model

import com.wgtunnel.backend.autotunnel.FailoverTiming
import com.wgtunnel.backend.autotunnel.UnreachableAction
import com.wgtunnel.parser.Config
import com.wgtunnel.parser.InterfaceSection
import com.wgtunnel.parser.PeerSection
import com.wgtunnel.parser.crypto.Key
import kotlinx.serialization.Serializable

@Serializable
data class TunnelConfig(
    val id: Long = 0,
    val name: String,
    val quickConfig: String,
    val isPrimaryTunnel: Boolean = false,
    val position: Int = 0,
    val preferIpv6: Boolean = false,
    val ipv6RestoreEnabled: Boolean = false,
    val isDdnsTunnel: Boolean = false,
    val tunnelNetworks: List<String> = emptyList(),
    val isEthernetTunnel: Boolean = false,
    val tunnelBssids: List<String> = emptyList(),
    val groupId: Long? = null,
    val entryTunnelId: Long? = null,
    val onUnreachable: UnreachableAction = UnreachableAction.KeepRetrying,
    val failoverTiming: FailoverTiming = FailoverTiming.AfterRecovery,
    val fallbackTunnelIds: List<Long> = emptyList(),
    val fallbackGroupId: Long? = null,
    val appSplit: AppSplitRules = AppSplitRules.Off,
) {

    fun resolveFallbacks(tunnels: List<TunnelConfig>): List<TunnelConfig> {
        val others = tunnels.filter { it.id != id && !it.isGlobalConfig }
        return if (fallbackGroupId != null) {
            others.filter { it.groupId == fallbackGroupId }.sortedBy { it.position }
        } else {
            fallbackTunnelIds.mapNotNull { fallback -> others.firstOrNull { it.id == fallback } }
        }
    }

    /**
     * The config text for an export. DisallowedIPs is an app specific key, so a config that uses it
     * is written in the form other WireGuard apps can read, which we restore on import.
     */
    fun exportQuickConfig(): String {
        val config = runCatching { asConfig() }.getOrNull() ?: return quickConfig
        if (config.peers.none { !it.disallowedIPs.isNullOrBlank() }) return quickConfig
        return config.asCompatibleQuickString()
    }

    fun asConfig(): Config {
        return Config.parseQuickString(quickConfig)
    }

    val isGlobalConfig: Boolean
        get() = name == GLOBAL_CONFIG_NAME

    companion object {

        const val DEFAULT_TUNNEL_NAME = "tunnel"
        const val MAX_FALLBACKS = 3
        const val GLOBAL_CONFIG_NAME = "4675ab06-903a-438b-8485-6ea4187a9512"

        val Empty = TunnelConfig(name = DEFAULT_TUNNEL_NAME, quickConfig = "")

        fun configFromQuick(quick: String): Config {
            return Config.parseQuickString(quick)
        }

        fun fromQuickString(quick: String, name: String? = null): TunnelConfig {
            val config = configFromQuick(quick)
            config.validate()
            return tunnelConfFromConfig(config, name)
        }

        private fun tunnelConfFromConfig(config: Config, name: String? = null): TunnelConfig {
            // A name line in the config beats the file name, as it survives ASCII file names.
            // Without
            // either, the server's host names it
            val resolvedName =
                config.name
                    ?: name?.takeIf { it.isNotBlank() }
                    ?: config.peers.firstOrNull()?.host
                    ?: DEFAULT_TUNNEL_NAME
            return TunnelConfig(
                name = resolvedName,
                quickConfig = config.withName(resolvedName).asQuickString(),
            )
        }

        fun generateDefaultGlobalConfig(): TunnelConfig {
            val privateKey = Key.generatePrivateKey().toBase64()
            val publicKey = Config.generatePublicKeyFromPrivateKey(privateKey)
            val config =
                Config(
                    `interface` =
                        InterfaceSection(address = "10.0.0.2/32", privateKey = privateKey),
                    peers =
                        listOf(
                            PeerSection(
                                publicKey = publicKey,
                                endpoint = "server.example.com:51820",
                                allowedIPs = "0.0.0.0/0",
                            ),
                        ),
                )
            return TunnelConfig(name = GLOBAL_CONFIG_NAME, quickConfig = config.asQuickString())
        }
    }
}
