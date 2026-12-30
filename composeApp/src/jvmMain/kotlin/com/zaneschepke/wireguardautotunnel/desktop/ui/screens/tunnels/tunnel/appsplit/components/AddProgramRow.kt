package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.appsplit.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.app_split_add_program
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.app_split_add_program_desc
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.SurfaceRow
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import org.jetbrains.compose.resources.stringResource

@Composable
fun AddProgramRow(onClick: () -> Unit) {
    SurfaceRow(
        leading = { Icon(Icons.Outlined.Add, contentDescription = null) },
        title = stringResource(Res.string.app_split_add_program),
        description = { DescriptionText(stringResource(Res.string.app_split_add_program_desc)) },
        onClick = onClick,
    )
}
