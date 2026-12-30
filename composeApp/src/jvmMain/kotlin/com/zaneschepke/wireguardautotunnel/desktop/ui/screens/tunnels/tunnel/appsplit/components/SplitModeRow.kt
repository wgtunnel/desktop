package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.appsplit.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppSplitRules
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.select
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.split_mode
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.split_mode_desc
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.SurfaceRow
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.menu.OptionPickerMenu
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.menu.PickerOption
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import org.jetbrains.compose.resources.stringResource

@Composable
fun SplitModeRow(mode: AppSplitRules.Mode, onMode: (AppSplitRules.Mode) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        SurfaceRow(
            leading = { Icon(mode.icon(), contentDescription = null) },
            title = stringResource(Res.string.split_mode),
            description = { DescriptionText(stringResource(mode.label())) },
            trailing = { modifier ->
                IconButton(onClick = { expanded = true }, modifier = modifier) {
                    Icon(
                        Icons.Outlined.ExpandMore,
                        contentDescription = stringResource(Res.string.select),
                    )
                }
            },
            onClick = { expanded = true },
        )
        OptionPickerMenu(
            expanded = expanded,
            onDismiss = { expanded = false },
            title = stringResource(Res.string.split_mode),
            description = stringResource(Res.string.split_mode_desc),
            options =
                AppSplitRules.Mode.entries.map { option ->
                    PickerOption(
                        leadingIcon = option.icon(),
                        label = stringResource(option.label()),
                        description = stringResource(option.description()),
                        selected = option == mode,
                        onClick = {
                            expanded = false
                            onMode(option)
                        },
                    )
                },
        )
    }
}
