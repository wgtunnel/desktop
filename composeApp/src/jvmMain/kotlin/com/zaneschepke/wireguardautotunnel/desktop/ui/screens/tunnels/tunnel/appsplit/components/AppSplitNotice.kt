package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.appsplit.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppSplitRules
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.*
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.SurfaceRow
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.AppSplitUiState
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun notice(uiState: AppSplitUiState): Pair<ImageVector, String>? {
    val support = uiState.support
    return when {
        support != null && !support.supported ->
            Icons.Outlined.WarningAmber to
                stringResource(Res.string.app_split_unsupported) +
                    "\n" +
                    stringResource(unsupportedReason(support.reason))
        uiState.managedGlobally ->
            Icons.Outlined.Public to
                stringResource(Res.string.managed_globally) +
                    "\n" +
                    stringResource(Res.string.split_override_notice)
        uiState.proxyMode && uiState.isBlockList ->
            Icons.Outlined.Info to stringResource(Res.string.blocked_apps_proxy)
        uiState.proxyMode ->
            Icons.Outlined.Info to stringResource(Res.string.split_not_applied_proxy)
        uiState.isBlockList ->
            Icons.Outlined.Block to
                stringResource(Res.string.blocked_apps) +
                    "\n" +
                    stringResource(Res.string.blocked_apps_notice)
        uiState.mode != AppSplitRules.Mode.OFF && !uiState.unsupported ->
            Icons.Outlined.Info to
                stringResource(Res.string.split_dns_notice) +
                    "\n" +
                    stringResource(Res.string.split_dns_notice_desc)
        else -> null
    }
}

private fun unsupportedReason(reason: String?): StringResource =
    when (reason) {
        "unsupported_os" -> Res.string.app_split_unsupported_os
        else -> Res.string.app_split_unsupported_unknown
    }

@Composable
fun Notice(icon: ImageVector, text: String) {
    val lines = text.split('\n', limit = 2)
    SurfaceRow(
        leading = {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        title = lines.first(),
        description = lines.getOrNull(1)?.let { { DescriptionText(it) } },
    )
}
