package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.components

import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.TextStyle
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.click_to_hide
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.click_to_show
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.tooltip.CustomTooltip
import org.jetbrains.compose.resources.stringResource

@Composable
fun StatText(text: String, style: TextStyle, color: Color) {
    Text(text = text.lowercase(), style = style, color = color)
}

@Composable
fun RevealableStatText(
    value: String,
    text: @Composable (String) -> String,
    style: TextStyle,
    color: Color,
) {
    var revealed by rememberSaveable(value) { mutableStateOf(false) }
    CustomTooltip(
        text = stringResource(if (revealed) Res.string.click_to_hide else Res.string.click_to_show),
    ) {
        Text(
            text = text(if (revealed) value else MASK).lowercase(),
            style = style,
            color = color,
            modifier =
                Modifier.pointerHoverIcon(PointerIcon.Hand).clickable { revealed = !revealed },
        )
    }
}

private const val MASK = "••••••"
