package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallMerge
import androidx.compose.material.icons.automirrored.outlined.CallSplit
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.automation
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.configuration
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.ddns_auto_update
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.ddns_auto_update_description
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.edit_configuration
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.entry_tunnel
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.entry_tunnel_none
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.general
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.ipv6_settings
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.multihop
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.prefer_ipv6
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.prefer_ipv6_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.primary_tunnel
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.restore_ipv6
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.restore_ipv6_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.set_primary_tunnel
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.split_tunneling
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tunnel_fallback
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.view_live_tunnel
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.LocalNavController
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.LocalToaster
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.SurfaceRow
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.ThemedSwitch
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.dialog.rememberRestartToApplyChanges
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.label.GroupLabel
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scaffold.NestedSettingsScaffold
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scroll.ScrollableColumn
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.toast.showToast
import com.zaneschepke.wireguardautotunnel.desktop.ui.navigation.Route
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.picker.TunnelPickerKind
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.appsplit.appSplitSummary
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components.EditableTunnelTitle
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.failover.fallbackInactiveReason
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.failover.unreachableSummary
import com.zaneschepke.wireguardautotunnel.desktop.ui.sideeffects.AppSideEffect
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.TunnelViewModel
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun TunnelSettingsScreen(viewModel: TunnelViewModel) {
    val toaster = LocalToaster.current
    val navController = LocalNavController.current
    val uiState by viewModel.collectAsState()

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is AppSideEffect.Toast -> toaster.showToast(sideEffect)
            else -> Unit
        }
    }

    if (!uiState.isLoaded) return
    (
        val id,
        val name,
        val isPrimaryTunnel,
        val ipv6Enabled = preferIpv6,
        val ipv6RestoreEnabled,
        val isDdnsTunnel,
        val entryTunnelId,
        val appSplit) =
        uiState.currentConfig
    val selectedEntry = uiState.userTunnels.firstOrNull { it.id == entryTunnelId }
    val entryLabel = selectedEntry?.name ?: stringResource(Res.string.entry_tunnel_none)

    val requestApply =
        rememberRestartToApplyChanges(
            needsRestart = uiState.isRunning,
            onSave = viewModel::saveChanges,
        )

    NestedSettingsScaffold(
        showSave = uiState.isDirty,
        onSave = requestApply,
        titleContent = { EditableTunnelTitle(name, viewModel::rename) },
    ) { padding ->
        ScrollableColumn(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Top),
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            Column {
                GroupLabel(
                    stringResource(Res.string.configuration),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                SurfaceRow(
                    leading = { Icon(Icons.Outlined.Description, contentDescription = null) },
                    title = stringResource(Res.string.edit_configuration),
                    onClick = { navController.push(Route.Config(id)) },
                )
                if (uiState.activeConfig != null) {
                    SurfaceRow(
                        leading = { Icon(Icons.Outlined.Bolt, contentDescription = null) },
                        title = stringResource(Res.string.view_live_tunnel),
                        onClick = { navController.push(Route.LiveConfig(id)) },
                    )
                }
            }
            Column {
                GroupLabel(
                    stringResource(Res.string.general),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                SurfaceRow(
                    leading = { Icon(Icons.Outlined.Star, contentDescription = null) },
                    title = stringResource(Res.string.primary_tunnel),
                    description = {
                        DescriptionText(stringResource(Res.string.set_primary_tunnel))
                    },
                    trailing = {
                        ThemedSwitch(
                            checked = isPrimaryTunnel,
                            onClick = { viewModel.togglePrimaryTunnel() },
                        )
                    },
                    onClick = { viewModel.togglePrimaryTunnel() },
                )
            }
            Column {
                GroupLabel(
                    stringResource(Res.string.split_tunneling),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                SurfaceRow(
                    leading = {
                        Icon(Icons.AutoMirrored.Outlined.CallSplit, contentDescription = null)
                    },
                    title = stringResource(Res.string.split_tunneling),
                    description = {
                        DescriptionText(
                            appSplitSummary(appSplit, uiState.isGlobalSplitEnabled),
                        )
                    },
                    onClick = { navController.push(Route.AppSplit(id)) },
                )
            }
            Column {
                GroupLabel(
                    stringResource(Res.string.multihop),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                SurfaceRow(
                    leading = {
                        Icon(Icons.AutoMirrored.Outlined.CallMerge, contentDescription = null)
                    },
                    title = stringResource(Res.string.entry_tunnel),
                    description = { DescriptionText(entryLabel) },
                    onClick = {
                        navController.push(Route.TunnelPicker(TunnelPickerKind.ENTRY, id))
                    },
                )
            }
            Column {
                GroupLabel(
                    stringResource(Res.string.ipv6_settings),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                SurfaceRow(
                    leading = { Icon(Icons.Outlined.Public, contentDescription = null) },
                    title = stringResource(Res.string.prefer_ipv6),
                    trailing = {
                        ThemedSwitch(
                            checked = ipv6Enabled,
                            onClick = { viewModel.onIpv6Preferred(it) },
                        )
                    },
                    description = { DescriptionText(stringResource(Res.string.prefer_ipv6_desc)) },
                    onClick = { viewModel.onIpv6Preferred(!ipv6Enabled) },
                )
                SurfaceRow(
                    leading = { Icon(Icons.Outlined.Restore, contentDescription = null) },
                    title = stringResource(Res.string.restore_ipv6),
                    enabled = ipv6Enabled,
                    description = { DescriptionText(stringResource(Res.string.restore_ipv6_desc)) },
                    trailing = {
                        ThemedSwitch(
                            checked = ipv6RestoreEnabled,
                            onClick = { viewModel.onIpv6Restore(it) },
                            enabled = ipv6Enabled,
                        )
                    },
                    onClick = { viewModel.onIpv6Restore(!ipv6RestoreEnabled) },
                )
            }
            Column {
                GroupLabel(
                    stringResource(Res.string.automation),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                SurfaceRow(
                    leading = { Icon(Icons.Outlined.Dns, contentDescription = null) },
                    title = stringResource(Res.string.ddns_auto_update),
                    description = {
                        DescriptionText(stringResource(Res.string.ddns_auto_update_description))
                    },
                    trailing = {
                        ThemedSwitch(
                            checked = isDdnsTunnel,
                            onClick = { viewModel.onDdnsTunnel(it) },
                        )
                    },
                    onClick = { viewModel.onDdnsTunnel(!isDdnsTunnel) },
                )
                SurfaceRow(
                    leading = {
                        Icon(Icons.Outlined.SettingsBackupRestore, contentDescription = null)
                    },
                    title = stringResource(Res.string.tunnel_fallback),
                    description = { DescriptionText(unreachableSummary(uiState)) },
                    inactiveReason = uiState.fallbackInactiveReason()?.let { stringResource(it) },
                    onClick = { navController.push(Route.Failover(id)) },
                )
            }
        }
    }
}
