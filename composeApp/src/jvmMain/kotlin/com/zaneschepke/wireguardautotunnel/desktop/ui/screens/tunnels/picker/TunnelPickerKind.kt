package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.picker

import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.entry_tunnel
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.fallback_tunnels
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.preferred_tunnel
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tunnel_mapping
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.StringResource

@Serializable
enum class TunnelPickerKind(val title: StringResource) {
    ENTRY(Res.string.entry_tunnel),
    FALLBACKS(Res.string.fallback_tunnels),
    ETHERNET(Res.string.preferred_tunnel),
    WIFI(Res.string.tunnel_mapping);

    val isAutoTunnel: Boolean
        get() = this == ETHERNET || this == WIFI
}
