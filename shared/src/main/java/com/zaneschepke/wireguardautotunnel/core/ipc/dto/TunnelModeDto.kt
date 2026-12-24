package com.zaneschepke.wireguardautotunnel.core.ipc.dto

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@OptIn(ExperimentalSerializationApi::class)
@Serializable
enum class TunnelModeDto {
    VPN,
    // Apps from 2.8.x and older send LOCK_DOWN for proxy with the kill switch on
    @JsonNames("LOCK_DOWN") PROXY,
}
