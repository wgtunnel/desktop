package com.zaneschepke.wireguardautotunnel.desktop.viewmodel

import androidx.lifecycle.ViewModel
import com.dokar.sonner.ToastType
import com.zaneschepke.wireguardautotunnel.client.domain.enums.MainScreenItem
import com.zaneschepke.wireguardautotunnel.client.domain.enums.TunnelMode
import com.zaneschepke.wireguardautotunnel.client.domain.error.ClientException
import com.zaneschepke.wireguardautotunnel.client.domain.repository.AutoTunnelSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.DisplaySettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.GeneralSettingRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.MonitoringSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.SettingsStore
import com.zaneschepke.wireguardautotunnel.client.domain.repository.TunnelRepository
import com.zaneschepke.wireguardautotunnel.client.orchestration.TunnelBackendCoordinator
import com.zaneschepke.wireguardautotunnel.client.orchestration.TunnelCoordinator
import com.zaneschepke.wireguardautotunnel.client.service.BackendService
import com.zaneschepke.wireguardautotunnel.client.service.DaemonService
import com.zaneschepke.wireguardautotunnel.desktop.ui.sideeffects.AppSideEffect
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.SettingsUiState
import com.zaneschepke.wireguardautotunnel.desktop.util.asUserMessage
import kotlinx.coroutines.flow.combine
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer

class SettingsViewModel(
    private val settingsStore: SettingsStore,
    private val settingsRepository: GeneralSettingRepository,
    private val displayRepository: DisplaySettingsRepository,
    private val monitoringRepository: MonitoringSettingsRepository,
    private val tunnelRepository: TunnelRepository,
    private val autoTunnelRepository: AutoTunnelSettingsRepository,
    private val daemonService: DaemonService,
    private val tunnelBackendCoordinator: TunnelBackendCoordinator,
    private val backendService: BackendService,
    private val tunnelCoordinator: TunnelCoordinator,
) : OrbitContainerHost<SettingsUiState, SettingsUiState, AppSideEffect>, ViewModel() {

    override val container =
        orbitContainer<SettingsUiState, AppSideEffect>(
            SettingsUiState(),
            buildSettings = { repeatOnSubscribedStopTimeout = 5_000L },
        ) {
            intent {
                combine(settingsStore.flow, tunnelRepository.globalTunnelFlow) { settings, global ->
                        settings to global
                    }
                    .collect { [settings, global] ->
                        reduce {
                            state.copy(
                                isLoaded = true,
                                settings = settings.general,
                                display = settings.display,
                                lockdown = settings.lockdown,
                                monitoring = settings.monitoring,
                                dns = settings.dns,
                                globalTunnelConfig = global,
                                autoTunnel = settings.autoTunnel,
                            )
                        }
                    }
            }
            intent { daemonService.alive.collect { reduce { state.copy(daemonConnected = it) } } }
            intent {
                backendService.statusFlow().collect { status ->
                    reduce { state.copy(hasActiveTunnel = status.activeTunnels.isNotEmpty()) }
                }
            }
        }

    fun onRestoreTunnelOnBoot(enabled: Boolean) = intent {
        settingsRepository.updateRestoreTunnelOnBoot(enabled)
        if (enabled) {
            settingsRepository.updateLaunchAtLogin(true)
            if (state.autoTunnel.startOnBoot) {
                autoTunnelRepository.upsert(state.autoTunnel.copy(startOnBoot = false))
            }
        }
    }

    fun onLaunchAtLogin(enabled: Boolean) = intent {
        if (state.settings.restoreTunnelOnBoot) return@intent
        settingsRepository.updateLaunchAtLogin(enabled)
    }

    fun onPacketTtl(ttl: Int?, restart: Boolean) = intent {
        settingsRepository.updatePacketTtl(ttl)
        if (restart) tunnelCoordinator.restartActiveTunnels()
    }

    fun onMainScreenItem(item: MainScreenItem, visible: Boolean) = intent {
        displayRepository.updateMainScreenItem(item, visible)
    }

    fun onGlobalAmnezia(enabled: Boolean) = intent {
        settingsRepository.updateGlobalAmneziaEnabled(enabled)
    }

    fun onGlobalSplitTunnel(enabled: Boolean) = intent {
        settingsRepository.updateGlobalSplitTunnelEnabled(enabled)
    }

    fun onSeamlessRecovery(enabled: Boolean) = intent {
        monitoringRepository.updateSeamlessRecovery(enabled)
    }

    fun onSeamlessRecoveryBounceDelay(seconds: Int) = intent {
        monitoringRepository.updateSeamlessRecoveryBounceDelay(seconds)
    }

    fun onTunnelMode(mode: TunnelMode) = intent {
        tunnelBackendCoordinator.changeMode(mode).onFailure {
            val message = (it as? ClientException).asUserMessage()
            postSideEffect(AppSideEffect.Toast(message, ToastType.Error))
        }
    }

    fun onKillSwitchEnabled(enabled: Boolean) = intent {
        tunnelBackendCoordinator.setKillSwitchEnabled(enabled).onFailure {
            val message = (it as? ClientException).asUserMessage()
            postSideEffect(AppSideEffect.Toast(message, ToastType.Error))
        }
    }

    fun onBypassLan(enabled: Boolean) = intent {
        tunnelBackendCoordinator.setLocalNetworkSharing(enabled).onFailure {
            val message = (it as? ClientException).asUserMessage()
            postSideEffect(AppSideEffect.Toast(message, ToastType.Error))
        }
    }

    fun onAutoTunnelStartOnBoot(enabled: Boolean) = intent {
        if (state.settings.restoreTunnelOnBoot) return@intent
        autoTunnelRepository.upsert(state.autoTunnel.copy(startOnBoot = enabled))
        if (enabled) settingsRepository.updateLaunchAtLogin(true)
    }

    fun onRestoreKillSwitchOnBoot(enabled: Boolean) = intent {
        daemonService.setRestoreKillSwitch(enabled).onFailure {
            val message = (it as? ClientException).asUserMessage()
            postSideEffect(AppSideEffect.Toast(message, ToastType.Error))
        }
    }

    fun setLocalLogging(enabled: Boolean) = intent { monitoringRepository.updateLocalLogs(enabled) }
}
