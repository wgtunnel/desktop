package com.zaneschepke.wireguardautotunnel.desktop.ui.theme

import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.materialkolor.dynamicColorScheme
import com.materialkolor.ktx.animateColorScheme
import com.zaneschepke.wireguardautotunnel.client.data.model.DarkBackground
import com.zaneschepke.wireguardautotunnel.client.data.model.Theme
import com.zaneschepke.wireguardautotunnel.desktop.util.linuxAccentColor
import dev.nucleusframework.core.runtime.Platform
import dev.nucleusframework.darkmodedetector.isSystemInDarkMode
import dev.nucleusframework.systemcolor.systemAccentColor

data class ThemeConfig(
    val theme: Theme = Theme.SYSTEM,
    val darkBackground: DarkBackground = DarkBackground.DEFAULT,
    // The OS accent color. Keeps seedColor for when it's turned off.
    val useSystemColors: Boolean = false,
    // ARGB of the chosen accent, null for the default Aqua
    val seedColor: Int? = null,
) {
    val accent: Color
        get() = seedColor?.let { Color(it) } ?: Aqua

    fun isDark(systemDark: Boolean): Boolean =
        when (theme) {
            Theme.SYSTEM -> systemDark
            Theme.LIGHT -> false
            Theme.DARK -> true
        }
}

val DarkBackground.color: Color
    get() =
        when (this) {
            DarkBackground.DEFAULT -> BalticSea
            DarkBackground.DARKER -> DeepShark
            DarkBackground.DARKEST -> Color(0xFF121212)
            DarkBackground.BLACK -> Color.Black
        }

internal fun accentColorScheme(
    config: ThemeConfig,
    isDark: Boolean,
    accent: Color = config.accent,
): ColorScheme =
    dynamicColorScheme(seedColor = accent, isDark = isDark)
        .let {
            if (isDark) it.withDarkBackground(config.darkBackground) else it.withLightBackground()
        }
        .let {
            // The swatch the user picks is the color they get, unless it would be unreadable as
            // text on the screens' surface, then the generated shade of it is used
            val primary =
                if (contrast(accent, it.surface) >= MIN_ACCENT_CONTRAST) accent else it.primary
            it.copy(primary = primary, onPrimary = contentColorFor(primary))
        }


private fun ColorScheme.withDarkBackground(shade: DarkBackground): ColorScheme {
    // The default dark keeps its lighter surface for rows
    val surface = if (shade == DarkBackground.DEFAULT) Shark else shade.color
    return copy(
        background = surface,
        surface = surface,
        surfaceDim = shade.color,
        surfaceBright = surface.lighten(0.12f),
        surfaceContainerLowest = shade.color,
        surfaceContainerLow = surface.lighten(0.04f),
        surfaceContainer = surface.lighten(0.06f),
        surfaceContainerHigh = surface.lighten(0.09f),
        surfaceContainerHighest = surface.lighten(0.12f),
        surfaceVariant = surface.lighten(0.12f),
    )
}

/** Keeps the app's light background and surface, the rest comes from the accent */
private fun ColorScheme.withLightBackground(): ColorScheme =
    copy(background = OffWhite, surface = OffWhite)

private fun Color.lighten(fraction: Float): Color =
    Color(
        red = red + (1f - red) * fraction,
        green = green + (1f - green) * fraction,
        blue = blue + (1f - blue) * fraction,
        alpha = alpha,
    )

/** Every preset clears this on every background, so only very pale or very dark picks change */
internal const val MIN_ACCENT_CONTRAST = 1.5f

/** WCAG contrast ratio between two opaque colors */
internal fun contrast(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

/** Dark or white text, whichever reads better on [background] */
fun contentColorFor(background: Color): Color =
    if (contrast(background, BalticSea) >= contrast(background, Color.White)) BalticSea
    else Color.White

/**
 * The surface for dialogs and menus. On the darker backgrounds, where the screen is the darkest
 * shade, it's a step lighter so they stand out.
 */
val ColorScheme.raisedSurface: Color
    get() = if (surface == surfaceDim) surfaceContainer else surface

/** Darkest and Black, where faint highlights disappear */
val ColorScheme.isNearBlack: Boolean
    get() = surface.luminance() < 0.008f

/** Background tint for a selected row, stronger on near-black backgrounds so it stays visible */
val ColorScheme.selectedTint: Color
    get() = primary.copy(alpha = if (isNearBlack) 0.2f else 0.1f)

@Composable
fun WGTunnelTheme(config: ThemeConfig, content: @Composable () -> Unit) {
    val isDark = config.isDark(isSystemInDarkMode())
    val systemAccent =
        if (config.useSystemColors) {
            systemAccentColor()
                ?: remember { if (Platform.Current == Platform.Linux) linuxAccentColor() else null }
        } else null
    val accent = if (config.useSystemColors) systemAccent ?: Aqua else config.accent
    val colorScheme = remember(config, isDark, accent) { accentColorScheme(config, isDark, accent) }

    // Faint ripples and hover highlights vanish on near-black backgrounds
    val rippleConfig =
        if (colorScheme.isNearBlack) {
            RippleConfiguration(
                rippleAlpha =
                    RippleAlpha(
                        pressedAlpha = 0.3f,
                        focusedAlpha = 0.2f,
                        draggedAlpha = 0.3f,
                        hoveredAlpha = 0.2f,
                    ),
            )
        } else {
            RippleConfiguration()
        }

    CompositionLocalProvider(LocalRippleConfiguration provides rippleConfig) {
        // Animates each color individually so a theme change transitions smoothly
        // without tearing down and rebuilding the composition below
        MaterialTheme(
            colorScheme = animateColorScheme(colorScheme),
            typography = InterTypography(),
            content = content,
        )
    }
}
