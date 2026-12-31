package com.zaneschepke.wireguardautotunnel.core.ipc.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class TunnelState {
    DOWN,
    STARTING,
    STOPPING,
    HEALTHY,
    // Keeps its old wire name so a GUI and daemon on different versions still agree
    @SerialName("HANDSHAKE_FAILURE") FAILING,
    RESOLVING_DNS,
}
