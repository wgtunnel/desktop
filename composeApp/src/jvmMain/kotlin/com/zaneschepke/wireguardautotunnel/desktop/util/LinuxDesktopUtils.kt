package com.zaneschepke.wireguardautotunnel.desktop.util

// Best-effort desktop environment / window manager name via the standard XDG session env vars
fun detectLinuxDesktopEnvironment(): String? =
    System.getenv("XDG_CURRENT_DESKTOP")?.split(":")?.firstOrNull { it.isNotBlank() }
        ?: System.getenv("XDG_SESSION_DESKTOP")?.takeIf { it.isNotBlank() }
        ?: System.getenv("DESKTOP_SESSION")?.takeIf { it.isNotBlank() }

private val tilingDesktops =
    setOf(
        "hyprland",
        "sway",
        "i3",
        "niri",
        "river",
        "qtile",
        "bspwm",
        "dwm",
        "awesome",
        "xmonad",
        "herbstluftwm",
        "leftwm",
        "spectrwm",
        "dwl",
        "umbriel",
        "mango",
        "miracle-wm",
        "jay",
        "pinnacle",
        "fht-compositor",
        "scroll",
    )

private val tilingSockets =
    listOf(
        "HYPRLAND_INSTANCE_SIGNATURE",
        "SWAYSOCK",
        "I3SOCK",
        "NIRI_SOCKET",
        "UMBRIEL_SOCKET",
        "FHTC_SOCKET_PATH",
    )

/** Whether the session looks like a tiling window manager, where a title bar has no use. */
fun isTilingWindowManager(): Boolean {
    val env = System.getenv()
    if (tilingSockets.any { !env[it].isNullOrBlank() }) return true
    val names =
        listOf("XDG_CURRENT_DESKTOP", "XDG_SESSION_DESKTOP", "DESKTOP_SESSION").flatMap {
            env[it].orEmpty().lowercase().split(':')
        }
    return names.any { it.trim() in tilingDesktops }
}
