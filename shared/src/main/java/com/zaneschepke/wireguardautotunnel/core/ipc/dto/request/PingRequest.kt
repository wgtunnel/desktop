package com.zaneschepke.wireguardautotunnel.core.ipc.dto.request

import kotlinx.serialization.Serializable

/** Server hosts to ping, IP addresses or names. */
@Serializable data class PingRequest(val hosts: List<String>)
