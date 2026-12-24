package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.autotunnel.wifi.rules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.trusted_bssid
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.trusted_wifi_names
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tunnel_mapping
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.wildcard_bssid_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.wildcard_wifi_desc
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.LocalToaster
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scaffold.NestedSettingsScaffold
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scroll.ScrollableColumn
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.toast.showToast
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.autotunnel.components.NetworkRuleInput
import com.zaneschepke.wireguardautotunnel.desktop.ui.sideeffects.AppSideEffect
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.AutoTunnelViewModel
import dev.nucleusframework.core.runtime.Platform
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

/** The Wi-Fi names, and BSSIDs on Linux, that map to one tunnel. */
@Composable
fun WifiRulesScreen(tunnelId: Long, viewModel: AutoTunnelViewModel = koinViewModel()) {
    val toaster = LocalToaster.current
    val uiState by viewModel.collectAsState()
    var currentSsidText by rememberSaveable { mutableStateOf("") }
    var currentBssidText by rememberSaveable { mutableStateOf("") }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is AppSideEffect.Toast -> toaster.showToast(sideEffect)
            else -> Unit
        }
    }

    val tunnel = uiState.tunnels.firstOrNull { it.id == tunnelId }
    NestedSettingsScaffold(title = tunnel?.name ?: stringResource(Res.string.tunnel_mapping)) {
        padding ->
        if (!uiState.isLoaded || tunnel == null) return@NestedSettingsScaffold
        val wildcardEnabled = uiState.autoTunnelSettings.isWildcardsEnabled
        ScrollableColumn(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Top),
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            NetworkRuleInput(
                inputTitle = stringResource(Res.string.trusted_wifi_names),
                placeholder = viewModel.ssidHints.firstOrNull().orEmpty(),
                rules = tunnel.tunnelNetworks,
                onDelete = { viewModel.removeWifiMapping(tunnel, it) },
                currentText = currentSsidText,
                onValueChange = { currentSsidText = it },
                onSave = {
                    viewModel.saveWifiMapping(tunnel, it)
                    currentSsidText = ""
                },
                supportingContent =
                    if (wildcardEnabled) {
                        { DescriptionText(stringResource(Res.string.wildcard_wifi_desc)) }
                    } else null,
            )
            if (Platform.Current == Platform.Linux) {
                NetworkRuleInput(
                    inputTitle = stringResource(Res.string.trusted_bssid),
                    placeholder = viewModel.bssidHints.firstOrNull().orEmpty(),
                    rules = tunnel.tunnelBssids,
                    onDelete = { viewModel.removeBssidMapping(tunnel, it) },
                    currentText = currentBssidText,
                    onValueChange = { currentBssidText = it },
                    onSave = {
                        viewModel.saveBssidMapping(tunnel, it)
                        currentBssidText = ""
                    },
                    supportingContent =
                        if (wildcardEnabled) {
                            { DescriptionText(stringResource(Res.string.wildcard_bssid_desc)) }
                        } else null,
                )
            }
        }
    }
}
