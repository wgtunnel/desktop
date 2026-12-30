package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewQuilt
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewHeadline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dokar.sonner.Toast
import com.zaneschepke.wireguardautotunnel.client.domain.enums.TunnelMode
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.advanced
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.advanced_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.appearance
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.backend_mode
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.backup
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.backup_and_restore
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.backup_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.dns_settings
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.general
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.kill_switch_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.kill_switch_label
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.local_logging
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.local_logging_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.local_network_sharing
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.local_network_sharing_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.monitoring_and_recovery
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.monitoring_and_recovery_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.protect_on_startup
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.protect_on_startup_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.restore
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.restore_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.sdk
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.select
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.settings
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.startup
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.startup_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tunnel
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.LocalNavController
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.LocalToaster
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.PreferenceTrailing
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.SurfaceRow
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.SwitchWithDivider
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.ThemedSwitch
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.label.GroupLabel
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.menu.OptionPickerMenu
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.menu.PickerOption
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scroll.ScrollableColumn
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.tooltip.RequiresDaemonTooltip
import com.zaneschepke.wireguardautotunnel.desktop.ui.navigation.Route
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.backup.BackupDialog as BackupDialogContent
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.backup.RestoreDialog
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.backup.RestoreReadyDialog
import com.zaneschepke.wireguardautotunnel.desktop.ui.sideeffects.AppSideEffect
import com.zaneschepke.wireguardautotunnel.desktop.util.asDescription
import com.zaneschepke.wireguardautotunnel.desktop.util.asIcon
import com.zaneschepke.wireguardautotunnel.desktop.util.asTitleString
import com.zaneschepke.wireguardautotunnel.desktop.util.desktopTunnelModes
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.BackupDialog
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.BackupViewModel
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.SettingsViewModel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = koinViewModel(),
    backupViewModel: BackupViewModel = koinViewModel(),
) {
    val navController = LocalNavController.current
    val toaster = LocalToaster.current
    val uiState by viewModel.collectAsState()
    val backupState by backupViewModel.collectAsState()

    backupViewModel.collectSideEffect { sideEffect ->
        if (sideEffect is AppSideEffect.Toast) {
            toaster.show(Toast(message = sideEffect.message, type = sideEffect.type))
        }
    }

    when (val dialog = backupState.dialog) {
        BackupDialog.None -> Unit
        BackupDialog.Backup ->
            BackupDialogContent(
                busy = backupState.busy,
                onConfirm = backupViewModel::backup,
                onDismiss = backupViewModel::dismiss,
            )
        is BackupDialog.Restore ->
            RestoreDialog(
                encrypted = dialog.encrypted,
                otherOs = dialog.otherOs,
                busy = backupState.busy,
                wrongPassword = backupState.wrongPassword,
                onConfirm = backupViewModel::restore,
                onDismiss = backupViewModel::dismiss,
            )
        BackupDialog.RestoreReady ->
            RestoreReadyDialog(onQuit = backupViewModel::quitToFinishRestore)
    }
    var showModeMenu by rememberSaveable { mutableStateOf(false) }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is AppSideEffect.Toast ->
                toaster.show(Toast(message = sideEffect.message, type = sideEffect.type))
            else -> Unit
        }
    }

    if (!uiState.isLoaded) return

    val appMode = uiState.tunnelMode

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(Res.string.settings)) }) }) {
        padding ->
        ScrollableColumn(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.Top),
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            Column {
                GroupLabel(
                    stringResource(Res.string.tunnel),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Box {
                    SurfaceRow(
                        leading = {
                            Icon(
                                vectorResource(Res.drawable.sdk),
                                contentDescription = null,
                            )
                        },
                        trailing = { modifier ->
                            val expand =
                                @Composable {
                                    IconButton(
                                        onClick = { showModeMenu = true },
                                        modifier = modifier,
                                    ) {
                                        Icon(
                                            Icons.Outlined.ExpandMore,
                                            contentDescription = stringResource(Res.string.select),
                                        )
                                    }
                                }
                            when (appMode) {
                                TunnelMode.VPN -> expand()
                                TunnelMode.PROXY -> PreferenceTrailing { expand() }
                            }
                        },
                        title = stringResource(Res.string.backend_mode),
                        description = { DescriptionText(appMode.asTitleString()) },
                        onClick = {
                            when (appMode) {
                                TunnelMode.PROXY -> navController.push(Route.ProxySettings)
                                else -> showModeMenu = true
                            }
                        },
                    )
                    OptionPickerMenu(
                        expanded = showModeMenu,
                        onDismiss = { showModeMenu = false },
                        options =
                            desktopTunnelModes().map { mode ->
                                PickerOption(
                                    leadingIcon = mode.asIcon(),
                                    label = mode.asTitleString(),
                                    description = mode.asDescription(),
                                    selected = appMode == mode,
                                    onClick = {
                                        showModeMenu = false
                                        viewModel.onTunnelMode(mode)
                                    },
                                )
                            },
                    )
                }
                SurfaceRow(
                    leading = { Icon(Icons.Outlined.Dns, contentDescription = null) },
                    title = stringResource(Res.string.dns_settings),
                    onClick = { navController.push(Route.Dns) },
                )
                SurfaceRow(
                    leading = { Icon(Icons.Outlined.MonitorHeart, contentDescription = null) },
                    title = stringResource(Res.string.monitoring_and_recovery),
                    description = {
                        DescriptionText(stringResource(Res.string.monitoring_and_recovery_desc))
                    },
                    onClick = { navController.push(Route.MonitoringAndRecovery) },
                )
                SurfaceRow(
                    leading = { Icon(Icons.Outlined.Tune, contentDescription = null) },
                    title = stringResource(Res.string.advanced),
                    description = { DescriptionText(stringResource(Res.string.advanced_desc)) },
                    onClick = { navController.push(Route.Advanced) },
                )
            }
            Column {
                GroupLabel(
                    stringResource(Res.string.kill_switch_label),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                SurfaceRow(
                    leading = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                    title = stringResource(Res.string.kill_switch_label),
                    description = { DescriptionText(stringResource(Res.string.kill_switch_desc)) },
                    enabled = uiState.daemonConnected,
                    trailing = {
                        RequiresDaemonTooltip(daemonConnected = uiState.daemonConnected) {
                            ThemedSwitch(
                                checked = uiState.lockdownEnabled,
                                enabled = uiState.daemonConnected,
                                onClick = { viewModel.onKillSwitchEnabled(it) },
                            )
                        }
                    },
                    onClick = { viewModel.onKillSwitchEnabled(!uiState.lockdownEnabled) },
                )
                SurfaceRow(
                    leading = { Icon(Icons.Outlined.Lan, contentDescription = null) },
                    title = stringResource(Res.string.local_network_sharing),
                    description = {
                        DescriptionText(stringResource(Res.string.local_network_sharing_desc))
                    },
                    enabled = uiState.lockdownEnabled && uiState.daemonConnected,
                    trailing = {
                        RequiresDaemonTooltip(daemonConnected = uiState.daemonConnected) {
                            ThemedSwitch(
                                checked = uiState.lockdown.bypassLan,
                                enabled = uiState.lockdownEnabled && uiState.daemonConnected,
                                onClick = { viewModel.onBypassLan(it) },
                            )
                        }
                    },
                    onClick = { viewModel.onBypassLan(!uiState.lockdown.bypassLan) },
                )
                SurfaceRow(
                    leading = { Icon(Icons.Outlined.RestartAlt, contentDescription = null) },
                    title = stringResource(Res.string.protect_on_startup),
                    description = {
                        DescriptionText(stringResource(Res.string.protect_on_startup_desc))
                    },
                    enabled = uiState.lockdownEnabled && uiState.daemonConnected,
                    trailing = {
                        RequiresDaemonTooltip(daemonConnected = uiState.daemonConnected) {
                            ThemedSwitch(
                                checked = uiState.lockdown.restoreOnBoot,
                                enabled = uiState.lockdownEnabled && uiState.daemonConnected,
                                onClick = { viewModel.onRestoreKillSwitchOnBoot(it) },
                            )
                        }
                    },
                    onClick = {
                        viewModel.onRestoreKillSwitchOnBoot(!uiState.lockdown.restoreOnBoot)
                    },
                )
            }
            Column {
                GroupLabel(
                    stringResource(Res.string.general),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                SurfaceRow(
                    leading = {
                        Icon(Icons.AutoMirrored.Outlined.ViewQuilt, contentDescription = null)
                    },
                    title = stringResource(Res.string.appearance),
                    onClick = { navController.push(Route.Appearance) },
                )
                SurfaceRow(
                    leading = { Icon(Icons.Outlined.ViewHeadline, contentDescription = null) },
                    title = stringResource(Res.string.local_logging),
                    trailing = { modifier ->
                        SwitchWithDivider(
                            checked = uiState.monitoring.isLocalLogsEnabled,
                            onClick = { viewModel.setLocalLogging(it) },
                            modifier = modifier,
                        )
                    },
                    description = {
                        DescriptionText(stringResource(Res.string.local_logging_desc))
                    },
                    onClick = { navController.push(Route.Logs) },
                )
                SurfaceRow(
                    leading = { Icon(Icons.Outlined.PowerSettingsNew, contentDescription = null) },
                    title = stringResource(Res.string.startup),
                    description = { DescriptionText(stringResource(Res.string.startup_desc)) },
                    onClick = { navController.push(Route.Startup) },
                )
            }
            Column(modifier = Modifier.padding(bottom = 16.dp)) {
                GroupLabel(
                    stringResource(Res.string.backup_and_restore),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                SurfaceRow(
                    leading = { Icon(Icons.Outlined.Save, contentDescription = null) },
                    title = stringResource(Res.string.backup),
                    description = { DescriptionText(stringResource(Res.string.backup_desc)) },
                    onClick = { backupViewModel.showBackup() },
                )
                SurfaceRow(
                    leading = {
                        Icon(Icons.Outlined.SettingsBackupRestore, contentDescription = null)
                    },
                    title = stringResource(Res.string.restore),
                    description = { DescriptionText(stringResource(Res.string.restore_desc)) },
                    onClick = { backupViewModel.pickRestoreFile() },
                )
            }
        }
    }
}
