package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.add_a_tunnel
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.docs_url
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.getting_started_client_hint
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.getting_started_guide
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.logo_mono
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.no_tunnels_title
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.menu.OptionPickerMenu
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.menu.PickerOption
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun GettingStartedSection(addOptions: List<PickerOption>, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    val url = stringResource(Res.string.docs_url)
    val buttonPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
    var showAddMenu by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.padding(horizontal = 40.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier.size(96.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
        ) {
            Icon(
                painterResource(Res.drawable.logo_mono),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp),
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(Res.string.no_tunnels_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(Res.string.getting_started_client_hint),
            modifier = Modifier.widthIn(max = 400.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Column(modifier = Modifier.width(IntrinsicSize.Max)) {
            Box {
                Button(
                    onClick = { showAddMenu = true },
                    colors =
                        ButtonDefaults.buttonColors(
                            contentColor = MaterialTheme.colorScheme.surface,
                        ),
                    contentPadding = buttonPadding,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ButtonContent(Icons.Rounded.Add, stringResource(Res.string.add_a_tunnel))
                }
                OptionPickerMenu(
                    expanded = showAddMenu,
                    onDismiss = { showAddMenu = false },
                    options =
                        addOptions.map { option ->
                            option.copy(
                                onClick = {
                                    showAddMenu = false
                                    option.onClick()
                                },
                            )
                        },
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = { uriHandler.openUri(url) },
                colors =
                    ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                border =
                    BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                contentPadding = buttonPadding,
                modifier = Modifier.fillMaxWidth(),
            ) {
                ButtonContent(Icons.Outlined.Book, stringResource(Res.string.getting_started_guide))
            }
        }
    }
}

@Composable
private fun ButtonContent(icon: ImageVector, label: String) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
    Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
}
