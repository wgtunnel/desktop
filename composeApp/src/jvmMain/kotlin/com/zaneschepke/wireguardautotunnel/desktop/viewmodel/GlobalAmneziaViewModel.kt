package com.zaneschepke.wireguardautotunnel.desktop.viewmodel

import androidx.lifecycle.ViewModel
import com.dokar.sonner.ToastType
import com.wgtunnel.parser.AmneziaPresets.Mimic
import com.wgtunnel.parser.Config
import com.wgtunnel.parser.ConfigQuickInclude
import com.wgtunnel.parser.ConfigReconciler
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelConfig
import com.zaneschepke.wireguardautotunnel.client.domain.repository.GeneralSettingRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.TunnelRepository
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.config_changes_saved
import com.zaneschepke.wireguardautotunnel.desktop.ui.sideeffects.AppSideEffect
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.GlobalAmneziaUiState
import com.zaneschepke.wireguardautotunnel.desktop.util.ConfigActions
import com.zaneschepke.wireguardautotunnel.desktop.util.toConfigErrorMessage
import kotlinx.coroutines.flow.combine
import org.jetbrains.compose.resources.getString
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer

/** Edits the Amnezia lines of the global config. Its DNS servers are edited on the DNS screen. */
class GlobalAmneziaViewModel(
    private val tunnelRepository: TunnelRepository,
    settingsRepository: GeneralSettingRepository,
) : OrbitContainerHost<GlobalAmneziaUiState, GlobalAmneziaUiState, AppSideEffect>, ViewModel() {

    override val container =
        orbitContainer<GlobalAmneziaUiState, AppSideEffect>(
            GlobalAmneziaUiState(),
            buildSettings = { repeatOnSubscribedStopTimeout = 5000L },
        ) {
            intent {
                combine(tunnelRepository.globalTunnelFlow, settingsRepository.flow) {
                        global,
                        settings ->
                        global to settings.isGlobalAmneziaEnabled
                    }
                    .collect { (global, enabled) ->
                        reduce {
                            val stored = global ?: state.stored
                            val text = amneziaText(stored)
                            state.copy(
                                isLoaded = global != null,
                                stored = stored,
                                enabled = enabled,
                                savedText = text,
                                editorText = if (state.isDirty) state.editorText else text,
                            )
                        }
                    }
            }
            intent {
                tunnelRepository.userTunnelsFlow.collect { reduce { state.copy(tunnels = it) } }
            }
        }

    /** Fills the editor with another tunnel's Amnezia values, unsaved until the user saves. */
    fun copyFrom(tunnelId: Long) = intent {
        val source = state.tunnels.firstOrNull { it.id == tunnelId } ?: return@intent
        val text = runCatching {
            amneziaText(source, strict = true)
        }
            .getOrElse {
                postSideEffect(AppSideEffect.Toast(it.toConfigErrorMessage(), ToastType.Error))
                return@intent
            }
        reduce { state.copy(editorText = text) }
    }

    fun onEditorChange(text: String) = intent { reduce { state.copy(editorText = text) } }

    fun onToggleAmneziaCompatibility() = editText {
        ConfigActions.toggleAmneziaCompatibility(it, amneziaOnly = true)
    }

    fun onMimic(mimic: Mimic) = editText { ConfigActions.applyMimic(it, mimic, amneziaOnly = true) }

    private fun editText(transform: (String) -> String) = intent {
        runCatching { transform(state.editorText) }
            .onSuccess { reduce { state.copy(editorText = it) } }
            .onFailure {
                postSideEffect(AppSideEffect.Toast(it.toConfigErrorMessage(), ToastType.Error))
            }
    }

    fun saveChanges() = intent {
        val reconciled = runCatching {
            ConfigReconciler.reconcileConfig(
                    state.stored.asConfig(),
                    Config.parseInterfaceQuickString(state.editorText),
                    ConfigReconciler.ConfigReconcilePolicy(
                        dns = false,
                        splitTunnel = false,
                        amnezia = true,
                    ),
                )
                .also { it.validate() }
        }
            .getOrElse {
                postSideEffect(AppSideEffect.Toast(it.toConfigErrorMessage(), ToastType.Error))
                return@intent
            }
        val saved = state.stored.copy(quickConfig = reconciled.asQuickString())
        tunnelRepository.save(saved)
        val text = amneziaText(saved)
        reduce { state.copy(stored = saved, savedText = text, editorText = text) }
        postSideEffect(
            AppSideEffect.Toast(getString(Res.string.config_changes_saved), ToastType.Success),
        )
    }

    private fun amneziaText(stored: TunnelConfig, strict: Boolean = false): String {
        val text = runCatching {
            stored.asConfig().asQuickString(ConfigQuickInclude.global(dns = false, amnezia = true))
        }
        return if (strict) text.getOrThrow() else text.getOrDefault("")
    }
}
