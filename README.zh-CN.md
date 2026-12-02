# FuoEvolve（Android 改造版）

[![Android Build](https://github.com/xfy25/fuo_evolve_remake/actions/workflows/android-build.yml/badge.svg)](https://github.com/xfy25/fuo_evolve_remake/actions/workflows/android-build.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Compose Multiplatform](https://img.shields.io/badge/Compose-Multiplatform-4285F4?logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)

中文 | [English](README.md)

FuoEvolve 是一个围绕 [FeelUOwn](https://github.com/feeluown/FeelUOwn) 生态构建的开源跨平台音乐播放器。本仓库是面向 Android 的改造分支，基于 [feeluown/FuoEvolve](https://github.com/feeluown/FuoEvolve)；桌面端和 iOS 源码保留作参考，但本分支不维护。

> ⭐ 如果这个项目对你有用，欢迎点个 Star 支持一下。

## 下载

APK 由 [Android Build](https://github.com/xfy25/fuo_evolve_remake/actions/workflows/android-build.yml) 工作流构建。打开最近一次成功的 run，下载 `androidApp-debug.apk` 产物。

- 目标架构：Android arm64-v8a
- 签名：固定使用仓库内提交的 `androidApp/fuo-debug.keystore`（SHA-256 `6B:65:49:BD:61:DC:E8:F3:E6:E2:1E:70:2C:67:35:0C:FE:3D:71:6A:A9:98:2D:B7:E9:7F:44:9E:BD:46:82:95`），后续构建可直接覆盖升级
- 用旧 CI 随机 key 签名的版本需要先卸载一次；卸载会同时删除 Android Keystore 中加密登录凭证的密钥，需要重新登录

## 功能

- 🎵 **多音乐源**：在一个应用中使用网易云音乐、QQ 音乐、哔哩哔哩和 YouTube Music。
- 🎚️ **四档音质**：standard / exhigh / lossless / Hi-Res（取自 MeloX）。播放页显示实际播放的档位并可原地切换，不可用档位置灰。
- ↔️ **歌单自定义排序**：点「排序」进入编辑，拖动调整，点「完成」保存；「取消」或返回则还原。支持自己创建的网易云歌单和本地 `.fuo` 歌单。
- 🧭 **发现与搜索**：浏览推荐、排行榜、歌单、歌手、专辑和视频，并统一搜索已启用的音乐源。
- ▶️ **音乐和视频播放**：支持播放队列、随机/循环、进度跳转、睡眠定时、MV / 视频和哔哩哔哩多分 P。
- 🎤 **丰富歌词**：支持同步歌词、翻译、罗马音、可用时的逐字歌词，以及手动匹配其他歌曲歌词。
- 🔁 **智能换源**：当前歌曲无法播放时，自动从其他已启用来源寻找合适的替代资源。
- 💽 **本地与离线音乐**：扫描本地音乐、编辑信息、创建本地歌单、下载在线歌曲并支持断点续传。
- ❤️ **音乐库管理**：在音乐源支持时管理收藏、歌单、专辑和歌手。
- 🎙️ **听歌识曲**：识别周围正在播放的音乐，并快速进入搜索或歌曲详情。
- 🔐 **可迁移登录凭证**：安全保存音乐源登录信息，并在需要时迁移受支持的登录凭证。
- 🎨 **Material 3 Expressive 界面**：自适应布局、亮色 / 暗色、动态颜色和封面跟随配色。

## 桌面端与 iOS

桌面端和 iOS 源码继承自上游 FuoEvolve，本分支不构建、不测试。

## 音乐源

| 音乐源 | 主要内容 |
| --- | --- |
| **网易云音乐** | 推荐、私人 FM、排行榜、歌单、歌手、专辑、MV、收藏和云盘音乐 |
| **QQ 音乐** | 推荐、私人 FM、排行榜、歌单、歌手、专辑、MV、收藏和个人音乐库 |
| **哔哩哔哩** | 音乐 / 视频搜索、推荐、关注 UP 主、收藏、历史、稍后再看和多分 P 视频 |
| **YouTube Music** | 搜索、推荐、音乐库、歌单、歌手、专辑、电台、歌词和视频 |

具体可用内容会受到音乐源能力、地区、登录状态和上游服务变化影响。所有音乐源都可以在设置中启用、关闭、排序和管理登录。

## 平台状态

| 平台 | 状态 | 说明 |
| --- | --- | --- |
| Android | **维护中** | 通过 GitHub Actions 产出 arm64-v8a debug APK |
| Windows / macOS / Linux | 不维护 | 继承自上游 |
| iOS | 不维护 | 继承自上游 |

## 开发

FuoEvolve 使用 [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/)。本分支只维护 Android。

```bash
# arm64-v8a Debug 包（与 CI 相同）
./gradlew :androidApp:assembleDebug -Pfuoevolve.abis=arm64-v8a
```

推送到 `feat/melox-quality-tiers` 会触发 Android Build。Debug 签名固定使用仓库内的 keystore；keystore 或产物 APK 的 SHA-256 不一致时 CI 直接失败。

## 参与贡献

这是个人 Android 改造分支，问题和功能建议请提到本仓库的 [Issues](https://github.com/xfy25/fuo_evolve_remake/issues)。

## 许可证

FuoEvolve 使用 [GNU General Public License v3.0](LICENSE)。