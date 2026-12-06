package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.appearance.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.zaneschepke.wireguardautotunnel.client.domain.enums.MainScreenItem
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.detail_endpoint_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.detail_peer
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.detail_peer_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.detail_proxy
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.detail_proxy_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.detail_recovery_attempts
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.detail_recovery_attempts_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.detail_status
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.detail_status_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.detail_uptime
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.detail_uptime_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.endpoint
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tunnel_details
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.SurfaceRow
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.ThemedSwitch
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scaffold.NestedSettingsScaffold
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scroll.ScrollableColumn
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.SettingsViewModel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState

@Composable
fun TunnelDetailsScreen(viewModel: SettingsViewModel = koinViewModel()) {
    val uiState by viewModel.collectAsState()
    if (!uiState.isLoaded) return

    NestedSettingsScaffold(title = stringResource(Res.string.tunnel_details)) { padding ->
        ScrollableColumn(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Top,
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            MainScreenItem.entries.forEach { item ->
                val checked = uiState.display.shows(item)
                SurfaceRow(
                    leading = { Icon(item.icon, contentDescription = null) },
                    title = stringResource(item.title),
                    description = { DescriptionText(stringResource(item.description)) },
                    trailing = { modifier ->
                        ThemedSwitch(
                            checked = checked,
                            onClick = { viewModel.onMainScreenItem(item, it) },
                            modifier = modifier,
                        )
                    },
                    onClick = { viewModel.onMainScreenItem(item, !checked) },
                )
            }
        }
    }
}

private val MainScreenItem.icon: ImageVector
    get() =
        when (this) {
            MainScreenItem.STATUS -> Icons.Outlined.MonitorHeart
            MainScreenItem.UPTIME -> Icons.Outlined.Timer
            MainScreenItem.RESTORE_COUNT -> Icons.Outlined.Autorenew
            MainScreenItem.PEER_DETAILS -> Icons.Outlined.Hub
            MainScreenItem.ENDPOINT -> Icons.Outlined.Public
            MainScreenItem.PROXY -> Icons.Outlined.Lan
        }

private val MainScreenItem.title: StringResource
    get() =
        when (this) {
            MainScreenItem.STATUS -> Res.string.detail_status
            MainScreenItem.UPTIME -> Res.string.detail_uptime
            MainScreenItem.RESTORE_COUNT -> Res.string.detail_recovery_attempts
            MainScreenItem.PEER_DETAILS -> Res.string.detail_peer
            MainScreenItem.ENDPOINT -> Res.string.endpoint
            MainScreenItem.PROXY -> Res.string.detail_proxy
        }

private val MainScreenItem.description: StringResource
    get() =
        when (this) {
            MainScreenItem.STATUS -> Res.string.detail_status_desc
            MainScreenItem.UPTIME -> Res.string.detail_uptime_desc
            MainScreenItem.RESTORE_COUNT -> Res.string.detail_recovery_attempts_desc
            MainScreenItem.PEER_DETAILS -> Res.string.detail_peer_desc
            MainScreenItem.ENDPOINT -> Res.string.detail_endpoint_desc
            MainScreenItem.PROXY -> Res.string.detail_proxy_desc
        }
