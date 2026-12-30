package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.appsplit.components

import androidx.compose.runtime.Composable
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.*
import com.zaneschepke.wireguardautotunnel.desktop.apps.InstalledApp
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.SurfaceRow
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.icon.SelectedIcon
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import org.jetbrains.compose.resources.stringResource

@Composable
fun InstalledAppRow(app: InstalledApp, selected: Boolean, onToggle: () -> Unit) {
    SurfaceRow(
        leading = { AppIcon(app.iconPath) },
        title = app.name,
        description = app.sourceLabel()?.let { { DescriptionText(it) } },
        selected = selected,
        trailing = if (selected) { _ -> SelectedIcon() } else null,
        onClick = onToggle,
    )
}

@Composable
private fun InstalledApp.sourceLabel(): String? =
    when (source) {
        InstalledApp.Source.FLATPAK -> stringResource(Res.string.app_split_flatpak)
        InstalledApp.Source.SNAP -> stringResource(Res.string.app_split_snap)
        InstalledApp.Source.SYSTEM -> null
    }
