package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.picker

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallMerge
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelConfig
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelGroup
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources._default
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.entry_tunnel_add_another
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.entry_tunnel_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.entry_tunnel_none
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.entry_tunnel_none_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.fallback_position
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.fallback_tunnels_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.mapped_rules_count
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.LocalNavController
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.SurfaceRow
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scaffold.NestedSettingsScaffold
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import com.zaneschepke.wireguardautotunnel.desktop.ui.navigation.Route
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.autotunnel.wifi.MacWifiPermissionCard
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.TunnelPickerViewModel
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.TunnelViewModel
import com.zaneschepke.wireguardautotunnel.desktop.wifi.MacWifiNameCoordinator
import com.zaneschepke.wireguardautotunnel.desktop.wifi.needsLocationPrompt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.orbitmvi.orbit.compose.collectAsState as collectOrbitState

/** One searchable tunnel list for every place a tunnel is picked. */
@Composable
fun TunnelPickerScreen(
    kind: TunnelPickerKind,
    id: Long?,
    viewModel: TunnelPickerViewModel = koinViewModel(),
) {
    val data by viewModel.data.collectAsState()
    val navController = LocalNavController.current
    val scope = rememberCoroutineScope()

    // This screen's view models are cleared once it closes, so wait for the save first
    val saveAndClose: (Job) -> Unit = { job ->
        scope.launch {
            job.join()
            navController.pop()
        }
    }

    NestedSettingsScaffold(title = stringResource(kind.title)) { padding ->
        val (tunnels, groups) = data ?: return@NestedSettingsScaffold
        val modifier = Modifier.padding(padding)
        when (kind) {
            TunnelPickerKind.ENTRY,
            TunnelPickerKind.FALLBACKS -> {
                val tunnelViewModel: TunnelViewModel =
                    koinViewModel(parameters = { parametersOf(requireNotNull(id)) })
                val uiState by tunnelViewModel.collectOrbitState()
                if (!uiState.isLoaded) return@NestedSettingsScaffold
                val tunnel = uiState.currentConfig
                if (kind == TunnelPickerKind.ENTRY) {
                    EntryPicker(tunnel, tunnels, groups, modifier) {
                        saveAndClose(tunnelViewModel.onEntryTunnel(it))
                    }
                } else {
                    FallbackPicker(tunnel, tunnels, groups, modifier) {
                        tunnelViewModel.onToggleFallback(it)
                    }
                }
            }

            TunnelPickerKind.ETHERNET -> {
                val current = tunnels.firstOrNull { it.isEthernetTunnel }
                val pick: (TunnelConfig?) -> Unit = {
                    saveAndClose(viewModel.setEthernetTunnel(it))
                }
                TunnelPicker(
                    modifier = modifier,
                    tunnels = tunnels,
                    groups = groups,
                    isSelected = { it.id == current?.id },
                    topRow =
                        PickerTopRow(
                            title = stringResource(Res.string._default),
                            icon = Icons.Outlined.Star,
                            selected = current == null,
                            onClick = { pick(null) },
                        ),
                    onPick = pick,
                )
            }

            TunnelPickerKind.WIFI -> {
                val wifiNames = koinInject<MacWifiNameCoordinator>()
                val wifiStatus by wifiNames.authorization.collectAsState()
                TunnelPicker(
                    modifier = modifier,
                    tunnels = tunnels,
                    groups = groups,
                    header =
                        if (wifiStatus.needsLocationPrompt) {
                            {
                                MacWifiPermissionCard(
                                    onOpenSettings = wifiNames::openLocationSettings,
                                )
                            }
                        } else null,
                    description = { (val tunnelNetworks, val tunnelBssids) ->
                        val mapped = tunnelNetworks.size + tunnelBssids.size
                        if (mapped > 0) stringResource(Res.string.mapped_rules_count, mapped)
                        else null
                    },
                    trailing = {
                        Icon(
                            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                        )
                    },
                    onPick = { navController.push(Route.WifiRules(it.id)) },
                )
            }
        }
    }
}

@Composable
private fun EntryPicker(
    tunnel: TunnelConfig,
    tunnels: List<TunnelConfig>,
    groups: List<TunnelGroup>,
    modifier: Modifier,
    onPick: (Long?) -> Unit,
) {
    // An entry can't have an entry of its own
    val candidates = tunnels.filter { (val id, val entryTunnelId) ->
        id != tunnel.id && entryTunnelId == null
    }
    if (candidates.isEmpty()) {
        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            SurfaceRow(
                leading = {
                    Icon(Icons.AutoMirrored.Outlined.CallMerge, contentDescription = null)
                },
                title = stringResource(Res.string.entry_tunnel_add_another),
                description = { DescriptionText(stringResource(Res.string.entry_tunnel_desc)) },
            )
        }
        return
    }
    TunnelPicker(
        modifier = modifier,
        tunnels = candidates,
        groups = groups,
        isSelected = { it.id == tunnel.entryTunnelId },
        header = {
            DescriptionText(
                stringResource(Res.string.entry_tunnel_desc),
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp),
            )
        },
        topRow =
            PickerTopRow(
                title = stringResource(Res.string.entry_tunnel_none),
                description = stringResource(Res.string.entry_tunnel_none_desc),
                icon = Icons.Outlined.LinkOff,
                selected = tunnel.entryTunnelId == null,
                onClick = { onPick(null) },
            ),
        onPick = { onPick(it.id) },
    )
}

@Composable
private fun FallbackPicker(
    tunnel: TunnelConfig,
    tunnels: List<TunnelConfig>,
    groups: List<TunnelGroup>,
    modifier: Modifier,
    onToggle: (Long) -> Unit,
) {
    val chosen = tunnel.fallbackTunnelIds
    val full = chosen.size >= TunnelConfig.MAX_FALLBACKS
    TunnelPicker(
        modifier = modifier,
        tunnels = tunnels.filter { it.id != tunnel.id },
        groups = groups,
        isSelected = { it.id in chosen },
        enabled = { it.id in chosen || !full },
        header = {
            DescriptionText(
                stringResource(Res.string.fallback_tunnels_desc),
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp),
            )
        },
        description = { candidate ->
            val order = chosen.indexOf(candidate.id)
            if (order >= 0) stringResource(Res.string.fallback_position, order + 1) else null
        },
        onPick = { onToggle(it.id) },
    )
}
