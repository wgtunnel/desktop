package com.zaneschepke.wireguardautotunnel.desktop.ui.theme

import androidx.compose.ui.graphics.Color

val OffWhite = Color(0xFFF2F2F4)
val CoolGray = Color(0xFF8D9D9F)
val LightGrey = Color(0xFFECEDEF)
val Aqua = Color(0xFF76BEBD)
val Plantation = Color(0xFF2E3538)
val Shark = Color(0xFF21272A)
val BalticSea = Color(0xFF1C1B1F)

// A darker Shark, for the Darker dark background
val DeepShark = Color(0xFF1A1F21)

// The accent color swatches, Aqua is the default
val AccentPresets =
    listOf(
        Aqua,
        Color(0xFF6A9FE8),
        Color(0xFF8A85E6),
        Color(0xFFB57EDC),
        Color(0xFFE07BA6),
        Color(0xFFE5826F),
        Color(0xFFE2B45A),
        Color(0xFF7DBF7A),
    )

// Config syntax colors, fixed so they stand out from the accent. Darker on light backgrounds.
val ConfigHeaderColor = Color(0xFFBB86FC)
val ConfigKeyColor = Color(0xFF03DAC5)
val ConfigHeaderColorLight = Color(0xFF7B3FC4)
val ConfigKeyColorLight = Color(0xFF00796B)

// Status colors
val HealthyGreen = Color(0xFF26A69A)
val ErrorRed = Color(0xFFE53935)
val WarningAmber = Color(0xFFFFB300)
val Heart = Color(0xFFDB61A2)
val Disabled = CoolGray.copy(alpha = 0.4f)
