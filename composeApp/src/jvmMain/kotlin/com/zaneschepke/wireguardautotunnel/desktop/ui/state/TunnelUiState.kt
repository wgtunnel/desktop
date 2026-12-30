package com.zaneschepke.wireguardautotunnel.desktop.ui.state

import com.wgtunnel.parser.ActiveConfig
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelConfig
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelGroup

data class TunnelUiState(
    val isLoaded: Boolean = false,
    val editedConfig: TunnelConfig = TunnelConfig.Empty,
    val currentConfig: TunnelConfig = TunnelConfig.Empty,
    val userTunnels: List<TunnelConfig> = emptyList(),
    val activeConfig: ActiveConfig? = null,
    val outerActiveConfig: ActiveConfig? = null,
    val isDirty: Boolean = false,
    val groups: List<TunnelGroup> = emptyList(),
    val isAutoTunnelEnabled: Boolean = false,
    val isFallbackEnabled: Boolean = true,
    val isSeamlessRecoveryEnabled: Boolean = true,
    val killSwitchEnabled: Boolean = false,
    val isGlobalSplitEnabled: Boolean = false,
) {
    val isRunning: Boolean
        get() = activeConfig != null
}
