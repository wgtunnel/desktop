package com.zaneschepke.wireguardautotunnel.client.orchestration

import com.zaneschepke.wireguardautotunnel.client.domain.enums.TunnelMode
import com.zaneschepke.wireguardautotunnel.client.domain.repository.GeneralSettingRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.LockdownSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.service.BackendService

class TunnelBackendCoordinator(
    private val tunnelCoordinator: TunnelCoordinator,
    private val backendService: BackendService,
    private val settingsRepository: GeneralSettingRepository,
    private val lockdownRepository: LockdownSettingsRepository,
) {

    suspend fun changeMode(newMode: TunnelMode): Result<Unit> {
        val settings = settingsRepository.get()
        val oldMode = settings.selectableTunnelMode
        if (oldMode == newMode) return Result.success(Unit)

        return runCatching {
            tunnelCoordinator.stopActiveTunnels().getOrThrow()
            settingsRepository.updateTunnelMode(newMode)
        }
    }

    /**
     * A failed change sets the toggle to what the daemon enforces. The request may have failed
     * after the daemon applied it, so the toggle goes back to its old value only when the daemon
     * can't be asked.
     */
    suspend fun setKillSwitchEnabled(enabled: Boolean): Result<Unit> {
        val lockdown = lockdownRepository.get()
        return runCatching {
            lockdownRepository.updateEnabled(enabled)
            if (enabled) {
                backendService
                    .setKillSwitch(true, lockdown.copy(enabled = true).toDto())
                    .getOrThrow()
            } else {
                backendService.setKillSwitch(false).getOrThrow()
            }
        }
            .onFailure {
                val enforced = backendService.getStatus().getOrNull()?.killSwitchEnabled
                lockdownRepository.updateEnabled(enforced ?: lockdown.enabled)
            }
    }

    suspend fun setLocalNetworkSharing(enabled: Boolean): Result<Unit> {
        lockdownRepository.updateBypassLan(enabled)
        return applyLocalNetworkSharing().onFailure { lockdownRepository.updateBypassLan(!enabled) }
    }

    /** Pushes the app's setting, the source of truth, to the daemon. */
    suspend fun applyLocalNetworkSharing(): Result<Unit> =
        backendService.setLocalNetworks(lockdownRepository.get().localNetworks())

    suspend fun applyKillSwitchConfig(): Result<Unit> {
        val lockdown = lockdownRepository.get()
        if (!lockdown.enabled) return Result.success(Unit)
        return backendService.setKillSwitch(true, lockdown.toDto())
    }
}
