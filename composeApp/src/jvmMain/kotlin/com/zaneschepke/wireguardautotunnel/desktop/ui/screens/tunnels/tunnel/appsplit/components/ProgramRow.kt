package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.appsplit.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.*
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.SurfaceRow
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import java.io.File
import org.jetbrains.compose.resources.stringResource

@Composable
fun ProgramRow(identity: AppIdentity, onRemove: () -> Unit) {
    val title =
        when (identity.kind) {
            AppIdentity.EXECUTABLE -> File(identity.value).name
            else -> identity.value
        }
    val description =
        when (identity.kind) {
            AppIdentity.EXECUTABLE -> identity.value
            AppIdentity.FLATPAK ->
                "${stringResource(Res.string.app_split_flatpak)} · " +
                    stringResource(Res.string.app_split_not_installed)
            AppIdentity.SNAP ->
                "${stringResource(Res.string.app_split_snap)} · " +
                    stringResource(Res.string.app_split_not_installed)
            else -> stringResource(Res.string.app_split_not_installed)
        }
    SurfaceRow(
        leading = {
            Icon(
                if (identity.kind == AppIdentity.EXECUTABLE) Icons.Outlined.Terminal
                else Icons.Outlined.Apps,
                contentDescription = null,
            )
        },
        title = title,
        description = { DescriptionText(description) },
        selected = true,
        trailing = { modifier ->
            IconButton(onClick = onRemove, modifier = modifier) {
                Icon(Icons.Outlined.Delete, stringResource(Res.string.app_split_remove))
            }
        },
    )
}
