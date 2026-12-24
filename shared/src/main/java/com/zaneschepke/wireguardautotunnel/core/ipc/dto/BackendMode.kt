package com.zaneschepke.wireguardautotunnel.core.ipc.dto

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

/** Per-tunnel runtime mode as reported by the core backend. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
enum class BackendMode {
    VPN,
    // Daemons from 2.8.x and older report LOCK_DOWN for proxy with the kill switch on
    @JsonNames("LOCK_DOWN") PROXY,
    UNKNOWN,
}
