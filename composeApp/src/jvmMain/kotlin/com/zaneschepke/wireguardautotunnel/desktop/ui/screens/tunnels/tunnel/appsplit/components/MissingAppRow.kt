package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.appsplit.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.*
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.SurfaceRow
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.AppSplitUiState
import org.jetbrains.compose.resources.stringResource

/** Rules for an app that isn't installed now. Kept until the user removes. */
@Composable
fun MissingAppRow(app: AppSplitUiState.MissingApp, onRemove: () -> Unit) {
    val file = app.identities.singleOrNull()?.takeIf { it.app == null }
    SurfaceRow(
        leading = {
            Icon(
                if (file != null) Icons.Outlined.Terminal else Icons.Outlined.Apps,
                contentDescription = null,
            )
        },
        title = app.name,
        description = {
            DescriptionText(
                file?.let { "${it.value} · ${stringResource(Res.string.app_split_not_installed)}" }
                    ?: stringResource(Res.string.app_split_not_installed),
            )
        },
        selected = true,
        trailing = { modifier ->
            IconButton(onClick = onRemove, modifier = modifier) {
                Icon(Icons.Outlined.Delete, stringResource(Res.string.app_split_remove))
            }
        },
    )
}
