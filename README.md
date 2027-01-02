<div align="center">

<img src="assets/logo.svg" alt="WG Tunnel logo" width="96" height="96" />

# WG Tunnel Desktop

**An advanced, open-source client for [WireGuard](https://www.wireguard.com/) and [AmneziaWG](https://docs.amnezia.org/documentation/amnezia-wg/) on Windows, macOS and Linux.**

Auto-tunneling, per-app split tunneling, multihop, a tunnel-independent kill switch, encrypted and split DNS, local proxying, and AmneziaWG obfuscation.

[![Windows](https://img.shields.io/badge/Windows-555?style=for-the-badge&logo=data%3Aimage%2Fsvg%2Bxml%3Bbase64%2CPHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0iI2ZmZiI%2BPHBhdGggZD0iTTAgMGgxMS40djExLjRIMHpNMTIuNiAwSDI0djExLjRIMTIuNnpNMCAxMi42aDExLjRWMjRIMHpNMTIuNiAxMi42SDI0VjI0SDEyLjZ6Ii8%2BPC9zdmc%2B)](#windows)
[![macOS](https://img.shields.io/badge/macOS-555?style=for-the-badge&logo=apple&logoColor=white)](#macos)
[![Linux](https://img.shields.io/badge/Linux-555?style=for-the-badge&logo=linux&logoColor=white)](#linux)
[![GitHub](https://img.shields.io/badge/GitHub-555?style=for-the-badge&logo=github&logoColor=white)](https://github.com/wgtunnel/desktop/releases/latest)

[![Latest release](https://img.shields.io/github/v/release/wgtunnel/desktop?label=release&style=for-the-badge&labelColor=555&color=79C0FF)](https://github.com/wgtunnel/desktop/releases/latest)
[![License](https://img.shields.io/github/license/wgtunnel/desktop?style=for-the-badge&labelColor=555&color=F2C94C)](LICENSE)

[Website](https://wgtunnel.com) · [Docs](https://wgtunnel.com/docs/getting-started/) · [Telegram](https://t.me/wgtunnel) · [Matrix](https://matrix.to/#/#wg-tunnel-space:matrix.org) · [Sponsor](https://github.com/sponsors/zaneschepke)

<!-- TOP-SPONSORS-START -->
**Sponsored by**

<a href="https://getblancvpn.com"><img src="https://raw.githubusercontent.com/wgtunnel/sponsors/master/output/top/blancvpn.svg" alt="BlancVPN" height="64" /></a>
<!-- TOP-SPONSORS-END -->

</div>

## Screenshots

<p>
<img src="assets/screenshots/1_tunnels.png" width="800" alt="Tunnels">
</p>
<p>
<img src="assets/screenshots/3_live_tunnel.png" width="264" alt="Live tunnel">
<img src="assets/screenshots/4_auto_tunnel.png" width="264" alt="Auto-tunnel">
<img src="assets/screenshots/5_settings.png" width="264" alt="Settings">
</p>

## Supported Platforms

- Windows
- Linux
- macOS (Apple Silicon)

## Features

- **Auto-tunneling:** Turn tunnels on, off, or switch them based on network conditions, and fall back to another tunnel when a server is unreachable.
- **Split tunneling:** Choose which apps use the tunnel or bypass it, per tunnel or for all tunnels, and block apps from connecting at all while a tunnel is up.
- **Kill switch:** Block all traffic outside the tunnel, even when no tunnel is running.
- **AmneziaWG obfuscation:** Resist DPI-based blocking, with obfuscation that works on AmneziaWG and standard WireGuard servers.
- **Multihop:** Send a tunnel through another tunnel, on your device.
- **Encrypted and split DNS:** Use DoH or DoT for DNS and for looking up your server, split DNS by domain, and control stray DNS requests.
- **Reliable connections:** Traffic is protected from the moment a tunnel starts. Tunnels recover from network changes, server address changes, and IPv6 failures without dropping protection.
- **Local proxy:** Use a tunnel as a local SOCKS5 or HTTP proxy, so only the apps you choose use it.

Also includes a background service that keeps tunnels and the kill switch running when the app is closed, PreUp and PostDown scripts, encrypted config storage, encrypted backup and restore, a system tray icon, an in-app updater, and more.

**[See the full feature list on the website →](https://wgtunnel.com/docs/features)**

WG Tunnel doesn't include any VPN servers. You'll need a WireGuard or AmneziaWG config from your VPN provider or your own server. See [Getting Started](https://wgtunnel.com/docs/getting-started) to set up your first tunnel.

## Installation

### Windows

> [!WARNING]
> Before installing v2.x.x and greater on Windows, it is required to uninstall the v1.x.x if you have it installed. The architecture
> of the app has changed significantly in the latest version and requires the old version to be removed.

> [!NOTE]
> Requires Windows 10 version 1803 (build 17134) or later for UDS support. The installer checks this and will refuse
> to install on an older build.

<details open>
<summary><b>Package Manager</b></summary>
</br>

Via [Chocolatey](https://community.chocolatey.org/packages/wgtunnel):

```powershell
choco install wgtunnel
```

Via [WinGet](https://github.com/microsoft/winget-pkgs/tree/master/manifests/w/WGTunnel/WGTunnel):

```powershell
winget install -e --id WGTunnel.WGTunnel
```

</details>

<details open>
<summary><b>Direct</b></summary>
</br>

1. Download the Windows installer (`.exe`) from the latest release.
2. Run the installer. Accept the Admin rights prompt (UAC) so the daemon can be installed as a system service.
3. Launch the app.

</details>

### Linux

> [!NOTE]
> The firewall must use `nftables` or `iptables` with the nft backend (`iptables-nft`). On `systemd`-based
> distros the daemon starts automatically at boot. On other init systems, it installs but needs to be
> started manually or integrated with your init system (see the note printed after install).

> [!Note]
> Direct installations from GitHub releases for `.deb` and `.rpm` packages can use the in-app updater while `.pacman` and tarball direct installs
> will require manual updates.

> [!Note]
> Linux builds are available for x86_64 and ARM64. The package managers below pick the right one
> automatically. For direct downloads, pick the file for your architecture (`uname -m`):
> `amd64`/`x86_64`/`x64` for x86_64, `arm64`/`aarch64` for ARM64.

#### Debian / Ubuntu

<details open>
<summary><b>Package Manager</b></summary>
</br>

Via our [apt repository](https://apt.wgtunnel.com). Review the
script [here](https://raw.githubusercontent.com/wgtunnel/desktop/master/packaging/apt/install.sh) before running it:

```bash
wget -qO- https://apt.wgtunnel.com/install.sh | sh
```

</details>

<details open>
<summary><b>Direct</b></summary>
</br>

1. Download the `.deb` directly from the latest GitHub release.

```bash
sudo apt install ./wgtunnel*.deb
```

</details>

#### Fedora / RHEL

<details open>
<summary><b>Package Manager</b></summary>
</br>

Via [COPR](https://copr.fedorainfracloud.org/coprs/zaneschepke/wgtunnel/):

```bash
sudo dnf copr enable zaneschepke/wgtunnel
sudo dnf install wgtunnel
```

</details>

<details open>
<summary><b>Direct</b></summary>
</br>

1. Download the `.rpm` directly from the latest GitHub release.

```bash
sudo rpm -Uvh wgtunnel*.rpm
```

</details>

#### Arch Linux

> [!Note]
> Per Arch packaging guidelines, the installation does not enable or start the daemon for you. You will
> need to start the daemon yourself after install.

<details open>
<summary><b>Package Manager</b></summary>
</br>

Via the [AUR](https://aur.archlinux.org/packages/wgtunnel-bin):

```bash
yay -S wgtunnel-bin
```

</details>

<details open>
<summary><b>Direct</b></summary>
</br>

1. Download the `.pacman` directly from the latest GitHub release.

```bash
sudo pacman -U wgtunnel*.pacman
```

Then, enable and start the daemon:

```bash
sudo systemctl enable --now wgtunnel-daemon.service
```

</details>

#### Other distros (`.tar.gz`)

Use this only if none of the formats above fit your distro. The tarball bundles its own
`install.sh` / `uninstall.sh` (the same install location the `.deb`/`.rpm`/`.pacman` packages use
under the hood). On `systemd`-based systems it also enables and starts the daemon automatically.
On other init systems, the daemon is installed but needs to be started manually (the script prints
the exact command). See `packaging/linux/tar-install.sh` in the source repo if you want to see the
source script:

```bash
tar -xzf wgtunnel*-linux-*.tar.gz
cd wgtunnel*-linux-*/
sudo ./install.sh
```

To update, just run `sudo ./install.sh` again from a newer tarball. It copies over the
existing install and restarts the daemon. To remove it entirely: `sudo /opt/wgtunnel/uninstall.sh`.

#### Removing saved data

Uninstalling normally leaves your saved tunnels, settings, and logs in place, so a reinstall picks
up where you left off. To wipe everything:

- **Debian/Ubuntu**: `sudo apt purge wgtunnel`
- **Fedora/RHEL, Arch (GitHub release or AUR)**: there is no built-in purge so to remove after
  uninstalling:
  ```bash
  sudo rm -rf /var/lib/wgtunnel /etc/wgtunnel /var/log/wgtunnel
  rm -rf ~/.local/share/wgtunnel ~/.wgtunnel
  ```
- **Tarball**: `sudo /opt/wgtunnel/uninstall.sh --purge`

None of these clear the saved secret in your OS keyring (service `wg_tunnel`). You will need to
remove that yourself with your keyring manager.

> [!Note]
> Snap, Flatpak, and AppImages are not shipped and there is no plan currently to add them. They
> simply are not a good fit for the app due to their sandboxing limitations.

### macOS

> [!NOTE]
> Requires macOS 13 (Ventura) or later, on Apple Silicon. Intel Macs are not currently supported.

<details open>
<summary><b>Package Manager</b></summary>
</br>

Via our [Homebrew tap](https://github.com/wgtunnel/homebrew-wgtunnel):

```bash
brew tap wgtunnel/wgtunnel
brew trust wgtunnel/wgtunnel
brew install --cask wg-tunnel
```

</details>

<details open>
<summary><b>Direct</b></summary>
</br>

1. Download the `.dmg` directly from the latest release.
2. Open the `.dmg` and drag **WG Tunnel** into Applications.
3. Launch the app.
4. On first launch, macOS will ask you to approve the background service. The app prompts you
   with a button straight to **System Settings → General → Login Items & Extensions**.

</details>

To fully remove the background service before uninstalling, use **Settings → General → Remove
background service** in the app first. Apple doesn't provide the ability to automatically remove a daemon on app uninstall.

To wipe saved tunnels/settings/logs after uninstalling:

```bash
rm -rf ~/Library/Application\ Support/wgtunnel
sudo rm -rf "/Library/Application Support/wgtunnel"
```

This does not clear the saved secret in Keychain (service `wg_tunnel`). You will need to remove that 
yourself via Keychain Access if desired.

## Development

### Requirements

- Toolchains pinned in `.mise.toml` (JDK, Node, Go, .NET) - installed for you by `mise install` below.
- A C toolchain for the host platform, and `make`.

### Run locally

```bash
git clone --recurse-submodules https://github.com/wgtunnel/desktop
cd desktop

# once per machine
curl https://mise.run | sh
mise trust
mise install
```

Start the daemon - it needs elevated privileges to manage routes/firewall, so use the dev
script.

```bash
./scripts/dev-run-daemon-linux.sh
```

On macOS, use `./scripts/dev-run-daemon-macos.sh`. On Windows, run
`.\scripts\dev-run-daemon-windows.ps1` from PowerShell as Administrator.

Then, in another terminal, run the GUI:

```bash
./gradlew :composeApp:run
```

### Full build (app + core)

To build against a local core (backend and parser, including the native libraries), clone **core
next to this repo**:

```
parent/
  desktop/    # this repository
  core/       # https://github.com/wgtunnel/core
```

```bash
cd /path/to/parent
git clone --recurse-submodules https://github.com/wgtunnel/desktop
git clone --recurse-submodules https://github.com/wgtunnel/core
cd desktop
```

You also need the [core build requirements](https://github.com/wgtunnel/core#requirements). Core
downloads and patches its own Go toolchain on Linux and macOS.

Then switch Gradle from Maven Central to the composite build:

1. In `settings.gradle.kts`, uncomment the local-dev `includeBuild`:

```kotlin
// Local dev
includeBuild("../core") {
  dependencySubstitution {
    substitute(module("com.wgtunnel:backend")).using(project(":backend"))
    substitute(module("com.wgtunnel:parser")).using(project(":parser"))
  }
}
```

2. Run the daemon and GUI as above. Gradle builds core's native libraries first.

Please restore the commented `includeBuild` before opening a PR.

## Sponsors

WG Tunnel would not be possible without the sponsors that keep it going. Thank you so much to everyone below, and to everyone who supports the project privately. ❤️

If WG Tunnel is useful to you, please consider [sponsoring the project](https://github.com/sponsors/zaneschepke).

<!-- SPONSORS-START -->
<p align="center">
  <b>Top Sponsors</b>
  <br />
  <br />
  <a href="https://getblancvpn.com"><img src="https://raw.githubusercontent.com/wgtunnel/sponsors/master/output/top/blancvpn.svg" alt="BlancVPN" height="64" /></a>
</p>

<p align="center">
  <b>Backers</b>
  <br />
  <br />
  <a href="https://liberapay.com/~1937554"><img src="https://seccdn.libravatar.org/avatar/794c23cf2741c7fe1d952b1c8698f8d4?s=160&amp;d=404&amp;=1" alt="Liberapay patron" title="Liberapay patron" width="40" height="40" /></a>
</p>
<!-- SPONSORS-END -->

## Acknowledgements

Thank you to the following:

- All of the users that have helped contribute to the project with ideas, translations, feedback, bug reports, testing, and donations.
- [WireGuard](https://www.wireguard.com/) - Jason A. Donenfeld (https://git.zx2c4.com/wireguard-go)
- [AmneziaWG](https://docs.amnezia.org/documentation/amnezia-wg/) - Amnezia Team (https://github.com/amnezia-vpn/amneziawg-go)
- [Tailscale](https://tailscale.com) - Parts of the router and firewall code on Windows, macOS, and Linux are derived from Tailscale's, and the Windows firewall uses its [wf](https://github.com/tailscale/wf) library.
- [Mullvad](https://mullvad.net) - Their open-source work on the macOS firewall and routing, including [pfctl-rs](https://github.com/mullvad/pfctl-rs), informed WG Tunnel's macOS kill switch.
- [JetBrains](https://jetbrains.com) - For supporting open-source developers with free software licenses.

WG Tunnel is an independent project and isn't affiliated with WireGuard, Amnezia, or Tailscale. "WireGuard" is a registered trademark of Jason A. Donenfeld.

## Trademarks

"WG Tunnel" and the WG Tunnel logo are trademarks of Zane Schepke and aren't covered by
the MIT License. Forks must use their own name, icon and app id. See [TRADEMARKS.md](TRADEMARKS.md).

## Contributing

Any contributions in the form of feedback, issues, code, or translations are welcome and much
appreciated!

If your PR requires [core](https://github.com/wgtunnel/core) changes, please link the associated PR.

### Translators

<!-- CROWDIN-CONTRIBUTORS-START -->
<table>
  <tbody>
    <tr>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/zaneschepke"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/16294570/medium/965e75d46c8e69124d9ad93b6648d70a.jpg" />
          <br />
          <sub><b>Zane Schepke</b></sub>
          <br />
          <sub><b>(zaneschepke)</b></sub></a>
        <br />
        <sub><b>249913 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/Pida88"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/17799913/medium/ac2cec66927300857724bef7bd432cd3.jpg" />
          <br />
          <sub><b>Pida</b></sub>
          <br />
          <sub><b>(Pida88)</b></sub></a>
        <br />
        <sub><b>6631 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/martinellimarco"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/17936585/medium/3e4a64d969fa19dca9cda5134eb75ace.png" />
          <br />
          <sub><b>Marco Martinelli</b></sub>
          <br />
          <sub><b>(martinellimarco)</b></sub></a>
        <br />
        <sub><b>5639 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/gustvroch"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/18012629/medium/3d1956df7495a5738f711d82b2e4f374.jpeg" />
          <br />
          <sub><b>Gustavo Rocha</b></sub>
          <br />
          <sub><b>(gustvroch)</b></sub></a>
        <br />
        <sub><b>5564 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/Matthaiks"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/13139078/medium/27126ff13e6785d239e4cf1d47016adc.png" />
          <br />
          <sub><b>Matthaiks</b></sub></a>
        <br />
        <sub><b>3021 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/sosboy-san"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/18007463/medium/097318a3b23c3de1eb32ef09893be3a5.png" />
          <br />
          <sub><b>HIDE</b></sub>
          <br />
          <sub><b>(sosboy-san)</b></sub></a>
        <br />
        <sub><b>2168 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/Surfoo"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/12385147/medium/2d69c468ab233ce1d371a4323309190e_default.png" />
          <br />
          <sub><b>Surfoo</b></sub></a>
        <br />
        <sub><b>1984 words</b></sub>
      </td>
    </tr>
    <tr>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/powerscre"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/17488210/medium/5a2cf9ea54846c897f7cd081d6406225_default.png" />
          <br />
          <sub><b>powerscre</b></sub></a>
        <br />
        <sub><b>1653 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/cyanwolfg"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/15465504/medium/c294e2b66970ece817e0639c12319b48.png" />
          <br />
          <sub><b>CyanWolf</b></sub>
          <br />
          <sub><b>(cyanwolfg)</b></sub></a>
        <br />
        <sub><b>1306 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/solokot"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/12939368/medium/23417b511371f5884018368baa1de8f3.jpg" />
          <br />
          <sub><b>solokot</b></sub></a>
        <br />
        <sub><b>1254 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/EvanTechDev"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/17786633/medium/75db2d8a253d39f149683c270378d8c0.jpeg" />
          <br />
          <sub><b>Evan Huang</b></sub>
          <br />
          <sub><b>(EvanTechDev)</b></sub></a>
        <br />
        <sub><b>1136 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/Kachelkaiser"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/14763406/medium/41a6a5b4c31c125385ed16dc64bcdc3e.jpg" />
          <br />
          <sub><b>Kachelkaiser</b></sub></a>
        <br />
        <sub><b>1058 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/alis36"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/17816977/medium/be84bd9763853d31c10c09f3708fb72b.jpeg" />
          <br />
          <sub><b>Ali Saeedi</b></sub>
          <br />
          <sub><b>(alis36)</b></sub></a>
        <br />
        <sub><b>1050 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/justcontributor"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/13442389/medium/a6e71d4e535abf3b6d5c954658a93c70.jpg" />
          <br />
          <sub><b>그냥기여자</b></sub>
          <br />
          <sub><b>(justcontributor)</b></sub></a>
        <br />
        <sub><b>965 words</b></sub>
      </td>
    </tr>
    <tr>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/LEDPixel"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/17784119/medium/fb3350aedffaf9c73b3f9de283b92b3e_default.png" />
          <br />
          <sub><b>LEDPixel</b></sub></a>
        <br />
        <sub><b>950 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/ppac"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/14481388/medium/a640e3856ebc6794ff424b663627bf6f.png" />
          <br />
          <sub><b>Philip</b></sub>
          <br />
          <sub><b>(ppac)</b></sub></a>
        <br />
        <sub><b>682 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/Vladimir15426"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/13545542/medium/93cab74a19ac4bb535527f31f2d1199b_default.png" />
          <br />
          <sub><b>Vladimir</b></sub>
          <br />
          <sub><b>(Vladimir15426)</b></sub></a>
        <br />
        <sub><b>537 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/tehb29"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/17950253/medium/73287160ada318e24dae684912e5f3d5.png" />
          <br />
          <sub><b>Den</b></sub>
          <br />
          <sub><b>(tehb29)</b></sub></a>
        <br />
        <sub><b>460 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/pixnet"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/17785035/medium/ba0625fb3822f186f2a2892f443d5af9_default.png" />
          <br />
          <sub><b>pixnet</b></sub></a>
        <br />
        <sub><b>378 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/zlronron159"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/13014680/medium/54f9e03c69b4f779ba7ef0f6e2ea70c7.jpg" />
          <br />
          <sub><b>ron</b></sub>
          <br />
          <sub><b>(zlronron159)</b></sub></a>
        <br />
        <sub><b>320 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/YuryKomar"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/17782179/medium/687a5b3ebd16654bef045ab89c24d237_default.png" />
          <br />
          <sub><b>YuryKomar</b></sub></a>
        <br />
        <sub><b>271 words</b></sub>
      </td>
    </tr>
    <tr>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/TrainsLater"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/17735369/medium/fb369833f9b67141e2823873bfbacde2_default.png" />
          <br />
          <sub><b>TrainsLater</b></sub></a>
        <br />
        <sub><b>265 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/georgybog"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/14779108/medium/da357a1603284460ec743f3c8cb51ba5.png" />
          <br />
          <sub><b>georgybog</b></sub></a>
        <br />
        <sub><b>257 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/ufukart"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/12724106/medium/158aab39c13c4ee751d500c8fdc7b751.png" />
          <br />
          <sub><b>Ufuk Baser</b></sub>
          <br />
          <sub><b>(ufukart)</b></sub></a>
        <br />
        <sub><b>187 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/noname000"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/18006399/medium/d6ef0eced0af368dcb3ce35e3a07b696_default.png" />
          <br />
          <sub><b>noname000</b></sub></a>
        <br />
        <sub><b>131 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/henrik.sozzi"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/15960015/medium/65ba1d3c4d09ecc21c35ab238cb21321.jpeg" />
          <br />
          <sub><b>Henrik Sozzi</b></sub>
          <br />
          <sub><b>(henrik.sozzi)</b></sub></a>
        <br />
        <sub><b>130 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/darbrzozo"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/17844297/medium/80791831ba4d2a563c6044832cd1a9e7.png" />
          <br />
          <sub><b>Dariusz</b></sub>
          <br />
          <sub><b>(darbrzozo)</b></sub></a>
        <br />
        <sub><b>125 words</b></sub>
      </td>
      <td align="center" valign="top">
        <a href="https://crowdin.com/profile/Dreamblaze"><img alt="logo" width="32" src="https://crowdin-static.cf-downloads.crowdin.com/avatar/17198590/medium/62c620a5b2c33ff8e261bfa583e43089_default.png" />
          <br />
          <sub><b>Dreamblaze</b></sub></a>
        <br />
        <sub><b>115 words</b></sub>
      </td>
    </tr>
  </tbody>
</table><a href="https://translate.wgtunnel.com/project/wgtunnel/invite?h=11b5b7bf2099293095775d4477320c772818907" target="_blank">Translate in Crowdin 🚀</a>
<!-- CROWDIN-CONTRIBUTORS-END -->
