package com.zaneschepke.wireguardautotunnel.core.ipc.dto

import kotlinx.serialization.Serializable

/** Average round trip in milliseconds by host, or null when the host was unreachable. */
@Serializable data class PingResultsDto(val latencies: Map<String, Double?>)
