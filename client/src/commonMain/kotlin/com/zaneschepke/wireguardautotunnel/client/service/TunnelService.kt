package com.zaneschepke.wireguardautotunnel.client.service

import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AppSplitDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.request.StartTunnelRequest

interface TunnelService {
    suspend fun startTunnel(id: Long, request: StartTunnelRequest): Result<Unit>

    suspend fun stopTunnel(id: Long): Result<Unit>

    /** Applies new app rules to a running tunnel without restarting it. No-op when it's down. */
    suspend fun updateAppSplit(id: Long, appSplit: AppSplitDto?): Result<Unit>
}
