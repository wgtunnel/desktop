package com.zaneschepke.wireguardautotunnel.desktop.ui.state

import com.zaneschepke.wireguardautotunnel.client.data.model.TitleBarMode
import com.zaneschepke.wireguardautotunnel.client.data.model.TrayIconAppearance
import com.zaneschepke.wireguardautotunnel.client.domain.enums.TunnelMode
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelStatus
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.ThemeConfig

enum class DaemonConnectionStatus {
    DISCONNECTED,
    // Daemon socket is reachable, but we haven't received a real tunnel/kill-switch snapshot
    // from it yet
    SYNCING,
    CONNECTED,
}

data class AppUiState(
    val isLoaded: Boolean = false,
    val themeConfig: ThemeConfig = ThemeConfig(),
    val trayIconAppearance: TrayIconAppearance = TrayIconAppearance.AUTOMATIC,
    val titleBar: TitleBarMode = TitleBarMode.AUTOMATIC,
    val daemonStatus: DaemonConnectionStatus = DaemonConnectionStatus.DISCONNECTED,
    // Null means Automatic
    val locale: String? = null,
    val alreadyDonated: Boolean = false,
    val restoreTunnelOnBoot: Boolean = false,
    val launchAtLogin: Boolean = true,
    val killSwitchOn: Boolean = false,
    val autoTunnelEnabled: Boolean = false,
    val tunnelStatuses: List<TunnelStatus> = emptyList(),
    val tunnelMode: TunnelMode = TunnelMode.VPN,
)
