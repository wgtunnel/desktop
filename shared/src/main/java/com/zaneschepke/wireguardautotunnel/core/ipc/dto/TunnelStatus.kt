package com.zaneschepke.wireguardautotunnel.core.ipc.dto

import com.wgtunnel.parser.ActiveConfig
import kotlinx.serialization.Serializable

@Serializable
data class TunnelStatus(
    val id: Long,
    val name: String,
    val state: TunnelState,
    val mode: BackendMode = BackendMode.UNKNOWN,
    val activeConfig: ActiveConfig? = null,
    // A multihop entry's live config and stats
    val outerActiveConfig: ActiveConfig? = null,
    val recoveryAttempts: Int = 0,
    val uptime: Long? = null,
    val activeProxyConfig: ProxyConfigDto? = null,
    // Fingerprint of the app rules the tunnel carries, null when it has none
    val appSplitFingerprint: String? = null,
)
