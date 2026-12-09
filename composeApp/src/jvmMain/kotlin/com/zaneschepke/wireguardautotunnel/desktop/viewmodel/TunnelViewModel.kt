package com.zaneschepke.wireguardautotunnel.desktop.viewmodel

import androidx.lifecycle.ViewModel
import com.dokar.sonner.ToastType
import com.wgtunnel.parser.AmneziaPresets.Mimic
import com.wgtunnel.parser.Config
import com.zaneschepke.wireguardautotunnel.client.domain.repository.TunnelRepository
import com.zaneschepke.wireguardautotunnel.client.orchestration.TunnelCoordinator
import com.zaneschepke.wireguardautotunnel.client.service.BackendService
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.config_changes_saved
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.copy_public_key
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.keys_rotated
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tunnel_name_empty
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tunnel_name_taken
import com.zaneschepke.wireguardautotunnel.desktop.ui.sideeffects.AppSideEffect
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.TunnelUiState
import com.zaneschepke.wireguardautotunnel.desktop.util.ConfigActions
import com.zaneschepke.wireguardautotunnel.desktop.util.RenameResult
import com.zaneschepke.wireguardautotunnel.desktop.util.rename
import com.zaneschepke.wireguardautotunnel.desktop.util.replaceNameComment
import com.zaneschepke.wireguardautotunnel.desktop.util.toConfigErrorMessage
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.getString
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.syntax.Syntax
import org.orbitmvi.orbit.viewmodel.orbitContainer

class TunnelViewModel(
    private val backendService: BackendService,
    private val tunnelRepository: TunnelRepository,
    private val tunnelCoordinator: TunnelCoordinator,
    val tunnelId: Long,
) : OrbitContainerHost<TunnelUiState, TunnelUiState, AppSideEffect>, ViewModel() {

    override val container =
        orbitContainer<TunnelUiState, AppSideEffect>(
            TunnelUiState(),
            buildSettings = { repeatOnSubscribedStopTimeout = 5000L },
        ) {
            intent {
                tunnelRepository.userTunnelsFlow.collect { tunnels ->
                    val tunnel = tunnels.firstOrNull { tun -> tun.id == tunnelId }
                    reduce {
                        state.copy(
                            isLoaded = true,
                            userTunnels = tunnels,
                            currentConfig = tunnel ?: state.currentConfig,
                            editedConfig =
                                if (state.isDirty) state.editedConfig
                                else tunnel ?: state.editedConfig,
                        )
                    }
                }
            }
            intent {
                backendService
                    .statusFlow()
                    .map { status ->
                        status.activeTunnels.firstOrNull { tunnel -> tunnel.id == tunnelId }
                    }
                    .collect {
                        reduce {
                            state.copy(
                                activeConfig = it?.activeConfig ?: state.activeConfig,
                                outerActiveConfig =
                                    if (it != null) it.outerActiveConfig
                                    else state.outerActiveConfig,
                                lastStatsAtMs =
                                    it?.let { status -> state.lastStatsAtMs }
                                        ?: state.lastStatsAtMs,
                            )
                        }
                    }
            }
        }

    fun onConfigUpdate(newText: String) = intent {
        val newEdited = state.editedConfig.copy(quickConfig = newText)
        reduce { state.copy(editedConfig = newEdited, isDirty = state.currentConfig != newEdited) }
    }

    fun onRotateKeys() = intent {
        runCatching { ConfigActions.rotateKeys(state.editedConfig.quickConfig) }
            .onSuccess { rotated ->
                onConfigUpdate(rotated.config)
                postSideEffect(
                    AppSideEffect.ActionableToast(
                        id = "rotated-keys",
                        message = getString(Res.string.keys_rotated),
                        copyText = rotated.publicKey,
                        copyLabel = getString(Res.string.copy_public_key),
                        type = ToastType.Info,
                    ),
                )
            }
            .onFailure {
                postSideEffect(AppSideEffect.Toast(it.toConfigErrorMessage(), ToastType.Error))
            }
    }

    fun onToggleAmneziaCompatibility() = intent {
        runCatching { ConfigActions.toggleAmneziaCompatibility(state.editedConfig.quickConfig) }
            .onSuccess { onConfigUpdate(it) }
            .onFailure {
                postSideEffect(AppSideEffect.Toast(it.toConfigErrorMessage(), ToastType.Error))
            }
    }

    fun onMimic(mimic: Mimic) = intent {
        runCatching { ConfigActions.applyMimic(state.editedConfig.quickConfig, mimic) }
            .onSuccess { onConfigUpdate(it) }
            .onFailure {
                postSideEffect(AppSideEffect.Toast(it.toConfigErrorMessage(), ToastType.Error))
            }
    }

    /** Saves the new name right away and answers whether it was taken. */
    suspend fun rename(name: String): Boolean {
        val result = tunnelRepository.rename(tunnelId, name)
        intent { onRenameResult(result) }
        return result is RenameResult.Renamed
    }

    private suspend fun Syntax<TunnelUiState, AppSideEffect>.onRenameResult(
        result: RenameResult,
    ) {
        when (result) {
            is RenameResult.Renamed -> {
                val oldName = state.currentConfig.name
                val edited =
                    state.editedConfig.copy(
                        name = result.tunnel.name,
                        quickConfig =
                            replaceNameComment(
                                state.editedConfig.quickConfig,
                                oldName,
                                result.tunnel.name,
                            ),
                    )
                reduce {
                    state.copy(
                        currentConfig = result.tunnel,
                        editedConfig = if (state.isDirty) edited else result.tunnel,
                        isDirty = state.isDirty && edited != result.tunnel,
                    )
                }
            }
            RenameResult.Empty ->
                postSideEffect(
                    AppSideEffect.Toast(getString(Res.string.tunnel_name_empty), ToastType.Error),
                )
            is RenameResult.Taken ->
                postSideEffect(
                    AppSideEffect.Toast(
                        getString(Res.string.tunnel_name_taken, result.name),
                        ToastType.Error,
                    ),
                )
        }
    }

    fun togglePrimaryTunnel() = intent {
        val tunnel = state.currentConfig
        if (tunnel.id == 0L) return@intent
        val update = if (tunnel.isPrimaryTunnel) null else tunnel
        tunnelRepository.updatePrimaryTunnel(update)
    }

    fun onDdnsTunnel(enabled: Boolean) = intent {
        tunnelRepository.setDdnsTunnel(tunnelId, enabled)
    }

    fun onIpv6Preferred(enabled: Boolean) = intent {
        val tunnel = state.currentConfig
        val updated =
            if (!enabled) {
                tunnel.copy(preferIpv6 = false, ipv6RestoreEnabled = false)
            } else {
                tunnel.copy(preferIpv6 = true)
            }
        tunnelRepository.save(updated)
    }

    fun onIpv6Restore(enabled: Boolean) = intent {
        tunnelRepository.save(state.currentConfig.copy(ipv6RestoreEnabled = enabled))
    }

    fun onEntryTunnel(entryId: Long?) = intent {
        val tunnel = state.currentConfig
        if (tunnel.id == 0L) return@intent
        if (entryId == tunnel.id) return@intent
        if (entryId != null) {
            val entry = state.userTunnels.firstOrNull { it.id == entryId } ?: return@intent
            if (entry.entryTunnelId != null) return@intent
        }
        val updated = tunnel.copy(entryTunnelId = entryId)
        tunnelRepository.save(updated)
        reduce {
            state.copy(
                currentConfig = updated,
                editedConfig = state.editedConfig.copy(entryTunnelId = entryId),
            )
        }
        if (state.isRunning) {
            tunnelCoordinator.stopTunnel(tunnelId)
            tunnelCoordinator.startTunnel(updated)
        }
    }

    fun saveChanges(restart: Boolean = false) = intent {
        val sanitizedName = state.editedConfig.name.trim()
        if (sanitizedName.isEmpty()) {
            postSideEffect(
                AppSideEffect.Toast(getString(Res.string.tunnel_name_empty), ToastType.Error),
            )
            return@intent
        }
        val sanitizedQuick =
            state.editedConfig.quickConfig.lines().joinToString("\n") { it.trimEnd() }.trim()
        val sanitizedConfig =
            state.editedConfig.copy(name = sanitizedName, quickConfig = sanitizedQuick)

        runCatching {
            val parsed = Config.parseQuickString(sanitizedConfig.quickConfig)
            parsed.validate()
            parsed
        }
            .onSuccess { parsed ->
                // The name can be edited in the title or the config's name comment. Whichever
                // changed wins, and the title wins if both did.
                val savedName = state.currentConfig.name
                val commentName = parsed.name?.trim()?.takeIf { it.isNotEmpty() }
                val name =
                    if (
                        sanitizedName == savedName &&
                            commentName != null &&
                            commentName != savedName
                    )
                        commentName
                    else sanitizedName
                val taken = tunnelRepository.getTunnelByName(name)
                if (taken != null && taken.id != tunnelId) {
                    postSideEffect(
                        AppSideEffect.Toast(
                            getString(Res.string.tunnel_name_taken, name),
                            ToastType.Error,
                        ),
                    )
                    return@onSuccess
                }
                val toSave =
                    sanitizedConfig.copy(
                        name = name,
                        quickConfig = parsed.withName(name).asQuickString(),
                    )
                val wasRunning = state.isRunning
                tunnelRepository.save(toSave)
                reduce {
                    state.copy(
                        isDirty = false,
                        currentConfig = toSave,
                        editedConfig = toSave,
                    )
                }
                if (restart && wasRunning) {
                    tunnelCoordinator.stopTunnel(tunnelId)
                    tunnelCoordinator.startTunnel(toSave)
                }
                postSideEffect(
                    AppSideEffect.Toast(
                        getString(Res.string.config_changes_saved),
                        ToastType.Success,
                    ),
                )
            }
            .onFailure {
                postSideEffect(AppSideEffect.Toast(it.toConfigErrorMessage(), ToastType.Error))
            }
    }
}
