package com.zaneschepke.wireguardautotunnel.desktop.util

// The Linux tray registers a StatusNotifierItem and, on X11, falls back to an XEmbed icon when no
// host is registered for the tray. Wayland without a host, and GNOME without
// the AppIndicator extension, have neither, so a hidden window can't come back.
object TrayHost {

    private const val WATCHER = "org.kde.StatusNotifierWatcher"
    private const val PROPERTY = "IsStatusNotifierHostRegistered"

    private val isLinux = System.getProperty("os.name").orEmpty().lowercase().contains("linux")

    // Blocking, call off the UI thread. Assumes a tray when the session bus can't be queried.
    fun isAvailable(): Boolean {
        if (!isLinux) return true
        val sniHost = statusNotifierHostRegistered() ?: return true
        return sniHost || hasXEmbedTray()
    }

    private fun hasXEmbedTray(): Boolean {
        val env = System.getenv()
        val sessionType = env["XDG_SESSION_TYPE"].orEmpty().lowercase()
        val isX11 =
            sessionType == "x11" ||
                (sessionType.isEmpty() &&
                    env["WAYLAND_DISPLAY"].isNullOrBlank() &&
                    !env["DISPLAY"].isNullOrBlank())
        // GNOME dropped its XEmbed tray in 3.26
        val isGnome = env["XDG_CURRENT_DESKTOP"].orEmpty().contains("GNOME", ignoreCase = true)
        return isX11 && !isGnome
    }

    // Null when neither dbus-send nor busctl is installed
    private fun statusNotifierHostRegistered(): Boolean? {
        if (commandExists("dbus-send")) {
            val out =
                runCommand(
                    "dbus-send",
                    "--session",
                    "--print-reply",
                    "--dest=$WATCHER",
                    "/StatusNotifierWatcher",
                    "org.freedesktop.DBus.Properties.Get",
                    "string:$WATCHER",
                    "string:$PROPERTY",
                ) ?: return false
            return out.contains("boolean true")
        }
        if (commandExists("busctl")) {
            val out =
                runCommand(
                    "busctl",
                    "--user",
                    "get-property",
                    WATCHER,
                    "/StatusNotifierWatcher",
                    WATCHER,
                    PROPERTY,
                ) ?: return false
            return out.trim() == "b true"
        }
        return null
    }
}
