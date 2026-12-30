package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wgtunnel.parser.Config
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.disallowed_ips_kill_switch_note
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.disallowed_ips_tip
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.effective_allowed_ips
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.effective_allowed_ips_peer
import org.jetbrains.compose.resources.stringResource

@Composable
fun AllowedIpsHint(rawConfig: String, modifier: Modifier = Modifier) {
    val peers =
        remember(rawConfig) { runCatching { Config.parseQuickString(rawConfig).peers }.getOrNull() }
    if (peers.isNullOrEmpty()) return

    val effective =
        remember(peers) {
            peers.mapIndexedNotNull { index, peer ->
                if (peer.disallowedIPs.isNullOrBlank()) null
                else index to runCatching { peer.effectiveAllowedIPs }.getOrNull().orEmpty()
            }
        }
    val fullTunnel = peers.any { peer ->
        peer.allowedIPs?.split(",")?.any { it.trim().endsWith("/0") } == true
    }

    val style = MaterialTheme.typography.bodySmall
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        when {
            effective.isNotEmpty() ->
                SelectionContainer {
                    Column {
                        effective.forEach { [index, ips] ->
                            val shown = ips.ifEmpty { "-" }
                            Text(
                                if (peers.size > 1) {
                                    stringResource(
                                        Res.string.effective_allowed_ips_peer,
                                        index + 1,
                                        shown,
                                    )
                                } else {
                                    stringResource(Res.string.effective_allowed_ips, shown)
                                },
                                style = style,
                                color = color,
                            )
                        }
                        Text(
                            stringResource(Res.string.disallowed_ips_kill_switch_note),
                            style = style,
                            color = color,
                        )
                    }
                }
            fullTunnel ->
                Text(stringResource(Res.string.disallowed_ips_tip), style = style, color = color)
        }
    }
}
