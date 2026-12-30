package com.zaneschepke.wireguardautotunnel.desktop.ui.common.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun SelectedIcon() {
    Icon(
        Icons.Outlined.Check,
        contentDescription = stringResource(Res.string.selected),
        tint = MaterialTheme.colorScheme.primary,
    )
}
