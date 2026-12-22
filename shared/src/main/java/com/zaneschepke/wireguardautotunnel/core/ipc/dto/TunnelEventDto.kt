package com.zaneschepke.wireguardautotunnel.core.ipc.dto

import kotlinx.serialization.Serializable

/** Something a running tunnel did on its own, for the client to tell the user about. */
@Serializable
data class TunnelEventDto(
    val tunnelId: Long,
    val type: Type,
    val portUnavailable: PortUnavailableDto? = null,
    // The tunnel auto tunnel switched to, for FAILED_OVER
    val toTunnelId: Long? = null,
) {
    @Serializable
    enum class Type {
        SEAMLESS_RECOVERY,
        FALLBACK_TO_IPV4,
        RECOVERED_TO_IPV6,
        DYNAMIC_DNS_UPDATE,
        // A start failed once bootstrap completed, after the start request returned
        PORT_UNAVAILABLE,
        START_FAILED,
        FAILED_OVER,
        STOPPED_UNREACHABLE,
    }
}
