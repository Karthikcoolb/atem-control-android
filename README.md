# ATEM Control for Android

An Android (Kotlin + Jetpack Compose) control panel inspired by Blackmagic Design ATEM Software Control for Windows, macOS, and iPadOS.

## Features
- **Wi-Fi Auto-Discovery**: Discovers Blackmagic ATEM switchers on the same Wi-Fi/LAN via mDNS (`_blackmagic._tcp.`), plus manual IP connection (UDP port `9910`) and built-in ATEM simulators.
- **Switcher Control**: Program & Preview buses (`1`, `2`, `3`, `4`...), `CUT`, `AUTO`, `FTB`, interactive T-Bar, Transition Style (`MIX`, `DIP`, `WIPE`, `STING`, `DVE`), Next Transition (`BKGD`, `KEY 1`), Upstream/Downstream Keyers (`DSK 1/2`), and multi-M/E switching.
- **Output / Aux Routing**: Route any ATEM source to Aux/Output buses, customize output names, and pin outputs to the quick bar.
- **Button Customization**: Reorder buttons, hide/show inputs, customize button numbers, short/long labels, and accent colors, with optional sync to ATEM hardware (`CInL`).

## Download APK
Download the latest APK from the **[Releases](../../releases)** page.
