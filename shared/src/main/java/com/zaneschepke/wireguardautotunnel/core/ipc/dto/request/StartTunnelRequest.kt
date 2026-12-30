package com.zaneschepke.wireguardautotunnel.core.ipc.dto.request

import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AppSplitDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.EntryHopDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.ProxyConfigDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelDnsConfigDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelFeaturesDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelModeDto
import kotlinx.serialization.Serializable

@Serializable
data class StartTunnelRequest(
    val name: String,
    val quickConfig: String,
    val mode: TunnelModeDto = TunnelModeDto.VPN,
    val tunnelDns: TunnelDnsConfigDto? = null,
    val proxy: ProxyConfigDto? = null,
    val features: TunnelFeaturesDto = TunnelFeaturesDto(),
    val preferIpv6: Boolean = false,
    val ipv6RestoreEnabled: Boolean = false,
    val outerQuickConfig: String? = null,
    // Settings of the tunnel in outerQuickConfig. Null follows this tunnel's.
    val entryHop: EntryHopDto? = null,
    // Global peer resolution DNS. Null leaves the daemon's current mode unchanged.
    val bootstrapDns: BootstrapDnsModeRequest? = null,
    // Applies to this and later starts. Null is the system default.
    val packetTtl: Int? = null,
    // Per-app split tunneling. Null tunnels every app.
    val appSplit: AppSplitDto? = null,
)
