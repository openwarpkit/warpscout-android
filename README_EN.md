<p align="center">
  <img src="android/app/src/main/res/drawable-nodpi/warpscout_cloud.png" width="200" alt="WarpScout cloud">
</p>

<h1 align="center">WarpScout for Android</h1>

<p align="center">Local WARP endpoint scanning and configuration tools for Android.</p>

<p align="center">
  <a href="https://github.com/openwarpkit/warpscout-android/actions/workflows/android-ci.yaml"><img src="https://img.shields.io/github/actions/workflow/status/openwarpkit/warpscout-android/android-ci.yaml?branch=android&amp;label=CI" alt="CI"></a>
  <a href="https://github.com/openwarpkit/warpscout-android/releases/latest"><img src="https://img.shields.io/github/v/release/openwarpkit/warpscout-android?filter=android-v*&amp;label=Release" alt="Release"></a>
  <a href="https://github.com/openwarpkit/warpscout-android/releases"><img src="https://img.shields.io/github/downloads/openwarpkit/warpscout-android/total" alt="Downloads"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue" alt="License"></a>
</p>

<p align="center"><strong><a href="README.md">Русская версия</a></strong></p>

## About

WarpScout for Android registers and imports WARP profiles, checks endpoints, and exports configurations.

Scanning runs on the Android device. Accounts and scan results are not stored on an OpenWarpKit server.

## Features

- Standard, Durable, and Full scan presets
- WireGuard, AmneziaWG, AmneziaWG 3.1, MASQUE H3, and MASQUE H2
- IPv4, IPv6, node filters, country filters, custom targets, MTU, DNS, and speed tests
- Telegram connectivity checks
- Best endpoint selection by ping or speed, open/all port sweeping, and a custom in-tunnel ping target
- AWG junk and I1 discovery
- MASQUE SNI discovery
- WARP-in-WARP scans
- Scan history keeps the endpoints already checked when you stop a scan.
- Display, copy, and one-tap reuse for all completed scan settings
- Export WireGuard, AmneziaWG, usque, and Mihomo configurations. For compatible profiles, copy an AmneziaVPN key, save a `.vpn` file, or open it in AmneziaVPN for import.
- Export reports as TXT, JSON, or PNG
- Loopback-only SOCKS server
- English and Russian interface
- Foreground operation service with progress and stop action

## Screenshots

| Scan | Best endpoint |
| --- | --- |
| <a href="docs/screenshots/dark/scan.png"><img src="docs/screenshots/dark/scan.png" width="144" alt="Standard scan screen"></a> | <a href="docs/screenshots/dark/best-endpoint.png"><img src="docs/screenshots/dark/best-endpoint.png" width="144" alt="Best endpoint details"></a> |

<details>
<summary>More screenshots</summary>

| Onboarding | Scan in progress |
| --- | --- |
| <a href="docs/screenshots/dark/onboarding.png"><img src="docs/screenshots/dark/onboarding.png" width="144" alt="Account registration screen"></a> | <a href="docs/screenshots/dark/progress.png"><img src="docs/screenshots/dark/progress.png" width="144" alt="Active endpoint scan progress"></a> |
| History | Tools |
| <a href="docs/screenshots/dark/history.png"><img src="docs/screenshots/dark/history.png" width="144" alt="Scan history"></a> | <a href="docs/screenshots/dark/tools.png"><img src="docs/screenshots/dark/tools.png" width="144" alt="Discovery and SOCKS tools"></a> |
| Settings | Advanced mode |
| <a href="docs/screenshots/dark/settings.png"><img src="docs/screenshots/dark/settings.png" width="144" alt="Application settings"></a> | <a href="docs/screenshots/dark/expert.png"><img src="docs/screenshots/dark/expert.png" width="144" alt="Advanced mode"></a> |
| Report table: endpoints and ping | Report table: regions and nodes |
| <a href="docs/screenshots/dark/results.png"><img src="docs/screenshots/dark/results.png" width="144" alt="AWG report endpoints and ping"></a> | <a href="docs/screenshots/dark/results-nodes.png"><img src="docs/screenshots/dark/results-nodes.png" width="144" alt="AWG report regions, nodes, and locations"></a> |

</details>

## Installation

Download an APK from [Android releases](https://github.com/openwarpkit/warpscout-android/releases). Choose the file for the device ABI or use the universal APK.

Android releases use tags in the form `android-vMAJOR.MINOR.PATCH`. CLI tags use the upstream `vMAJOR.MINOR.PATCH` format.

## Supported Android versions

| Item | Support |
| --- | --- |
| Minimum Android version | Android 8.0, API 26 |
| Target Android version | Android 17, API 37 |
| arm64-v8a | Supported |
| armeabi-v7a | Supported |
| x86_64 | Supported |

## Permissions and privacy

The application uses network access for registration, scanning, update checks, and SOCKS traffic. A foreground service keeps an active operation running when the interface is not visible. Android 13 and later may request notification permission for foreground progress.

Account JSON is encrypted with AES-GCM using a key held by Android Keystore. You choose where to save or send a configuration. Secrets are not written to Room, DataStore, application logs, or error reports. Scan history contains operation parameters and results without account credentials.

The update checker reads only releases from `openwarpkit/warpscout-android` whose tags start with `android-v`.

## Build from source

Required tools:

| Tool | Version |
| --- | --- |
| Go | Version from `go.mod` |
| JDK | 17 |
| Gradle | 9.5.0 |
| Android Gradle Plugin | 9.3.0 |
| Android SDK | API 37 |
| Android NDK | 28.2.13676358 |

Build and test the Go code:

```sh
go test ./...
```

Build the Go Mobile AAR on Linux or macOS:

```sh
./scripts/build-mobile.sh
```

Build the Go Mobile AAR on Windows:

```powershell
./scripts/build-mobile.ps1
```

Build the debug APK:

```sh
./android/gradlew -p android :app:assembleDebug
```

The AAR build targets `android/arm64`, `android/arm`, and `android/amd64`. The Android project packages them as `arm64-v8a`, `armeabi-v7a`, and `x86_64`.

## Release process

Push a tag such as `android-v1.0.0`. The Android release workflow derives `versionName` and `versionCode`, builds the AAR and four APK variants, signs the APKs, verifies signatures and native libraries, runs an x86_64 emulator smoke test, generates checksums and provenance, and publishes the GitHub Release.

The release signing key is supplied through GitHub Secrets. A manual workflow run builds an unsigned universal APK and does not create a release.

## Upstream and attribution

WARPSCOUT for Android is an independent OpenWarpKit project based on the WARPSCOUT CLI.

Original project: https://github.com/vernette/warpscout

Original author: Nikita S. (@vernette)

This repository is not an official Android release maintained by the upstream author.

The repository preserves the original Git history and license. Upstream synchronization rules and the current base revision are recorded in [UPSTREAM.md](docs/development/UPSTREAM.md).

- [Getting past blocking](docs/en/blocking.md) - AmneziaWG obfuscation, `-gen-i1`, junk packets, `find-junk`, [AmneziaWG 3.1 parameters (`-p awg31`)](docs/en/blocking.md#amneziawg-31--p-awg31)

## Credits

OpenWarpKit maintains the Android application and Android-specific changes. [Nikita S. (@vernette)](https://github.com/vernette) is the author of the original WARPSCOUT CLI.

Original WARPSCOUT credits are preserved with direct links:

- [Cloudflare WARP](https://one.one.one.one/)
- [puzige/CloudflareWarpSpeedTest](https://github.com/puzige/CloudflareWarpSpeedTest)
- ampetelin/warp-endpoint-checker (original repository unavailable)
- [TheyCallMeSecond/WARP-Endpoint-IP](https://github.com/TheyCallMeSecond/WARP-Endpoint-IP)
- [SagePtr/mini_quic_generator](https://github.com/SagePtr/mini_quic_generator)
- [Diniboy1123/usque](https://github.com/Diniboy1123/usque)
- [nellimonix/base-relay](https://github.com/nellimonix/base-relay)
- [amnezia-vpn/amneziawg-go](https://github.com/amnezia-vpn/amneziawg-go)
- [charmbracelet/bubbletea](https://github.com/charmbracelet/bubbletea)

Android integration uses [Go Mobile](https://pkg.go.dev/golang.org/x/mobile/cmd/gomobile), [Jetpack Compose](https://developer.android.com/compose), [Hilt](https://developer.android.com/training/dependency-injection/hilt-android), [Room](https://developer.android.com/training/data-storage/room), and [DataStore](https://developer.android.com/topic/libraries/architecture/datastore).

See [THIRD_PARTY_NOTICES.md](docs/legal/THIRD_PARTY_NOTICES.md) for distributed dependency notices.

## License

The project is distributed under the MIT License. The original copyright notice for Nikita S. is preserved in [LICENSE](LICENSE). OpenWarpKit authors the Android application and changes, not the original CLI.
