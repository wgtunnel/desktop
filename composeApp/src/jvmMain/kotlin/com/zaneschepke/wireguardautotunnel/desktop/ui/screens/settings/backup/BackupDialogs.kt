package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RemoveRedEye
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.wgtunnel.backup.BackupArchive
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.backup
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.backup_encrypt
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.backup_password_too_short
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.backup_unencrypted_warning
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.confirm_password
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.hide_password
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.password
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.passwords_do_not_match
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.quit
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.restore
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.restore_app_rules_cleared
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.restore_app_rules_cleared_unknown_os
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.restore_confirm_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.restore_failed_wrong_password
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.restore_ready_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.restore_ready_title
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.show_password
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.ThemedSwitch
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.dialog.InfoDialog
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.textbox.ConfigurationTextBox
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.raisedSurface
import org.jetbrains.compose.resources.stringResource

@Composable
fun BackupDialog(busy: Boolean, onConfirm: (password: String?) -> Unit, onDismiss: () -> Unit) {
    var encrypt by remember { mutableStateOf(true) }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var attempted by remember { mutableStateOf(false) }
    val tooShort = !BackupArchive.isPasswordLongEnough(password)
    val mismatch = password != confirm

    InfoDialog(
        title = stringResource(Res.string.backup),
        confirmText = stringResource(Res.string.backup),
        onAttest = {
            if (busy) return@InfoDialog
            attempted = true
            if (!encrypt) onConfirm(null) else if (!tooShort && !mismatch) onConfirm(password)
        },
        onDismiss = onDismiss,
        body = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(Res.string.backup_encrypt))
                    ThemedSwitch(checked = encrypt, onClick = { encrypt = it })
                }
                if (encrypt) {
                    PasswordField(
                        value = password,
                        onValueChange = { password = it },
                        label = stringResource(Res.string.password),
                        error =
                            if (attempted && tooShort) {
                                stringResource(
                                    Res.string.backup_password_too_short,
                                    BackupArchive.MIN_PASSWORD_LENGTH,
                                )
                            } else null,
                    )
                    PasswordField(
                        value = confirm,
                        onValueChange = { confirm = it },
                        label = stringResource(Res.string.confirm_password),
                        error =
                            if (attempted && !tooShort && mismatch) {
                                stringResource(Res.string.passwords_do_not_match)
                            } else null,
                    )
                } else {
                    Text(
                        stringResource(Res.string.backup_unencrypted_warning),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
    )
}

@Composable
fun RestoreDialog(
    encrypted: Boolean,
    otherOs: String?,
    busy: Boolean,
    wrongPassword: Boolean,
    onConfirm: (password: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var password by remember { mutableStateOf("") }

    InfoDialog(
        title = stringResource(Res.string.restore),
        confirmText = stringResource(Res.string.restore),
        onAttest = {
            if (busy) return@InfoDialog
            if (!encrypted) onConfirm(null) else if (password.isNotEmpty()) onConfirm(password)
        },
        onDismiss = onDismiss,
        body = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DescriptionText(stringResource(Res.string.restore_confirm_desc))
                if (otherOs != null) {
                    DescriptionText(
                        when (otherOs) {
                            BackupArchive.OS_WINDOWS -> "Windows"
                            BackupArchive.OS_MACOS -> "macOS"
                            BackupArchive.OS_LINUX -> "Linux"
                            else -> null
                        }?.let { stringResource(Res.string.restore_app_rules_cleared, it) }
                            ?: stringResource(Res.string.restore_app_rules_cleared_unknown_os),
                    )
                }
                if (encrypted) {
                    PasswordField(
                        value = password,
                        onValueChange = { password = it },
                        label = stringResource(Res.string.password),
                        error =
                            if (wrongPassword) {
                                stringResource(Res.string.restore_failed_wrong_password)
                            } else null,
                    )
                }
            }
        },
    )
}

@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
) {
    var visible by remember { mutableStateOf(false) }
    ConfigurationTextBox(
        value = value,
        onValueChange = onValueChange,
        label = label,
        isError = error != null,
        visualTransformation =
            if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailing = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    Icons.Outlined.RemoveRedEye,
                    contentDescription =
                        stringResource(
                            if (visible) Res.string.hide_password else Res.string.show_password,
                        ),
                )
            }
        },
        supportingText = error?.let { { Text(it) } },
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Shown when the app can't restart itself. Not dismissable, the restore applies on next start. */
@Composable
fun RestoreReadyDialog(onQuit: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        containerColor = MaterialTheme.colorScheme.raisedSurface,
        title = { Text(stringResource(Res.string.restore_ready_title)) },
        text = { Text(stringResource(Res.string.restore_ready_desc)) },
        confirmButton = { TextButton(onClick = onQuit) { Text(stringResource(Res.string.quit)) } },
    )
}
