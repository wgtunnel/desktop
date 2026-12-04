package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.advanced.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Numbers
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.runtime.Composable
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.packet_ttl
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.packet_ttl_custom
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.packet_ttl_custom_value
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.packet_ttl_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.packet_ttl_hotspot
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.system_default
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.menu.OptionPickerMenu
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.menu.PickerOption
import org.jetbrains.compose.resources.stringResource

const val HOTSPOT_TTL = 65
val PACKET_TTL_PRESETS = listOf(HOTSPOT_TTL, 64, 66)

@Composable
fun PacketTtlMenu(
    expanded: Boolean,
    ttl: Int?,
    onTtlChange: (Int?) -> Unit,
    onCustom: () -> Unit,
    onDismiss: () -> Unit,
) {
    val customTtl = ttl?.takeIf { it !in PACKET_TTL_PRESETS }
    val presets = PACKET_TTL_PRESETS.map { value ->
        PickerOption(
            leadingIcon =
                if (value == HOTSPOT_TTL) Icons.Outlined.WifiTethering else Icons.Outlined.Numbers,
            label =
                if (value == HOTSPOT_TTL) stringResource(Res.string.packet_ttl_hotspot, value)
                else value.toString(),
            onClick = {
                onDismiss()
                onTtlChange(value)
            },
            selected = ttl == value,
        )
    }
    OptionPickerMenu(
        expanded = expanded,
        onDismiss = onDismiss,
        title = stringResource(Res.string.packet_ttl),
        description = stringResource(Res.string.packet_ttl_desc),
        options =
            listOf(
                PickerOption(
                    leadingIcon = Icons.Outlined.SettingsBackupRestore,
                    label = stringResource(Res.string.system_default),
                    onClick = {
                        onDismiss()
                        onTtlChange(null)
                    },
                    selected = ttl == null,
                ),
            ) +
                presets +
                PickerOption(
                    leadingIcon = Icons.Outlined.Edit,
                    label =
                        if (customTtl != null)
                            stringResource(Res.string.packet_ttl_custom_value, customTtl)
                        else stringResource(Res.string.packet_ttl_custom),
                    onClick = {
                        onDismiss()
                        onCustom()
                    },
                    selected = customTtl != null,
                ),
    )
}
