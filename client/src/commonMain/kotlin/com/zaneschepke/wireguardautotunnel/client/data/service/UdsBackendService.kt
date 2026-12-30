package com.zaneschepke.wireguardautotunnel.client.data.service

import co.touchlab.kermit.Logger
import com.zaneschepke.wireguardautotunnel.client.domain.repository.LockdownSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.service.BackendService
import com.zaneschepke.wireguardautotunnel.client.service.DaemonService
import com.zaneschepke.wireguardautotunnel.core.ipc.Routes
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AppSplitSupportDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.BackendStatus
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.KillSwitchConfigDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelEventDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.request.BootstrapDnsModeRequest
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.request.KillSwitchRequest
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.request.LocalNetworksRequest
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.websocket.*
import io.ktor.client.request.*
import io.ktor.utils.io.*
import io.ktor.websocket.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.serialization.json.Json

class UdsBackendService(
    private val client: HttpClient,
    private val json: Json,
    private val lockdownSettingsRepository: LockdownSettingsRepository,
    private val daemonService: DaemonService,
    scope: CoroutineScope,
) : BackendService {

    override suspend fun setKillSwitch(
        enabled: Boolean,
        config: KillSwitchConfigDto?,
    ): Result<Unit> {
        lockdownSettingsRepository.updateEnabled(enabled)
        if (!enabled) {
            val settings = lockdownSettingsRepository.get()
            if (settings.restoreOnBoot) {
                daemonService.setRestoreKillSwitch(false)
            }
        }

        val resolvedConfig =
            config
                ?: if (enabled) {
                    lockdownSettingsRepository.get().toDto()
                } else null

        return safeDaemonCall {
            client.put(Routes.BACKEND_KILL_SWITCH) {
                setBody(KillSwitchRequest(enabled = enabled, config = resolvedConfig))
            }
            Unit
        }
            .onFailure { lockdownSettingsRepository.updateEnabled(!enabled) }
    }

    override suspend fun setLocalNetworks(networks: Set<String>): Result<Unit> = safeDaemonCall {
        client.put(Routes.BACKEND_LOCAL_NETWORKS) { setBody(LocalNetworksRequest(networks)) }
    }

    override suspend fun setBootstrapDnsMode(mode: BootstrapDnsModeRequest): Result<Unit> =
        safeDaemonCall {
            client.put(Routes.BACKEND_BOOTSTRAP_DNS) { setBody(mode) }
            Unit
        }

    override suspend fun getStatus(): Result<BackendStatus> = runCatching {
        val response = client.get(Routes.BACKEND_STATUS)
        response.body<BackendStatus>()
    }

    override suspend fun getAppSplitSupport(): Result<AppSplitSupportDto> = runCatching {
        client.get(Routes.BACKEND_APP_SPLIT_SUPPORT).body<AppSplitSupportDto>()
    }

    override fun statusFlow(): Flow<BackendStatus> = status

    override fun events(): Flow<TunnelEventDto> = callbackFlow {
        var failureCount = 0
        while (isActive) {
            var connected = false
            try {
                client.webSocket(path = Routes.BACKEND_EVENTS_WS) {
                    connected = true
                    for (frame in incoming) {
                        if (frame is Frame.Text) {
                            trySend(json.decodeFromString<TunnelEventDto>(frame.readText()))
                        }
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (failureCount == 0) Logger.w(e) { "Tunnel event stream failed, retrying" }
            }
            failureCount = if (connected) 0 else failureCount + 1
            if (isActive) UdsDaemonService.reconnectDelay(failureCount)
        }
        awaitClose {}
    }
        .flowOn(Dispatchers.IO)

    private val status: Flow<BackendStatus> = callbackFlow {
        var failureCount = 0
        while (isActive) {
            var connected = false
            try {
                getStatus().onSuccess {
                    connected = true
                    trySend(it)
                }
                client.webSocket(path = Routes.BACKEND_STATUS_WS) {
                    connected = true
                    Logger.d { "Client: WS Connected" }
                    for (frame in incoming) {
                        if (frame is Frame.Text) {
                            val text = frame.readText()
                            val parsed = json.decodeFromString<BackendStatus>(text)
                            trySend(parsed)
                        }
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (failureCount == 0) Logger.w(e) { "Backend status stream failed, retrying" }
            }
            failureCount = if (connected) 0 else failureCount + 1
            if (isActive) UdsDaemonService.reconnectDelay(failureCount)
        }

        awaitClose {}
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)
        .shareIn(scope, SharingStarted.WhileSubscribed(5_000), replay = 1)
}
