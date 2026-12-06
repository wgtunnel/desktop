package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.textbox.InlineEditableTitle

@Composable
fun EditableTunnelTitle(name: String, onRename: suspend (String) -> Boolean) {
    InlineEditableTitle(
        text = name,
        onCommit = onRename,
        textStyle = MaterialTheme.typography.titleLarge,
    )
}
