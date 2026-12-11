package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wgtunnel.parser.Config
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.copy_public_key
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.public_key_hint
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.tooltip.CustomTooltip
import org.jetbrains.compose.resources.stringResource

@Composable
fun PublicKeyHint(rawConfig: String, onCopy: (String) -> Unit, modifier: Modifier = Modifier) {
    val publicKey =
        remember(rawConfig) {
            runCatching {
                Config.parseQuickString(rawConfig)
                    .`interface`
                    .privateKey
                    .takeIf { it.isNotBlank() }
                    ?.let { Config.generatePublicKeyFromPrivateKey(it) }
            }
                .getOrNull()
        } ?: return

    Row(
        modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SelectionContainer(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(Res.string.public_key_hint, publicKey),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val label = stringResource(Res.string.copy_public_key)
        CustomTooltip(text = label) {
            IconButton(onClick = { onCopy(publicKey) }) {
                Icon(Icons.Outlined.ContentCopy, label, modifier = Modifier.size(18.dp))
            }
        }
    }
}
