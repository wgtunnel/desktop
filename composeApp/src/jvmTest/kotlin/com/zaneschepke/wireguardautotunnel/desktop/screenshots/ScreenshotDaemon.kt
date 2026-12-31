package com.zaneschepke.wireguardautotunnel.desktop.screenshots

import com.zaneschepke.wireguardautotunnel.client.service.BackendService
import com.zaneschepke.wireguardautotunnel.client.service.DaemonService
import com.zaneschepke.wireguardautotunnel.client.service.TunnelService
import com.zaneschepke.wireguardautotunnel.composeApp.BuildConfig
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AppSplitDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AppSplitSupportDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AutoTunnelConfigDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AutoTunnelStatusDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.BackendStatus
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.DaemonInfoDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.KillSwitchConfigDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.LogMessageDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.NetworkStatusDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelEventDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.request.BootstrapDnsModeRequest
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.request.StartTunnelRequest
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow

/** Stands in for the daemon, reporting whatever tunnels [status] holds as running. */
class ScreenshotDaemon : DaemonService, BackendService, TunnelService {
    val status = MutableStateFlow(BackendStatus())

    private val autoTunnelStatus =
        MutableStateFlow(
            AutoTunnelStatusDto(
                running = true,
                enabled = true,
                network = NetworkStatusDto(type = "wifi", ssid = "Cafe"),
            ),
        )

    override suspend fun alive() = true

    override val alive = MutableStateFlow(true)

    override val remoteInfo =
        MutableStateFlow<DaemonInfoDto?>(DaemonInfoDto(BuildConfig.APP_VERSION))

    override suspend fun setRestoreKillSwitch(enabled: Boolean) = Result.success(Unit)

    override suspend fun updateAutoTunnelConfig(plan: AutoTunnelConfigDto) = Result.success(Unit)

    override suspend fun getAutoTunnelStatus() = Result.success(autoTunnelStatus.value)

    override fun autoTunnelStatusFlow(): Flow<AutoTunnelStatusDto> = autoTunnelStatus

    override suspend fun setLocalLogging(enabled: Boolean) = Result.success(Unit)

    override suspend fun clearLogs() = Result.success(Unit)

    override suspend fun downloadLogZip() = Result.success(ByteArray(0))

    override fun logsFlow(): Flow<LogMessageDto> = never()

    override suspend fun requestRestart() = Result.success(Unit)

    override suspend fun reset() = Result.success(Unit)

    override suspend fun setKillSwitch(enabled: Boolean, config: KillSwitchConfigDto?) =
        Result.success(Unit)

    override suspend fun setBootstrapDnsMode(mode: BootstrapDnsModeRequest) = Result.success(Unit)

    override suspend fun setLocalNetworks(networks: Set<String>) = Result.success(Unit)

    override suspend fun getStatus() = Result.success(status.value)

    override suspend fun getAppSplitSupport() = Result.success(AppSplitSupportDto(supported = true))

    override fun statusFlow(): Flow<BackendStatus> = status

    override fun events(): Flow<TunnelEventDto> = never()

    override suspend fun startTunnel(id: Long, request: StartTunnelRequest) = Result.success(Unit)

    override suspend fun stopTunnel(id: Long) = Result.success(Unit)

    override suspend fun updateAppSplit(id: Long, appSplit: AppSplitDto?) = Result.success(Unit)

    private fun <T> never(): Flow<T> = flow { awaitCancellation() }
}
