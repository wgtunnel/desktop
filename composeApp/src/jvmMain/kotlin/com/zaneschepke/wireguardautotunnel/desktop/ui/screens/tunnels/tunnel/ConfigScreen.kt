package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.dokar.sonner.Toast
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.live_configuration
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.no_active_tunnel_data
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.view_configuration
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.LocalToaster
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.dialog.rememberRestartToApplyChanges
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scaffold.NestedSettingsScaffold
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components.AllowedIpsHint
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components.ConfigEditor
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components.ConfigOutputTransformation
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components.ShowKeysAction
import com.zaneschepke.wireguardautotunnel.desktop.ui.sideeffects.AppSideEffect
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.TunnelViewModel
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun ConfigScreen(viewModel: TunnelViewModel, live: Boolean) {
    val toaster = LocalToaster.current
    val uiState by viewModel.collectAsState()

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is AppSideEffect.Toast ->
                toaster.show(Toast(message = sideEffect.message, type = sideEffect.type))
            else -> Unit
        }
    }

    if (!uiState.isLoaded) return

    val requestApply =
        rememberRestartToApplyChanges(
            needsRestart = uiState.isRunning,
            onSave = viewModel::saveChanges,
        )

    var showKeys by rememberSaveable { mutableStateOf(false) }
    val raw =
        if (live) {
            uiState.activeConfig?.asQuickString()
                ?: stringResource(Res.string.no_active_tunnel_data)
        } else {
            uiState.editedConfig.quickConfig
        }

    NestedSettingsScaffold(
        title =
            if (live) stringResource(Res.string.live_configuration)
            else stringResource(Res.string.view_configuration),
        showSave = !live && uiState.isDirty,
        onSave = requestApply,
        actions = {
            if (ConfigOutputTransformation.hasSecrets(raw)) {
                ShowKeysAction(showKeys) { showKeys = !showKeys }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            ConfigEditor(
                rawConfig = raw,
                isEditable = !live,
                onConfigChange = { if (!live) viewModel.onConfigUpdate(it) },
                modifier = Modifier.weight(1f),
                showKeys = showKeys,
            )
            if (!live) AllowedIpsHint(rawConfig = raw)
        }
    }
}
