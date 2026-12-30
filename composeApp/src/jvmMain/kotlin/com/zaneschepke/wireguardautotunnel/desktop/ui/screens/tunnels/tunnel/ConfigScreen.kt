package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import com.dokar.sonner.Toast
import com.dokar.sonner.ToastType
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.config_actions
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.entry_tunnel
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.exclude_lan
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.exclude_lan_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.exit_tunnel
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.live_configuration
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.no_active_tunnel_data
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.public_key_copied
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.rotate_keys
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.rotate_keys_confirm
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.rotate_keys_desc
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.LocalToaster
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.dialog.InfoDialog
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.dialog.rememberRestartToApplyChanges
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.menu.OptionPickerMenu
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.menu.PickerOption
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scaffold.NestedSettingsScaffold
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.toast.showToast
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.tooltip.CustomTooltip
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components.AllowedIpsHint
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components.ConfigEditor
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components.ConfigOutputTransformation
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components.EditableTunnelTitle
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components.PublicKeyHint
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components.ShowKeysAction
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components.amneziaToolOptions
import com.zaneschepke.wireguardautotunnel.desktop.ui.sideeffects.AppSideEffect
import com.zaneschepke.wireguardautotunnel.desktop.util.ConfigActions
import com.zaneschepke.wireguardautotunnel.desktop.util.toClipEntry
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.TunnelViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun ConfigScreen(viewModel: TunnelViewModel, live: Boolean) {
    val toaster = LocalToaster.current
    val uiState by viewModel.collectAsState()
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is AppSideEffect.Toast -> toaster.showToast(sideEffect)
            is AppSideEffect.ActionableToast ->
                toaster.showToast(sideEffect) {
                    scope.launch { clipboard.setClipEntry(it.toClipEntry()) }
                }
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
    var showActions by remember { mutableStateOf(false) }
    var confirmRotate by remember { mutableStateOf(false) }
    val copiedMessage = stringResource(Res.string.public_key_copied)

    if (confirmRotate) {
        InfoDialog(
            onAttest = {
                confirmRotate = false
                viewModel.onRotateKeys()
            },
            onDismiss = { confirmRotate = false },
            title = stringResource(Res.string.rotate_keys),
            body = { Text(stringResource(Res.string.rotate_keys_confirm)) },
            confirmText = stringResource(Res.string.rotate_keys),
        )
    }
    val entryRaw = if (live) uiState.outerActiveConfig?.asQuickString() else null
    val entryName =
        uiState.currentConfig.entryTunnelId?.let { id ->
            uiState.userTunnels.firstOrNull { it.id == id }?.name
        }
    val exitHeading =
        listOfNotNull(stringResource(Res.string.exit_tunnel), uiState.currentConfig.name)
            .joinToString(" · ")
    val entryHeading =
        listOfNotNull(stringResource(Res.string.entry_tunnel), entryName).joinToString(" · ")
    val raw =
        if (live) {
            val exit =
                uiState.activeConfig?.asQuickString()
                    ?: stringResource(Res.string.no_active_tunnel_data)
            if (entryRaw == null) exit
            else
                commentHeading(exitHeading) +
                    exit.trimEnd() +
                    "\n\n" +
                    commentHeading(entryHeading) +
                    entryRaw
        } else {
            uiState.editedConfig.quickConfig
        }

    NestedSettingsScaffold(
        title = if (live) stringResource(Res.string.live_configuration) else null,
        titleContent =
            if (live) null
            else {
                { EditableTunnelTitle(uiState.currentConfig.name, viewModel::rename) }
            },
        showSave = !live && uiState.isDirty,
        onSave = requestApply,
        actions = {
            if (ConfigOutputTransformation.hasSecrets(raw)) {
                ShowKeysAction(showKeys) { showKeys = !showKeys }
            }
            // Hidden while the text doesn't parse, since every action rewrites it
            val compatibilitySet =
                if (live) null else remember(raw) { ConfigActions.isAmneziaCompatibilitySet(raw) }
            val canExcludeLan =
                if (live) null else remember(raw) { ConfigActions.canExcludeLan(raw) }
            if (compatibilitySet != null) {
                Box {
                    CustomTooltip(text = stringResource(Res.string.config_actions)) {
                        IconButton(onClick = { showActions = true }) {
                            Icon(
                                Icons.Outlined.MoreVert,
                                contentDescription = stringResource(Res.string.config_actions),
                            )
                        }
                    }
                    OptionPickerMenu(
                        expanded = showActions,
                        onDismiss = { showActions = false },
                        options =
                            listOf(
                                PickerOption(
                                    Icons.Outlined.Key,
                                    stringResource(Res.string.rotate_keys),
                                    {
                                        showActions = false
                                        confirmRotate = true
                                    },
                                    description = stringResource(Res.string.rotate_keys_desc),
                                ),
                            ) +
                                (if (canExcludeLan == true) {
                                    listOf(
                                        PickerOption(
                                            Icons.Outlined.Lan,
                                            stringResource(Res.string.exclude_lan),
                                            {
                                                showActions = false
                                                viewModel.onExcludeLan()
                                            },
                                            description =
                                                stringResource(Res.string.exclude_lan_desc),
                                        ),
                                    )
                                } else {
                                    emptyList()
                                }) +
                                amneziaToolOptions(
                                    compatibilitySet = compatibilitySet,
                                    onToggleCompatibility = {
                                        showActions = false
                                        viewModel.onToggleAmneziaCompatibility()
                                    },
                                    onMimic = {
                                        showActions = false
                                        viewModel.onMimic(it)
                                    },
                                ),
                    )
                }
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
            if (!live) {
                PublicKeyHint(
                    rawConfig = raw,
                    onCopy = { key ->
                        scope.launch { clipboard.setClipEntry(key.toClipEntry()) }
                        toaster.show(Toast(copiedMessage, ToastType.Success))
                    },
                )
                AllowedIpsHint(rawConfig = raw)
            }
        }
    }
}

private fun commentHeading(title: String): String {
    val rule = "# " + "-".repeat(40)
    return "$rule\n# $title\n$rule\n"
}
