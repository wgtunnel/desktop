package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zaneschepke.wireguardautotunnel.client.domain.model.DisplaySettings
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.allowed_ips_local_overlap_template
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.http_proxy_lowercase_template
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.http_proxy_protected_lowercase_template
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.recovery_attempts_template
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.socks5_proxy_lowercase_template
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.socks5_proxy_protected_lowercase_template
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.status_lowercase_template
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.uptime_lowercase_template
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.BackendMode
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelStatus
import com.zaneschepke.wireguardautotunnel.desktop.util.LocalSubnetOverlap
import com.zaneschepke.wireguardautotunnel.desktop.util.toUptimeDisplay
import dev.nucleusframework.core.runtime.Platform
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

@Composable
fun TunnelStatisticsSection(
    status: TunnelStatus?,
    display: DisplaySettings,
    modifier: Modifier = Modifier,
) {
    val now by
        produceState(System.currentTimeMillis()) {
            while (true) {
                delay(1.seconds)
                value = System.currentTimeMillis()
            }
        }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val style = MaterialTheme.typography.bodySmall
        val color = MaterialTheme.colorScheme.outline

        val statusLabel = status?.state?.asStatusLabel() ?: return@Column

        if (display.showStatus) {
            StatText(
                text = stringResource(Res.string.status_lowercase_template, statusLabel),
                style = style,
                color = color,
            )
        }
        if (display.showUptime) {
            status.uptime.toUptimeDisplay(now)?.let { uptime ->
                StatText(
                    text = stringResource(Res.string.uptime_lowercase_template, uptime),
                    style = style,
                    color = color,
                )
            }
        }
        if (display.showRestoreCount && status.recoveryAttempts > 0) {
            StatText(
                text =
                    stringResource(
                        Res.string.recovery_attempts_template,
                        status.recoveryAttempts,
                    ),
                style = style,
                color = color,
            )
        }

        val allowedIps =
            status.activeConfig
                ?.peers
                .orEmpty()
                .flatMap { it.allowedIPs.orEmpty().split(',') }
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        val checkOverlap = isMacOS && status.mode == BackendMode.VPN
        val localOverlaps by
            produceState(emptyList(), checkOverlap, allowedIps) {
                if (!checkOverlap) {
                    value = emptyList()
                    return@produceState
                }
                while (true) {
                    value = withContext(Dispatchers.IO) { LocalSubnetOverlap.find(allowedIps) }
                    delay(5.seconds)
                }
            }
        if (localOverlaps.isNotEmpty()) {
            StatText(
                text =
                    stringResource(
                        Res.string.allowed_ips_local_overlap_template,
                        localOverlaps.joinToString(", "),
                    ),
                style = style,
                color = MaterialTheme.colorScheme.error,
            )
        }

        status.activeConfig?.peers?.forEach { peer ->
            PeerStatisticsSection(peer = peer, now = now, display = display)
        }

        status.activeProxyConfig
            ?.takeIf { display.showProxy }
            ?.let { proxy ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    proxy.socks5?.let { socks5 ->
                        val protected =
                            !socks5.username.isNullOrBlank() || !socks5.password.isNullOrBlank()
                        val template =
                            if (protected) Res.string.socks5_proxy_protected_lowercase_template
                            else Res.string.socks5_proxy_lowercase_template
                        StatText(
                            text = stringResource(template, "${socks5.host}:${socks5.port}"),
                            style = style,
                            color = color,
                        )
                    }
                    proxy.http?.let { http ->
                        val protected =
                            !http.username.isNullOrBlank() || !http.password.isNullOrBlank()
                        val template =
                            if (protected) Res.string.http_proxy_protected_lowercase_template
                            else Res.string.http_proxy_lowercase_template
                        StatText(
                            text = stringResource(template, "${http.host}:${http.port}"),
                            style = style,
                            color = color,
                        )
                    }
                }
            }
    }
}

private val isMacOS = Platform.Current == Platform.MacOS
