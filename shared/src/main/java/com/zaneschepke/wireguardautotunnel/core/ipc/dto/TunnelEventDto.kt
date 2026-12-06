package com.zaneschepke.wireguardautotunnel.core.ipc.dto

import kotlinx.serialization.Serializable

/** Something a running tunnel did on its own, for the client to tell the user about. */
@Serializable
data class TunnelEventDto(val tunnelId: Long, val type: Type) {
    @Serializable
    enum class Type {
        SEAMLESS_RECOVERY,
        FALLBACK_TO_IPV4,
        RECOVERED_TO_IPV6,
        DYNAMIC_DNS_UPDATE,
    }
}
