package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.monitoring

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dokar.sonner.Toast
import com.zaneschepke.wireguardautotunnel.client.domain.enums.SeamlessRecoveryBounceDelay
import com.zaneschepke.wireguardautotunnel.client.domain.enums.StatisticRefresh
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.live_tunnel_statistics
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.monitoring_and_recovery
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.recovery_bounce_delay
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.recovery_bounce_delay_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.refresh_rate
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.seamless_recovery
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.seamless_recovery_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.statistics
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tunnel_recovery
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.LocalToaster
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.SurfaceRow
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.ThemedSwitch
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.dropdown.LabeledDropdown
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.label.GroupLabel
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scaffold.NestedSettingsScaffold
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scroll.ScrollableColumn
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import com.zaneschepke.wireguardautotunnel.desktop.ui.sideeffects.AppSideEffect
import com.zaneschepke.wireguardautotunnel.desktop.util.asLabel
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.MonitoringViewModel
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.SettingsViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun MonitoringScreen(
    viewModel: MonitoringViewModel = koinViewModel(),
    settingsViewModel: SettingsViewModel = koinViewModel(),
) {
    val toaster = LocalToaster.current
    val uiState by viewModel.collectAsState()
    val settingsState by settingsViewModel.collectAsState()

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is AppSideEffect.Toast ->
                toaster.show(Toast(message = sideEffect.message, type = sideEffect.type))
            else -> Unit
        }
    }

    if (!uiState.isLoaded || !settingsState.isLoaded) return

    val bounceDelay =
        SeamlessRecoveryBounceDelay.fromSeconds(
            settingsState.monitoring.seamlessRecoveryBounceDelaySec,
        )

    NestedSettingsScaffold(title = stringResource(Res.string.monitoring_and_recovery)) { padding ->
        ScrollableColumn(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.Top),
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) {
            Column {
                GroupLabel(
                    stringResource(Res.string.statistics),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                SurfaceRow(
                    leading = { Icon(Icons.Outlined.Analytics, contentDescription = null) },
                    title = stringResource(Res.string.live_tunnel_statistics),
                    trailing = {
                        ThemedSwitch(
                            checked = uiState.tunnelStatisticsEnabled,
                            onClick = viewModel::onLiveTunnelStatisticsChanged,
                        )
                    },
                    onClick = {
                        viewModel.onLiveTunnelStatisticsChanged(!uiState.tunnelStatisticsEnabled)
                    },
                )
                LabeledDropdown(
                    title = stringResource(Res.string.refresh_rate),
                    leading = { Icon(Icons.Outlined.Timer, contentDescription = null) },
                    currentValue = uiState.statisticRefresh,
                    onSelected = { selected ->
                        selected?.let { viewModel.onStatisticsIntervalChanged(it) }
                    },
                    options = StatisticRefresh.entries,
                    optionToString = { (it ?: StatisticRefresh.BALANCED).label },
                )
            }
            Column {
                GroupLabel(
                    stringResource(Res.string.tunnel_recovery),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                SurfaceRow(
                    leading = { Icon(Icons.Outlined.Autorenew, contentDescription = null) },
                    title = stringResource(Res.string.seamless_recovery),
                    trailing = { modifier ->
                        ThemedSwitch(
                            checked = settingsState.monitoring.seamlessRecoveryEnabled,
                            onClick = { settingsViewModel.onSeamlessRecovery(it) },
                            modifier = modifier,
                        )
                    },
                    description = {
                        DescriptionText(stringResource(Res.string.seamless_recovery_desc))
                    },
                    onClick = {
                        settingsViewModel.onSeamlessRecovery(
                            !settingsState.monitoring.seamlessRecoveryEnabled,
                        )
                    },
                )
                LabeledDropdown(
                    title = stringResource(Res.string.recovery_bounce_delay),
                    description = {
                        DescriptionText(stringResource(Res.string.recovery_bounce_delay_desc))
                    },
                    leading = { Icon(Icons.Outlined.Timer, contentDescription = null) },
                    currentValue = bounceDelay,
                    onSelected = { selected ->
                        selected?.let {
                            settingsViewModel.onSeamlessRecoveryBounceDelay(it.seconds)
                        }
                    },
                    options = SeamlessRecoveryBounceDelay.entries,
                    optionToString = { (it ?: SeamlessRecoveryBounceDelay.THIRTY).asLabel() },
                )
            }
        }
    }
}
