package com.zaneschepke.wireguardautotunnel.core.ipc.dto

import kotlinx.serialization.Serializable

/** A proxy port the user set is taken by another app, so they know which setting to change. */
@Serializable
data class PortUnavailableDto(val protocol: Protocol, val port: Int) {
    @Serializable
    enum class Protocol {
        SOCKS5,
        HTTP,
    }
}
