# FuoEvolve (Android Remake)

[![Android Build](https://github.com/xfy25/fuo_evolve_remake/actions/workflows/android-build.yml/badge.svg)](https://github.com/xfy25/fuo_evolve_remake/actions/workflows/android-build.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Compose Multiplatform](https://img.shields.io/badge/Compose-Multiplatform-4285F4?logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)

[中文](README.zh-CN.md) | English

FuoEvolve is an open-source, cross-platform music player built around the [FeelUOwn](https://github.com/feeluown/FeelUOwn) ecosystem. This repository is an Android-focused fork of [feeluown/FuoEvolve](https://github.com/feeluown/FuoEvolve); desktop and iOS sources are kept for reference but are not maintained here.

> ⭐ If this project is useful to you, please consider giving it a star — it helps a lot.

## Download

Debug APKs are produced by the [Android Build](https://github.com/xfy25/fuo_evolve_remake/actions/workflows/android-build.yml) workflow. Open the latest successful run and download the `androidApp-debug.apk` artifact.

- Target: Android arm64-v8a.
- Signing: fixed debug key committed at `androidApp/fuo-debug.keystore` (SHA-256 `6B:65:49:BD:61:DC:E8:F3:E6:E2:1E:70:2C:67:35:0C:FE:3D:71:6A:A9:98:2D:B7:E9:7F:44:9E:BD:46:82:95`), so later builds upgrade in place.
- APKs signed with an older CI-generated key must be uninstalled once. That also removes the Android Keystore entry that encrypts provider logins, so sign-in is required again.

## Features

- 🎵 **Multiple music sources** — use NetEase Cloud Music, QQ Music, Bilibili, and YouTube Music in one app.
- 🎚️ **Four quality tiers** — standard / exhigh / lossless / Hi-Res, adopted from MeloX. The player shows the tier actually playing and lets you switch in place; unavailable tiers are greyed out.
- ↔️ **Manual playlist reordering** — tap 排序, drag tracks, then 完成 to save. 取消 or back restores the previous order. Owned NetEase playlists and local `.fuo` playlists are supported.
- 🧭 **Discover and search** — browse recommendations, charts, playlists, artists, albums, videos, and search across enabled sources.
- ▶️ **Music and video playback** — queue management, shuffle/repeat, seeking, sleep timer, MV/video playback, and multipart Bilibili content.
- 🎤 **Rich lyrics** — synchronized lyrics, translations, romanization, word-level timing where available, plus manual lyric matching.
- 🔁 **Smart source replacement** — automatically look for a suitable alternative when the current track cannot be played.
- 💽 **Local and offline music** — scan local files, edit metadata, create local playlists, download supported tracks, and resume interrupted downloads.
- ❤️ **Library management** — manage favorites, playlists, albums, and artists where the music service supports it.
- 🎙️ **Audio recognition** — identify nearby music and jump directly to search or song details.
- 🔐 **Portable account credentials** — securely store provider logins and move supported credentials between devices when needed.
- 🎨 **Material 3 Expressive UI** — adaptive layouts, light/dark themes, dynamic color, and cover-inspired player colors.

## Desktop and iOS

Desktop and iOS sources are inherited from upstream FuoEvolve. They are not built or tested by this fork.

## Music Sources

| Source | Main content |
| --- | --- |
| **NetEase Cloud Music** | Recommendations, private FM, charts, playlists, artists, albums, MV, favorites, and cloud music |
| **QQ Music** | Recommendations, private FM, charts, playlists, artists, albums, MV, favorites, and library content |
| **Bilibili** | Music/video search, recommendations, followed creators, favorites, history, watch later, and multipart video |
| **YouTube Music** | Search, recommendations, library, playlists, artists, albums, radio, lyrics, and video |

Available content depends on the source, region, login state, and upstream service behavior. Sources can be enabled, disabled, reordered, and signed in from Settings.

## Platform Status

| Platform | Status | Notes |
| --- | --- | --- |
| Android | **Maintained** | arm64-v8a debug APK from GitHub Actions |
| Windows / macOS / Linux | Not maintained | Inherited from upstream |
| iOS | Not maintained | Inherited from upstream |

## Development

FuoEvolve uses [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/). Android is the only maintained target.

```bash
# arm64-v8a debug APK (same command CI uses)
./gradlew :androidApp:assembleDebug -Pfuoevolve.abis=arm64-v8a
```

Pushing to `feat/melox-quality-tiers` runs the Android Build workflow. Debug signing is pinned to the committed keystore; CI fails if the keystore or the produced APK reports a different SHA-256.

## Contributing

This is a personal Android fork. Bug reports and feature work belong in this repository's [Issues](https://github.com/xfy25/fuo_evolve_remake/issues).

## License

FuoEvolve is licensed under the [GNU General Public License v3.0](LICENSE).