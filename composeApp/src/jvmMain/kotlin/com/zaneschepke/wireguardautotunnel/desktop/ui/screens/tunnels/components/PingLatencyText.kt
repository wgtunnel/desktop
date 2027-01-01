package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.ping_unreachable
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.ErrorRed
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.HealthyGreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.WarningAmber
import org.jetbrains.compose.resources.stringResource

/** A server's average round trip in milliseconds, or unreachable when [latency] is null. */
@Composable
fun PingLatencyText(latency: Double?) {
    Text(
        text = latency?.let { "${it.toInt()}ms" } ?: stringResource(Res.string.ping_unreachable),
        style = MaterialTheme.typography.bodySmall,
        color = latencyColor(latency),
    )
}

private fun latencyColor(latency: Double?): Color =
    when {
        latency == null -> ErrorRed
        latency <= 50.0 -> HealthyGreen
        latency <= 150.0 -> WarningAmber
        else -> ErrorRed
    }
