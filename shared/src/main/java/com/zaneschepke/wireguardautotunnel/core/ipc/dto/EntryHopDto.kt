package com.zaneschepke.wireguardautotunnel.core.ipc.dto

import kotlinx.serialization.Serializable

/** A multihop entry tunnel's own IP and recovery settings. */
@Serializable
data class EntryHopDto(
    val preferIpv6: Boolean = false,
    val ipv6RestoreEnabled: Boolean = false,
    val dynamicDnsRecovery: Boolean = false,
)
