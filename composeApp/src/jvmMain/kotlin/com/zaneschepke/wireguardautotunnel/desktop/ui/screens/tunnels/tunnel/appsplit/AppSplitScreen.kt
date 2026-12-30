package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.appsplit

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.*
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.LocalToaster
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.dialog.InfoDialog
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scaffold.NestedSettingsScaffold
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.toast.showToast
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.appsplit.components.*
import com.zaneschepke.wireguardautotunnel.desktop.ui.sideeffects.AppSideEffect
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.AppSplitViewModel
import java.io.File
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun AppSplitScreen(viewModel: AppSplitViewModel) {
    val toaster = LocalToaster.current
    val uiState by viewModel.collectAsState()

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is AppSideEffect.Toast -> toaster.showToast(sideEffect)
            else -> Unit
        }
    }

    uiState.pendingInterpreter?.let { path ->
        val name = File(path).name
        InfoDialog(
            onAttest = viewModel::onConfirmInterpreter,
            onDismiss = viewModel::onDismissInterpreter,
            title = stringResource(Res.string.app_split_interpreter_title, name),
            body = { DescriptionText(stringResource(Res.string.app_split_interpreter_desc, name)) },
            confirmText = stringResource(Res.string.app_split_add_anyway),
        )
    }

    NestedSettingsScaffold(
        title =
            stringResource(
                when {
                    uiState.isBlockList -> Res.string.blocked_apps
                    uiState.isGlobal -> Res.string.split_tunneling_for_all_tunnels
                    else -> Res.string.split_tunneling
                },
            ),
        showSave = uiState.isDirty && !uiState.unsupported,
        onSave = viewModel::save,
    ) { padding ->
        if (!uiState.isLoaded) return@NestedSettingsScaffold
        AppSplitList(
            uiState = uiState,
            onMode = viewModel::onMode,
            onToggle = viewModel::onToggle,
            onRemove = viewModel::onRemove,
            onRemoveMissing = viewModel::onRemoveMissing,
            onAddProgram = viewModel::onAddProgram,
            modifier = Modifier.fillMaxSize().padding(padding),
        )
    }
}
