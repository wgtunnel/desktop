package com.zaneschepke.wireguardautotunnel.client.service

import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AppSplitSupportDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.BackendStatus
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.KillSwitchConfigDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelEventDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.request.BootstrapDnsModeRequest
import kotlinx.coroutines.flow.Flow

interface BackendService {
    suspend fun setKillSwitch(enabled: Boolean, config: KillSwitchConfigDto? = null): Result<Unit>

    suspend fun setBootstrapDnsMode(mode: BootstrapDnsModeRequest): Result<Unit>

    /** Local networks reachable outside the tunnel while the firewall blocks. Empty blocks them. */
    suspend fun setLocalNetworks(networks: Set<String>): Result<Unit>

    suspend fun getStatus(): Result<BackendStatus>

    /** Whether the daemon's host can enforce per-app split tunneling. */
    suspend fun getAppSplitSupport(): Result<AppSplitSupportDto>

    fun statusFlow(): Flow<BackendStatus>

    /**
     * Tunnel events as they happen, reconnecting with the daemon. Missed events are not replayed.
     */
    fun events(): Flow<TunnelEventDto>
}
