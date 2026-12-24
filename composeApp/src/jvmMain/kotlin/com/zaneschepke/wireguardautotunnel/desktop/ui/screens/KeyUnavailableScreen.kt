package com.zaneschepke.wireguardautotunnel.desktop.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.cancel
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.key_unavailable_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.key_unavailable_title
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.retry
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.start_fresh
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.start_fresh_confirm
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.start_fresh_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.start_fresh_title
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tray_exit
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.raisedSurface
import org.jetbrains.compose.resources.stringResource

@Composable
fun KeyUnavailableScreen(onRetry: () -> Unit, onExit: () -> Unit, onStartFresh: () -> Unit) {
    var confirmStartFresh by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Outlined.Lock,
            contentDescription = null,
            modifier = Modifier.size(40.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            stringResource(Res.string.key_unavailable_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 16.dp),
        )
        Text(
            stringResource(Res.string.key_unavailable_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 440.dp).padding(top = 8.dp),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(top = 24.dp),
        ) {
            OutlinedButton(onClick = onExit) { Text(stringResource(Res.string.tray_exit)) }
            Button(onClick = onRetry) {
                Text(stringResource(Res.string.retry), fontWeight = FontWeight.Bold)
            }
        }
        TextButton(
            onClick = { confirmStartFresh = true },
            colors =
                ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            modifier = Modifier.padding(top = 16.dp),
        ) {
            Text(stringResource(Res.string.start_fresh), style = MaterialTheme.typography.bodySmall)
        }
    }

    if (confirmStartFresh) {
        AlertDialog(
            onDismissRequest = { confirmStartFresh = false },
            containerColor = MaterialTheme.colorScheme.raisedSurface,
            title = { Text(stringResource(Res.string.start_fresh_title)) },
            text = { Text(stringResource(Res.string.start_fresh_desc)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmStartFresh = false
                        onStartFresh()
                    },
                    colors =
                        ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                ) {
                    Text(stringResource(Res.string.start_fresh_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmStartFresh = false }) {
                    Text(stringResource(Res.string.cancel))
                }
            },
        )
    }
}
