<p align="center">
  <img src="docs/icon.svg" alt="ATEM Control Icon" width="96" height="96" />
</p>

<h1 align="center">ATEM Control for Android</h1>

<p align="center">
  A native Android (Kotlin + Jetpack Compose) broadcast control panel inspired by Blackmagic Design ATEM Software Control for Windows, macOS, and iPadOS.
</p>

<p align="center">
  <a href="https://github.com/Karthikcoolb/atem-control-android/releases/latest"><strong>Latest Release</strong></a> •
  <a href="https://github.com/Karthikcoolb/atem-control-android/releases/download/v1.1.0/ATEM-Control-v1.1.0.apk"><strong>Download APK (v1.1.0)</strong></a> •
  <a href="https://github.com/Karthikcoolb/atem-control-android/releases"><strong>All Releases</strong></a> •
  <a href="https://github.com/Karthikcoolb"><strong>Developer: Karthik</strong></a>
</p>

---

## Screenshots

| Switcher & Haptic T-Bar | Media Players & Pool | Output / Aux Routing | Customize Buttons |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/switcher.jpg" alt="Switcher Screen" width="210" /> | <img src="docs/screenshots/media-players.jpg" alt="Media Players Screen" width="210" /> | <img src="docs/screenshots/outputs.jpg" alt="Outputs Screen" width="210" /> | <img src="docs/screenshots/customize-buttons.jpg" alt="Customize Buttons Screen" width="210" /> |

## Features
- **Wi-Fi Auto-Discovery & Reliable UDP**: Discovers Blackmagic ATEM switchers on the same Wi-Fi/LAN via mDNS (`_blackmagic._tcp.`), binds UDP sockets directly to Wi-Fi (`TRANSPORT_WIFI`), supports manual IP entry (UDP port `9910`), and includes built-in ATEM simulators.
- **Switcher Control**: Program & Preview buses (`1`, `2`, `3`, `4`...), `CUT`, `AUTO`, `FTB`, Transition Style (`MIX`, `DIP`, `WIPE`, `STING`, `DVE`), Next Transition (`BKGD`, `KEY 1`, `KEY AIR`), Downstream Keyers (`DSK 1/2`), and multi-M/E switching.
- **Real Haptic T-Bar Fader**: Custom 3D metallic T-Bar with calibrated tick marks, LED progress rail, and tactile haptic detents.
- **Media Players & Pool**: View Media Players (`MP1`/`MP2`), browse Stills & Clips, load media slots, and send directly to Program or Preview.
- **Output / Aux Routing**: Route any ATEM source to Aux/Output buses, customize output names, and pin favorite outputs to the Switcher quick bar.
- **Button Customization**: Reorder buttons, hide/show inputs, customize button numbers, short/long labels, and accent colors, with optional sync to ATEM hardware (`CInL`).
- **Settings & About**: Toggle haptics, Keep Screen Awake, and Compact vs Grid bus layout, plus live ATEM diagnostics.

## Download & Install
1. Download **[ATEM-Control-v1.1.0.apk](https://github.com/Karthikcoolb/atem-control-android/releases/download/v1.1.0/ATEM-Control-v1.1.0.apk)** from the **[Releases](https://github.com/Karthikcoolb/atem-control-android/releases)** page.
2. Open the APK on your Android device (Android 8.0+) and allow installation from your browser/file manager.

---

Developed by **Karthik** ([`@Karthikcoolb`](https://github.com/Karthikcoolb))
