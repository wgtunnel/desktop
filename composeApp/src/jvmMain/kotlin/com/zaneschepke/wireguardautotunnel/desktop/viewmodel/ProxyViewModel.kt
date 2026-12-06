package com.zaneschepke.wireguardautotunnel.desktop.viewmodel

import androidx.lifecycle.ViewModel
import com.dokar.sonner.ToastType
import com.wgtunnel.backend.model.isValidProxyBindAddress
import com.zaneschepke.wireguardautotunnel.client.domain.repository.ProxySettingsRepository
import com.zaneschepke.wireguardautotunnel.client.orchestration.TunnelCoordinator
import com.zaneschepke.wireguardautotunnel.client.service.BackendService
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.password_no_spaces
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.proxy_bind_address_invalid
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.proxy_credentials_incomplete
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.proxy_ports_must_differ
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.proxy_settings_saved
import com.zaneschepke.wireguardautotunnel.desktop.ui.sideeffects.AppSideEffect
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.ProxyUiState
import org.jetbrains.compose.resources.getString
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer

class ProxyViewModel(
    private val proxySettingsRepository: ProxySettingsRepository,
    private val backendService: BackendService,
    private val tunnelCoordinator: TunnelCoordinator,
) : OrbitContainerHost<ProxyUiState, ProxyUiState, AppSideEffect>, ViewModel() {

    override val container =
        orbitContainer<ProxyUiState, AppSideEffect>(ProxyUiState()) {
            intent {
                proxySettingsRepository.flow.collect { settings ->
                    reduce {
                        state.copy(
                            isLoaded = true,
                            draft = settings,
                            saved = settings,
                            socksBindAddress = settings.socks5ProxyBindAddress.orEmpty(),
                            httpBindAddress = settings.httpProxyBindAddress.orEmpty(),
                            username = settings.proxyUsername.orEmpty(),
                            password = settings.proxyPassword.orEmpty(),
                        )
                    }
                }
            }
            intent {
                backendService.statusFlow().collect { status ->
                    reduce { state.copy(hasActiveTunnel = status.activeTunnels.isNotEmpty()) }
                }
            }
        }

    fun onSocks5Enabled(enabled: Boolean) = intent {
        reduce { state.copy(draft = state.draft.copy(socks5ProxyEnabled = enabled)) }
    }

    fun onHttpEnabled(enabled: Boolean) = intent {
        reduce { state.copy(draft = state.draft.copy(httpProxyEnabled = enabled)) }
    }

    fun onAllowSocks4Changed(allowed: Boolean) = intent {
        reduce { state.copy(draft = state.draft.copy(allowSocks4 = allowed)) }
    }

    fun onSocksBindChanged(value: String) = intent {
        reduce {
            state.copy(
                socksBindAddress = value,
                socksBindError = false,
                draft = state.draft.copy(socks5ProxyBindAddress = value.ifBlank { null }),
            )
        }
    }

    fun onHttpBindChanged(value: String) = intent {
        reduce {
            state.copy(
                httpBindAddress = value,
                httpBindError = false,
                draft = state.draft.copy(httpProxyBindAddress = value.ifBlank { null }),
            )
        }
    }

    fun onUsernameChanged(value: String) = intent {
        reduce {
            val updated = state.draft.copy(proxyUsername = value.ifBlank { null })
            state.copy(
                username = value,
                usernameError = false,
                draft = if (updated.canAllowSocks4) updated else updated.copy(allowSocks4 = false),
            )
        }
    }

    fun onPasswordChanged(value: String) = intent {
        reduce {
            state.copy(
                password = value,
                passwordError = false,
                draft = state.draft.copy(proxyPassword = value.ifBlank { null }),
            )
        }
    }

    fun onPasswordVisibilityChanged(visible: Boolean) = intent {
        reduce { state.copy(passwordVisible = visible) }
    }

    fun save(restart: Boolean = false) = intent {
        val draft = state.draft
        val socksInvalid =
            draft.socks5ProxyEnabled &&
                draft.socks5ProxyBindAddress?.isValidProxyBindAddress() == false
        val httpInvalid =
            draft.httpProxyEnabled && draft.httpProxyBindAddress?.isValidProxyBindAddress() == false
        if (socksInvalid || httpInvalid) {
            reduce { state.copy(socksBindError = socksInvalid, httpBindError = httpInvalid) }
            postSideEffect(
                AppSideEffect.Toast(
                    getString(Res.string.proxy_bind_address_invalid),
                    ToastType.Error,
                ),
            )
            return@intent
        }
        val config = draft.toProxyConfig()
        val socksPort = config.socks5?.port
        if (socksPort != null && socksPort == config.http?.port) {
            reduce { state.copy(socksBindError = true, httpBindError = true) }
            postSideEffect(
                AppSideEffect.Toast(getString(Res.string.proxy_ports_must_differ), ToastType.Error),
            )
            return@intent
        }
        val usernameMissing = draft.proxyUsername == null && draft.proxyPassword != null
        val passwordMissing = draft.proxyPassword == null && draft.proxyUsername != null
        if (usernameMissing || passwordMissing) {
            reduce { state.copy(usernameError = usernameMissing, passwordError = passwordMissing) }
            postSideEffect(
                AppSideEffect.Toast(
                    getString(Res.string.proxy_credentials_incomplete),
                    ToastType.Error,
                ),
            )
            return@intent
        }
        if (draft.proxyPassword?.any { it.isWhitespace() } == true) {
            reduce { state.copy(passwordError = true) }
            postSideEffect(
                AppSideEffect.Toast(getString(Res.string.password_no_spaces), ToastType.Error),
            )
            return@intent
        }
        proxySettingsRepository.upsert(state.draft)
        reduce { state.copy(saved = state.draft) }
        if (restart) tunnelCoordinator.restartActiveTunnels()
        postSideEffect(
            AppSideEffect.Toast(getString(Res.string.proxy_settings_saved), ToastType.Success),
        )
    }
}
