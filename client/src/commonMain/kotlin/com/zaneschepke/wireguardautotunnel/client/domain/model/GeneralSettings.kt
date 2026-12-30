package com.zaneschepke.wireguardautotunnel.client.domain.model

import com.zaneschepke.wireguardautotunnel.client.domain.enums.TunnelMode
import kotlinx.serialization.Serializable

@Serializable
data class GeneralSettings(
    val id: Long = 1L,
    val tunnelMode: TunnelMode = TunnelMode.VPN,
    val restoreTunnelOnBoot: Boolean = false,
    val launchAtLogin: Boolean = true,
    val isGlobalAmneziaEnabled: Boolean = false,
    val packetTtl: Int? = null,
    val lastNotifiedUpdateVersion: String? = null,
    val isGlobalSplitTunnelEnabled: Boolean = false,
    val blockedApps: List<AppIdentity> = emptyList(),
) {
    val selectableTunnelMode: TunnelMode
        get() =
            when (tunnelMode) {
                TunnelMode.PROXY -> TunnelMode.PROXY
                TunnelMode.VPN -> TunnelMode.VPN
            }
}
