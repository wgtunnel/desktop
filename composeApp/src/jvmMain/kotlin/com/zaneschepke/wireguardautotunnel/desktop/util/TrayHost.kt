package com.zaneschepke.wireguardautotunnel.desktop.util

// The Linux tray only speaks StatusNotifierItem. Desktops without a host for it (Trinity, GNOME
// without the AppIndicator extension) never show the icon, so a hidden window can't come back.
object TrayHost {

    private const val WATCHER = "org.kde.StatusNotifierWatcher"
    private const val PROPERTY = "IsStatusNotifierHostRegistered"

    private val isLinux = System.getProperty("os.name").orEmpty().lowercase().contains("linux")

    // Blocking, call off the UI thread. Assumes a tray when the session bus can't be queried.
    fun isAvailable(): Boolean {
        if (!isLinux) return true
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
        return true
    }
}
