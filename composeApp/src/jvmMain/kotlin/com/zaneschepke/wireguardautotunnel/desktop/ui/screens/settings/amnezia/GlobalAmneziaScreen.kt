package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.amnezia

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentPasteGo
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dokar.sonner.Toast
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.amnezia_for_all_tunnels
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.amnezia_options_saved_until_enabled
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.config_actions
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.copy
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.copy_from
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.LocalToaster
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.SurfaceRow
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.dialog.InfoDialog
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.menu.OptionPickerMenu
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scaffold.NestedSettingsScaffold
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.tooltip.CustomTooltip
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components.ConfigEditor
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components.amneziaToolOptions
import com.zaneschepke.wireguardautotunnel.desktop.ui.sideeffects.AppSideEffect
import com.zaneschepke.wireguardautotunnel.desktop.util.ConfigActions
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.GlobalAmneziaViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun GlobalAmneziaScreen(viewModel: GlobalAmneziaViewModel = koinViewModel()) {
    val toaster = LocalToaster.current
    val uiState by viewModel.collectAsState()

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is AppSideEffect.Toast ->
                toaster.show(Toast(message = sideEffect.message, type = sideEffect.type))
            else -> Unit
        }
    }

    var showCopyFrom by rememberSaveable { mutableStateOf(false) }
    var copySource by rememberSaveable { mutableStateOf<Long?>(null) }
    var showActions by remember { mutableStateOf(false) }

    if (!uiState.isLoaded) return

    if (showCopyFrom) {
        InfoDialog(
            onAttest = {
                copySource?.let(viewModel::copyFrom)
                showCopyFrom = false
                copySource = null
            },
            onDismiss = {
                showCopyFrom = false
                copySource = null
            },
            title = stringResource(Res.string.copy_from),
            body = {
                Column(
                    modifier =
                        Modifier.fillMaxWidth()
                            .heightIn(max = 400.dp)
                            .verticalScroll(rememberScrollState()),
                ) {
                    uiState.tunnels.forEach { tunnel ->
                        SurfaceRow(
                            title = tunnel.name,
                            trailing =
                                if (copySource == tunnel.id) {
                                    {
                                        Icon(
                                            Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                } else null,
                            onClick = { copySource = tunnel.id },
                        )
                    }
                }
            },
            confirmText = stringResource(Res.string.copy),
        )
    }

    NestedSettingsScaffold(
        title = stringResource(Res.string.amnezia_for_all_tunnels),
        showSave = uiState.isDirty,
        onSave = viewModel::saveChanges,
        actions = {
            val compatibilitySet =
                remember(uiState.editorText) {
                    ConfigActions.isAmneziaCompatibilitySet(uiState.editorText, amneziaOnly = true)
                }
            if (compatibilitySet != null) {
                Box {
                    val label = stringResource(Res.string.config_actions)
                    CustomTooltip(text = label) {
                        IconButton(onClick = { showActions = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = label)
                        }
                    }
                    OptionPickerMenu(
                        expanded = showActions,
                        onDismiss = { showActions = false },
                        options =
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
            if (uiState.tunnels.isNotEmpty()) {
                val label = stringResource(Res.string.copy_from)
                CustomTooltip(text = label) {
                    IconButton(onClick = { showCopyFrom = true }) {
                        Icon(Icons.Outlined.ContentPasteGo, contentDescription = label)
                    }
                }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!uiState.enabled) {
                DescriptionText(
                    stringResource(Res.string.amnezia_options_saved_until_enabled),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            ConfigEditor(
                rawConfig = uiState.editorText,
                isEditable = true,
                onConfigChange = viewModel::onEditorChange,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
