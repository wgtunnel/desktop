package com.zaneschepke.wireguardautotunnel.desktop.ui.state

import androidx.compose.ui.graphics.Color
import com.zaneschepke.wireguardautotunnel.client.domain.model.DisplaySettings
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelConfig
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelGroup
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelState
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelStatus
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.components.asColor

data class TunnelsUiState(
    val tunnelItems: List<TunnelUiItem> = emptyList(),
    val groups: List<TunnelGroup> = emptyList(),
    val selectedTunnels: List<TunnelConfig> = emptyList(),
    val isSelectionMode: Boolean = false,
    val isLoaded: Boolean = false,
    val hasBackendStatus: Boolean = false,
    // Null until loaded, so details the user turned off never flash on screen
    val display: DisplaySettings? = null,
    // By tunnel id, null for unreachable. Cleared once a tunnel runs, as pings then go through it
    val pingLatencies: Map<Long, Double?> = emptyMap(),
    val isPinging: Boolean = false,
) {
    val hasRunningTunnel: Boolean
        get() = tunnelItems.any { it.isRunning }

    val rows: List<TunnelListRow>
        get() =
            buildTunnelListRows(
                groups = groups,
                tunnels = tunnelItems.map { it.config },
                activeTunnelIds = tunnelItems.filter { it.isRunning }.map { it.config.id }.toSet(),
            )
}

data class TunnelUiItem(val config: TunnelConfig, val status: TunnelStatus? = null) {
    // Active until the daemon drops it, so a recovery bounce (briefly Down) doesn't read as off
    val isRunning: Boolean
        get() = status != null && status.state != TunnelState.STOPPING

    val stateColor: Color
        get() = status?.state?.asColor() ?: TunnelState.DOWN.asColor()
}
