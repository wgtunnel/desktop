package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.appsplit.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.appsplit.rememberAppIcon

@Composable
fun AppIcon(path: String?) {
    val painter = rememberAppIcon(path)
    if (painter != null) {
        Image(painter, contentDescription = null, modifier = Modifier.size(24.dp))
    } else {
        Icon(Icons.Outlined.Apps, contentDescription = null)
    }
}
