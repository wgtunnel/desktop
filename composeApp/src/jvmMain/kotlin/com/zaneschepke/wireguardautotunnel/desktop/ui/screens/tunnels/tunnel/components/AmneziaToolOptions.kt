package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TheaterComedy
import androidx.compose.runtime.Composable
import com.wgtunnel.parser.AmneziaPresets.Mimic
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.enable_amnezia_compatibility
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.enable_amnezia_compatibility_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.mimic_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.mimic_dns
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.mimic_quic
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.mimic_sip
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.mimic_stun
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.remove_amnezia_compatibility
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.menu.PickerOption
import org.jetbrains.compose.resources.stringResource

@Composable
fun amneziaToolOptions(
    compatibilitySet: Boolean,
    onToggleCompatibility: () -> Unit,
    onMimic: (Mimic) -> Unit,
): List<PickerOption> {
    val mimicDesc = stringResource(Res.string.mimic_desc)
    return listOf(
        PickerOption(
            Icons.Outlined.Shield,
            stringResource(
                if (compatibilitySet) Res.string.remove_amnezia_compatibility
                else Res.string.enable_amnezia_compatibility,
            ),
            onToggleCompatibility,
            description =
                if (compatibilitySet) null
                else stringResource(Res.string.enable_amnezia_compatibility_desc),
        ),
    ) +
        Mimic.entries.map { mimic ->
            PickerOption(
                Icons.Outlined.TheaterComedy,
                mimic.label(),
                { onMimic(mimic) },
                description = mimicDesc,
            )
        }
}

@Composable
private fun Mimic.label(): String =
    stringResource(
        when (this) {
            Mimic.QUIC -> Res.string.mimic_quic
            Mimic.DNS -> Res.string.mimic_dns
            Mimic.SIP -> Res.string.mimic_sip
            Mimic.STUN -> Res.string.mimic_stun
        },
    )
