package com.zaneschepke.wireguardautotunnel.desktop.ui.common.label

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Static on purpose: an endless pulse kept the window rendering frames while idle (#42)
@Composable
fun StatusLed(color: Color, modifier: Modifier = Modifier) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.size(28.dp)) {
        Box(
            Modifier.size(10.dp)
                .background(color, CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
        )
    }
}
