package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.advanced

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallSplit
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.HdrAuto
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.advanced
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.amnezia_for_all_tunnels
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.amnezia_for_all_tunnels_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.blocked_apps
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.blocked_apps_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.packet_ttl
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.packet_ttl_hint
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.packet_ttl_hotspot
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.privacy_and_censorship
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.save
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.select
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.split_tunneling
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.split_tunneling_for_all_tunnels
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.split_tunneling_for_all_tunnels_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.system_default
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.LocalNavController
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.SurfaceRow
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.SwitchWithDivider
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.dialog.InfoDialog
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.dialog.rememberRestartToApplyChanges
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.label.GroupLabel
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scaffold.NestedSettingsScaffold
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scroll.ScrollableColumn
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.textbox.ConfigurationTextBox
import com.zaneschepke.wireguardautotunnel.desktop.ui.navigation.Route
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.advanced.components.HOTSPOT_TTL
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.advanced.components.PacketTtlMenu
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.appsplit.blockedAppsSummary
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.SettingsViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState

@Composable
fun AdvancedScreen(viewModel: SettingsViewModel = koinViewModel()) {
    val navController = LocalNavController.current
    val uiState by viewModel.collectAsState()
    var ttlMenuOpen by rememberSaveable { mutableStateOf(false) }
    var ttlDialogOpen by rememberSaveable { mutableStateOf(false) }
    var ttlInput by rememberSaveable { mutableStateOf("") }
    var pendingTtl by rememberSaveable { mutableStateOf<Int?>(null) }
    val applyTtl =
        rememberRestartToApplyChanges(needsRestart = uiState.hasActiveTunnel) { restart ->
            viewModel.onPacketTtl(pendingTtl, restart)
        }
    if (!uiState.isLoaded) return

    val parsedTtl = ttlInput.trim().toIntOrNull()
    val ttlValid = ttlInput.isBlank() || parsedTtl in 1..255

    if (ttlDialogOpen) {
        InfoDialog(
            onAttest = {
                if (ttlValid) {
                    ttlDialogOpen = false
                    pendingTtl = parsedTtl
                    if (pendingTtl != uiState.settings.packetTtl) applyTtl()
                }
            },
            onDismiss = { ttlDialogOpen = false },
            title = stringResource(Res.string.packet_ttl),
            body = {
                ConfigurationTextBox(
                    value = ttlInput,
                    onValueChange = { ttlInput = it.filter(Char::isDigit).take(3) },
                    label = stringResource(Res.string.packet_ttl),
                    hint = stringResource(Res.string.packet_ttl_hint),
                    isError = !ttlValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmText = stringResource(Res.string.save),
        )
    }

    NestedSettingsScaffold(title = stringResource(Res.string.advanced)) { padding ->
        ScrollableColumn(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.Top),
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            Column {
                GroupLabel(
                    stringResource(Res.string.split_tunneling),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                SurfaceRow(
                    leading = {
                        Icon(Icons.AutoMirrored.Outlined.CallSplit, contentDescription = null)
                    },
                    title = stringResource(Res.string.split_tunneling_for_all_tunnels),
                    trailing = { modifier ->
                        SwitchWithDivider(
                            checked = uiState.settings.isGlobalSplitTunnelEnabled,
                            onClick = viewModel::onGlobalSplitTunnel,
                            modifier = modifier,
                        )
                    },
                    description = {
                        DescriptionText(
                            stringResource(Res.string.split_tunneling_for_all_tunnels_desc),
                        )
                    },
                    onClick = { navController.push(Route.GlobalAppSplit) },
                )
                SurfaceRow(
                    leading = { Icon(Icons.Outlined.Block, contentDescription = null) },
                    title = stringResource(Res.string.blocked_apps),
                    description = {
                        DescriptionText(
                            stringResource(Res.string.blocked_apps_desc) +
                                " · " +
                                blockedAppsSummary(uiState.settings.blockedApps),
                        )
                    },
                    onClick = { navController.push(Route.BlockedApps) },
                )
            }
            Column {
                GroupLabel(
                    stringResource(Res.string.privacy_and_censorship),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                SurfaceRow(
                    leading = { Icon(Icons.Outlined.HdrAuto, contentDescription = null) },
                    title = stringResource(Res.string.amnezia_for_all_tunnels),
                    trailing = { modifier ->
                        SwitchWithDivider(
                            checked = uiState.settings.isGlobalAmneziaEnabled,
                            onClick = viewModel::onGlobalAmnezia,
                            modifier = modifier,
                        )
                    },
                    description = {
                        DescriptionText(stringResource(Res.string.amnezia_for_all_tunnels_desc))
                    },
                    onClick = { navController.push(Route.GlobalAmnezia) },
                )
                Box {
                    SurfaceRow(
                        leading = { Icon(Icons.Outlined.Route, contentDescription = null) },
                        trailing = { modifier ->
                            IconButton(onClick = { ttlMenuOpen = true }, modifier = modifier) {
                                Icon(
                                    Icons.Outlined.ExpandMore,
                                    contentDescription = stringResource(Res.string.select),
                                )
                            }
                        },
                        title = stringResource(Res.string.packet_ttl),
                        description = {
                            DescriptionText(
                                when (val ttl = uiState.settings.packetTtl) {
                                    null -> stringResource(Res.string.system_default)
                                    HOTSPOT_TTL ->
                                        stringResource(Res.string.packet_ttl_hotspot, ttl)
                                    else -> ttl.toString()
                                },
                            )
                        },
                        onClick = { ttlMenuOpen = true },
                    )
                    PacketTtlMenu(
                        expanded = ttlMenuOpen,
                        ttl = uiState.settings.packetTtl,
                        onTtlChange = {
                            pendingTtl = it
                            if (it != uiState.settings.packetTtl) applyTtl()
                        },
                        onCustom = {
                            ttlInput = uiState.settings.packetTtl?.toString().orEmpty()
                            ttlDialogOpen = true
                        },
                        onDismiss = { ttlMenuOpen = false },
                    )
                }
            }
        }
    }
}
