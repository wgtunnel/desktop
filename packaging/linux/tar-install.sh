#!/bin/bash
# Installs this extracted tarball to /opt/__APP_FSNAME__, adds an app menu entry and sets up the
# wgtunnel-daemon systemd service.
set -euo pipefail

if [ "$(id -u)" -ne 0 ]; then
  echo "Run this with sudo." >&2
  exit 1
fi

APP_FSNAME="__APP_FSNAME__"
APP_ROOT="/opt/$APP_FSNAME"
UNIT_NAME="$APP_FSNAME-daemon.service"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

if [ "$SCRIPT_DIR" != "$APP_ROOT" ]; then
  echo "Copying to $APP_ROOT..."
  systemctl stop "$UNIT_NAME" >/dev/null 2>&1 || true
  mkdir -p "$APP_ROOT"
  cp -a "$SCRIPT_DIR"/. "$APP_ROOT"/
fi

ln -sf "$APP_ROOT/$APP_FSNAME" "/usr/local/bin/$APP_FSNAME"

ICON_SRC="$APP_ROOT/icon.png"
[ -f "$ICON_SRC" ] || ICON_SRC="$APP_ROOT/lib/icon.png"
if [ -f "$ICON_SRC" ]; then
  install -Dm644 "$ICON_SRC" "/usr/local/share/icons/hicolor/512x512/apps/$APP_FSNAME.png"
fi
install -d /usr/local/share/applications
cat >"/usr/local/share/applications/$APP_FSNAME.desktop" <<EOF
[Desktop Entry]
Name=__APP_DISPLAY__
Exec=$APP_ROOT/$APP_FSNAME %U
Terminal=false
Type=Application
Icon=$APP_FSNAME
StartupWMClass=com-zaneschepke-wireguardautotunnel-desktop-MainKt
Categories=Network;
Comment=An advanced, open-source VPN client for your WireGuard & AmneziaWG servers.
EOF
command -v update-desktop-database >/dev/null 2>&1 && update-desktop-database -q /usr/local/share/applications || true
command -v gtk-update-icon-cache >/dev/null 2>&1 && gtk-update-icon-cache -qtf /usr/local/share/icons/hicolor || true

UNIT_SRC="$APP_ROOT/$UNIT_NAME"
[ -f "$UNIT_SRC" ] || UNIT_SRC="$APP_ROOT/lib/$UNIT_NAME"
UNIT_DST="/etc/systemd/system/$UNIT_NAME"
install -Dm644 "$UNIT_SRC" "$UNIT_DST"
sed -i "s|^ExecStart=.*|ExecStart=$APP_ROOT/bin/wgtunnel-daemon|" "$UNIT_DST"
sed -i "s|^WorkingDirectory=.*|WorkingDirectory=$APP_ROOT|" "$UNIT_DST"

EARLY_UNIT_SRC="$APP_ROOT/wgtunnel-early-boot.service"
[ -f "$EARLY_UNIT_SRC" ] || EARLY_UNIT_SRC="$APP_ROOT/lib/wgtunnel-early-boot.service"
EARLY_UNIT_DST="/etc/systemd/system/$APP_FSNAME-early-boot.service"
if [ -f "$EARLY_UNIT_SRC" ]; then
  install -Dm644 "$EARLY_UNIT_SRC" "$EARLY_UNIT_DST"
  sed -i "s|^ExecStart=.*|ExecStart=$APP_ROOT/bin/wgtunnel-daemon --early-boot-firewall|" "$EARLY_UNIT_DST"
fi

if [ -d /run/systemd/system ] && command -v systemctl >/dev/null 2>&1; then
  systemctl daemon-reload
  systemctl enable --now "$UNIT_NAME"

  cat <<EOF

Installed to $APP_ROOT.
Launch the app with '$APP_FSNAME', or find __APP_DISPLAY__ in your app menu.
Uninstall any time with: sudo $APP_ROOT/uninstall.sh
EOF
else
  cat <<EOF

Installed to $APP_ROOT.
Launch the app with '$APP_FSNAME', or find __APP_DISPLAY__ in your app menu.
Uninstall any time with: sudo $APP_ROOT/uninstall.sh

systemd was not detected, so the daemon's service unit was installed but not enabled.
To test immediately in the foreground:
    sudo $APP_ROOT/bin/wgtunnel-daemon

For a persistent setup, configure your init system to run it at boot. The installed
systemd unit ($UNIT_DST) can be used as a reference for what it needs.
EOF
fi
