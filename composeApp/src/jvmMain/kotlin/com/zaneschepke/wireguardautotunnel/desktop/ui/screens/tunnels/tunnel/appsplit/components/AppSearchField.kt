package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.appsplit.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.clear
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.search
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.textbox.ConfigurationTextBox
import org.jetbrains.compose.resources.stringResource

@Composable
fun AppSearchField(query: String, onQueryChange: (String) -> Unit, label: String) {
    ConfigurationTextBox(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
        value = query,
        onValueChange = onQueryChange,
        label = label,
        hint = stringResource(Res.string.search),
        trailing = {
            if (query.isNotBlank()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Outlined.Close, stringResource(Res.string.clear))
                }
            } else {
                Icon(Icons.Outlined.Search, contentDescription = null)
            }
        },
    )
}
