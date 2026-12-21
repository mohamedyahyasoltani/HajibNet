# HajibNet

A simple Android firewall that blocks internet access for the apps you choose. No root needed.

*Hajib* (حاجب) is Arabic for something that screens or blocks.

## Features

- Block internet access per app, on Wi-Fi and mobile data
- Search apps by name or package
- App icons for easy identification
- Light and dark themes

## How it works

HajibNet uses Android’s `VpnService` to create a local VPN. Only the apps you tick are routed into it, and nothing is forwarded, so they can’t reach the internet. There is no remote server, and HajibNet collects no data.

## Install

1. Download the APK from the **Releases** page.
2. Open it and allow installation from unknown sources if asked.
3. Turn the firewall on, accept the VPN request and tick the apps to block.

Requires Android 7.0 or later.

## Build from source

Open the project in Android Studio, let Gradle sync, then press **Run**.

## Limitations

- Can’t run alongside another VPN
- Doesn’t restart automatically after a reboot
- No speed limiting, traffic logs or separate Wi-Fi and mobile rules
