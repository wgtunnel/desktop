package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboard
import com.dokar.sonner.Toast
import com.dokar.sonner.ToastType
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelConfig
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.add_a_tunnel
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.add_group
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.clipboard
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.create_from_scratch
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.delete_group
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.delete_group_and_tunnels
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.delete_group_and_tunnels_message
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.delete_group_message
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.delete_selected
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.delete_selected_tunnels
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.delete_tunnel
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.delete_tunnel_message
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.export_selected
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.import_from_clipboard
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.import_from_file
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.move_to_group
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.ping_servers
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.select_all
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tunnels
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.yes
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.LocalNavController
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.LocalToaster
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.dialog.InfoDialog
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.menu.OptionPickerMenu
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.menu.PickerOption
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.toast.showToast
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.tooltip.CustomTooltip
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.tooltip.RequiresDaemonTooltip
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.components.GroupNameDialog
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.components.MoveToGroupDialog
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.components.TunnelList
import com.zaneschepke.wireguardautotunnel.desktop.ui.sideeffects.AppSideEffect
import com.zaneschepke.wireguardautotunnel.desktop.util.ConfigImport
import com.zaneschepke.wireguardautotunnel.desktop.util.FileDialogs
import com.zaneschepke.wireguardautotunnel.desktop.util.text
import com.zaneschepke.wireguardautotunnel.desktop.util.toClipEntry
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.TunnelsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TunnelsScreen(viewModel: TunnelsViewModel = koinViewModel()) {

    val uiState by viewModel.collectAsState()

    var pendingDeleteIntent by remember { mutableStateOf<DeleteIntent?>(null) }
    var moveTargets by remember { mutableStateOf<List<TunnelConfig>?>(null) }
    var newGroupTargets by remember { mutableStateOf<List<TunnelConfig>?>(null) }

    val toaster = LocalToaster.current
    val navController = LocalNavController.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is AppSideEffect.Toast -> toaster.showToast(sideEffect)
            is AppSideEffect.Navigate -> navController.push(sideEffect.route)
            is AppSideEffect.ActionableToast ->
                toaster.showToast(sideEffect) {
                    scope.launch { clipboard.setClipEntry(it.toClipEntry()) }
                }
            else -> Unit
        }
    }

    pendingDeleteIntent?.let { intent ->
        InfoDialog(
            onAttest = {
                viewModel.onDelete(intent)
                pendingDeleteIntent = null
            },
            onDismiss = { pendingDeleteIntent = null },
            title =
                when (intent) {
                    is DeleteIntent.Group -> stringResource(Res.string.delete_group)
                    is DeleteIntent.GroupAndTunnels ->
                        stringResource(Res.string.delete_group_and_tunnels)
                    else -> stringResource(Res.string.delete_tunnel)
                },
            confirmText = stringResource(Res.string.yes),
            body = {
                when (intent) {
                    DeleteIntent.Selected -> {
                        Text(stringResource(Res.string.delete_selected_tunnels))
                    }
                    is DeleteIntent.Tunnel -> {
                        Text(stringResource(Res.string.delete_tunnel_message))
                    }
                    is DeleteIntent.Group -> {
                        Text(stringResource(Res.string.delete_group_message))
                    }
                    is DeleteIntent.GroupAndTunnels -> {
                        Text(stringResource(Res.string.delete_group_and_tunnels_message))
                    }
                }
            },
        )
    }

    if (!uiState.isLoaded) return

    val clipboardLabel = stringResource(Res.string.clipboard)
    var showAddMenu by remember { mutableStateOf(false) }
    val importFromFiles: () -> Unit = {
        scope.launch(Dispatchers.Main.immediate) {
            val selectedFiles =
                FileDialogs.pickFiles().getOrElse {
                    toaster.show(
                        Toast(type = ToastType.Error, message = FileDialogs.failureMessage()),
                    )
                    return@launch
                } ?: return@launch
            viewModel.onImport(withContext(Dispatchers.IO) { ConfigImport.read(selectedFiles) })
        }
    }
    val importFromClipboard: () -> Unit = {
        scope.launch {
            val text = clipboard.getClipEntry()?.text()
            viewModel.onImport(listOf(ConfigImport.fromText(clipboardLabel, text)))
        }
    }

    val addOptions =
        listOf(
            PickerOption(
                Icons.Outlined.FileOpen,
                stringResource(Res.string.import_from_file),
                {
                    showAddMenu = false
                    importFromFiles()
                },
            ),
            PickerOption(
                Icons.Outlined.ContentPaste,
                stringResource(Res.string.import_from_clipboard),
                {
                    showAddMenu = false
                    importFromClipboard()
                },
            ),
            PickerOption(
                Icons.Outlined.Edit,
                stringResource(Res.string.create_from_scratch),
                {
                    showAddMenu = false
                    viewModel.onCreateFromScratch()
                },
            ),
        )

    Scaffold(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.tunnels)) },
                actions = {
                    if (!uiState.isSelectionMode) {
                        // Only while nothing runs, or pings would go through the tunnel
                        if (uiState.tunnelItems.isNotEmpty() && !uiState.hasRunningTunnel) {
                            RequiresDaemonTooltip(daemonConnected = uiState.hasBackendStatus) {
                                CustomTooltip(text = stringResource(Res.string.ping_servers)) {
                                    IconButton(
                                        onClick = viewModel::onPingServers,
                                        enabled = uiState.hasBackendStatus && !uiState.isPinging,
                                    ) {
                                        Icon(
                                            Icons.Outlined.NetworkCheck,
                                            contentDescription =
                                                stringResource(Res.string.ping_servers),
                                        )
                                    }
                                }
                            }
                        }
                        Box {
                            CustomTooltip(text = stringResource(Res.string.add_a_tunnel)) {
                                IconButton(onClick = { showAddMenu = true }) {
                                    Icon(
                                        Icons.Outlined.Add,
                                        contentDescription =
                                            stringResource(Res.string.add_a_tunnel),
                                    )
                                }
                            }
                            OptionPickerMenu(
                                expanded = showAddMenu,
                                onDismiss = { showAddMenu = false },
                                options = addOptions,
                            )
                        }
                        return@TopAppBar
                    }
                    Row {
                        CustomTooltip(text = stringResource(Res.string.move_to_group)) {
                            IconButton(onClick = { moveTargets = uiState.selectedTunnels }) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.DriveFileMove,
                                    contentDescription = stringResource(Res.string.move_to_group),
                                )
                            }
                        }
                        CustomTooltip(text = stringResource(Res.string.select_all)) {
                            IconButton(onClick = viewModel::onSelectAll) {
                                Icon(
                                    Icons.Outlined.SelectAll,
                                    contentDescription = stringResource(Res.string.select_all),
                                )
                            }
                        }
                        CustomTooltip(text = stringResource(Res.string.delete_selected)) {
                            IconButton(onClick = { pendingDeleteIntent = DeleteIntent.Selected }) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = stringResource(Res.string.delete_selected),
                                )
                            }
                        }
                        CustomTooltip(text = stringResource(Res.string.export_selected)) {
                            IconButton(
                                onClick = { viewModel.onExportIntent(ExportIntent.Selected) },
                            ) {
                                Icon(
                                    Icons.Outlined.Download,
                                    contentDescription = stringResource(Res.string.export_selected),
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier =
                Modifier.fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.background)
                    .pointerInput(uiState.isSelectionMode) {
                        if (uiState.isSelectionMode) {
                            detectTapGestures(onPress = { viewModel.onClearSelectionMode() })
                        }
                    },
        ) {
            TunnelList(
                uiState = uiState,
                startTunnel = viewModel::onStartTunnel,
                stopTunnel = viewModel::onStopTunnel,
                viewModel::onItemsReordered,
                viewModel::onPersistReorder,
                viewModel::onSelectTunnel,
                viewModel::onDeselectTunnel,
                viewModel::onSelectTunnels,
                viewModel::onClearSelectionMode,
                { intent -> pendingDeleteIntent = intent },
                viewModel::onExportIntent,
                onToggleGroup = viewModel::onToggleGroupExpanded,
                onRenameGroup = viewModel::onRenameGroup,
                onRenameTunnel = viewModel::onRenameTunnel,
                onMoveToGroup = { moveTargets = it },
                onUngroup = viewModel::onUngroupTunnels,
                addOptions = addOptions,
            )
        }
    }

    moveTargets?.let { targets ->
        MoveToGroupDialog(
            groups = uiState.groups,
            onDismiss = { moveTargets = null },
            onSelect = { group ->
                viewModel.onMoveToGroup(group.id, targets)
                moveTargets = null
            },
            onNewGroup = {
                newGroupTargets = targets
                moveTargets = null
            },
        )
    }

    newGroupTargets?.let { targets ->
        GroupNameDialog(
            title = stringResource(Res.string.add_group),
            initialName = "",
            onDismiss = { newGroupTargets = null },
            onConfirm = { name ->
                viewModel.onCreateGroupAndMove(name, targets)
                newGroupTargets = null
            },
        )
    }
}
