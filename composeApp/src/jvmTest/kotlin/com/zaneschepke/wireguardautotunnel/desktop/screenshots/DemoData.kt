package com.zaneschepke.wireguardautotunnel.desktop.screenshots

import com.wgtunnel.parser.ActiveConfig
import com.wgtunnel.parser.ActivePeer
import com.wgtunnel.parser.Config
import com.wgtunnel.parser.crypto.Key
import com.zaneschepke.wireguardautotunnel.client.data.model.Theme
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelConfig
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelGroup
import com.zaneschepke.wireguardautotunnel.client.domain.repository.AutoTunnelSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.DisplaySettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.TunnelGroupRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.TunnelRepository
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.BackendMode
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.BackendStatus
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelState
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelStatus
import java.security.MessageDigest
import org.koin.core.Koin

/** Made-up tunnels and settings for the screenshots, with keys derived from fixed seeds. */
object DemoData {
    const val CONNECTED_TUNNEL = "Home"

    suspend fun seed(koin: Koin) {
        val tunnels = koin.get<TunnelRepository>()
        tunnels.ensureGlobalConfigExists()
        val groupId =
            koin
                .get<TunnelGroupRepository>()
                .save(TunnelGroup(name = "VPS", position = 2, expanded = true))
        tunnels.saveAll(
            listOf(
                TunnelConfig(
                    name = CONNECTED_TUNNEL,
                    quickConfig =
                        config(
                            seed = CONNECTED_TUNNEL,
                            address = "10.66.0.2/32",
                            endpoint = "vpn.example.com:51820",
                        ),
                    position = 0,
                    isPrimaryTunnel = true,
                ),
                TunnelConfig(
                    name = "Office",
                    quickConfig =
                        config(
                            seed = "Office",
                            address = "10.20.0.8/32",
                            endpoint = "198.51.100.24:51820",
                            allowedIps = "10.20.0.0/16",
                        ),
                    position = 1,
                ),
                TunnelConfig(
                    name = "Travel",
                    quickConfig =
                        config(
                            seed = "Travel",
                            address = "10.8.0.5/32",
                            endpoint = "198.51.100.77:51820",
                        ),
                    position = 0,
                    groupId = groupId,
                ),
                TunnelConfig(
                    name = "Amnezia",
                    quickConfig =
                        config(
                            seed = "Amnezia",
                            address = "10.13.0.3/32",
                            endpoint = "203.0.113.5:51820",
                            amnezia = true,
                        ),
                    position = 1,
                    groupId = groupId,
                ),
            ),
        )

        val display = koin.get<DisplaySettingsRepository>()
        // Android's screenshots are its default theme in dark mode
        display.updateTheme(Theme.DARK)
        display.updateAlreadyDonated(true)

        val autoTunnel = koin.get<AutoTunnelSettingsRepository>()
        autoTunnel.upsert(
            autoTunnel
                .get()
                .copy(
                    isAutoTunnelEnabled = true,
                    isTunnelOnWifiEnabled = true,
                    isTunnelOnEthernetEnabled = true,
                    isStopOnNoInternetEnabled = true,
                    trustedNetworkSsids = listOf("Home"),
                ),
        )
    }

    /** The daemon's view of [tunnel] up and healthy, a few seconds after a handshake. */
    fun connected(tunnel: TunnelConfig): BackendStatus {
        val config = Config.parseQuickString(tunnel.quickConfig)
        val peer = config.peers.first()
        val now = System.currentTimeMillis() / 1000
        val active =
            ActiveConfig(
                interfaceSection = config.`interface`,
                peers =
                    listOf(
                        ActivePeer(
                            publicKey = peer.publicKey,
                            allowedIPs = peer.allowedIPs,
                            endpoint = "203.0.113.40:51820",
                            persistentKeepalive = peer.persistentKeepalive,
                            lastHandshakeSeconds = now - 14,
                            lastHandshakeNanos = 0,
                            txBytes = 48_213_904,
                            rxBytes = 731_552_118,
                            health = ActivePeer.Health.HEALTHY,
                        ),
                    ),
            )
        return BackendStatus(
            activeTunnels =
                listOf(
                    TunnelStatus(
                        id = tunnel.id,
                        name = tunnel.name,
                        state = TunnelState.HEALTHY,
                        mode = BackendMode.VPN,
                        activeConfig = active,
                        // When it started
                        uptime = System.currentTimeMillis() - (2 * 60 + 17) * 60_000L,
                    ),
                ),
        )
    }

    private fun config(
        seed: String,
        address: String,
        endpoint: String,
        allowedIps: String = "0.0.0.0/0, ::/0",
        amnezia: Boolean = false,
    ): String {
        val privateKey = demoKey("$seed-client")
        val peerKey = Key.generatePublicKey(demoKey("$seed-server"))
        return buildString {
            appendLine("[Interface]")
            appendLine("PrivateKey = ${privateKey.toBase64()}")
            appendLine("Address = $address")
            appendLine("DNS = 1.1.1.1, 1.0.0.1")
            if (amnezia) {
                appendLine("Jc = 4")
                appendLine("Jmin = 40")
                appendLine("Jmax = 70")
            }
            appendLine()
            appendLine("[Peer]")
            appendLine("PublicKey = ${peerKey.toBase64()}")
            appendLine("AllowedIPs = $allowedIps")
            appendLine("Endpoint = $endpoint")
            appendLine("PersistentKeepalive = 25")
        }
    }

    private fun demoKey(seed: String): Key =
        Key.fromBytes(MessageDigest.getInstance("SHA-256").digest(seed.toByteArray()))
}
