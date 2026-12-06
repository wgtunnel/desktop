package com.zaneschepke.wireguardautotunnel.desktop.ui.state

import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelConfig

data class GlobalAmneziaUiState(
    val isLoaded: Boolean = false,
    val stored: TunnelConfig = TunnelConfig.Empty,
    val enabled: Boolean = false,
    val editorText: String = "",
    val savedText: String = "",
    val tunnels: List<TunnelConfig> = emptyList(),
) {
    val isDirty: Boolean
        get() = editorText.trim() != savedText.trim()
}
