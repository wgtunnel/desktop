package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.hide_keys
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.show_keys
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.tooltip.CustomTooltip
import org.jetbrains.compose.resources.stringResource

/** Top bar toggle that reveals the private and preshared keys in a config editor. */
@Composable
fun ShowKeysAction(showKeys: Boolean, onToggle: () -> Unit) {
    val label = stringResource(if (showKeys) Res.string.hide_keys else Res.string.show_keys)
    CustomTooltip(text = label) {
        IconButton(onClick = onToggle) {
            Icon(
                if (showKeys) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                contentDescription = label,
            )
        }
    }
}
