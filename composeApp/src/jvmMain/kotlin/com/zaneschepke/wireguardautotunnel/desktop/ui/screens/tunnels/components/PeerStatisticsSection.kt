package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.wgtunnel.parser.ActivePeer
import com.zaneschepke.wireguardautotunnel.client.domain.model.DisplaySettings
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.endpoint_lowercase_template
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.last_handshake_template
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.never
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.peer_failing_reason
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.peer_reason_address_family
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.peer_reason_blocked
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.peer_reason_busy
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.peer_reason_no_response
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.peer_reason_rejected
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.peer_reason_send_failed
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.peer_reason_unreachable
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.peer_template
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.status_lowercase_template
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tunnel_state_failing
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.ErrorRed
import com.zaneschepke.wireguardautotunnel.desktop.util.abbreviateKey
import com.zaneschepke.wireguardautotunnel.desktop.util.formatFileSize
import com.zaneschepke.wireguardautotunnel.desktop.util.toAgoDisplay
import org.jetbrains.compose.resources.stringResource

@Composable
fun PeerStatisticsSection(peer: ActivePeer, now: Long, display: DisplaySettings) {
    val style = MaterialTheme.typography.bodySmall
    val color = MaterialTheme.colorScheme.outline

    val rx = (peer.rxBytes ?: 0L).formatFileSize()
    val tx = (peer.txBytes ?: 0L).formatFileSize()
    val handshake =
        peer.lastHandshakeSeconds.toAgoDisplay(now) ?: stringResource(Res.string.never).lowercase()

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (display.showPeerDetails) {
            StatText(
                text = stringResource(Res.string.peer_template, peer.publicKey.abbreviateKey()),
                style = style,
                color = color,
            )
            TransferStatsRow(rx = rx, tx = tx, style = style, color = color)
            StatText(
                text = stringResource(Res.string.last_handshake_template, handshake),
                style = style,
                color = color,
            )
        }
        if (display.showEndpoint) {
            peer.endpoint?.let { endpoint ->
                RevealableStatText(
                    value = endpoint,
                    text = { stringResource(Res.string.endpoint_lowercase_template, it) },
                    style = style,
                    color = color,
                )
            }
        }
        if (display.showPeerDetails && peer.health == ActivePeer.Health.UNHEALTHY) {
            StatText(
                text = stringResource(Res.string.status_lowercase_template, peer.failingLabel()),
                style = style,
                color = ErrorRed,
            )
        }
    }
}

@Composable
private fun ActivePeer.failingLabel(): String {
    val reason =
        when (val raw = healthReason) {
            null -> return stringResource(Res.string.tunnel_state_failing)
            "no_response" -> stringResource(Res.string.peer_reason_no_response)
            "send_unreachable" -> stringResource(Res.string.peer_reason_unreachable)
            "send_address_family" -> stringResource(Res.string.peer_reason_address_family)
            "send_blocked" -> stringResource(Res.string.peer_reason_blocked)
            "send_failed" -> stringResource(Res.string.peer_reason_send_failed)
            "rejected" -> stringResource(Res.string.peer_reason_rejected)
            "busy" -> stringResource(Res.string.peer_reason_busy)
            else -> raw
        }
    return stringResource(Res.string.peer_failing_reason, reason)
}
