# NRFW Countdown Widget · 恶意不息倒计时小组件

An Android home-screen countdown widget & companion workshop app themed after *No Rest for the Wicked* (恶意不息), pairing authentic dark-fantasy artwork and forged gold typography with Material 3 ergonomics.

一款以《恶意不息》（*No Rest for the Wicked*）为主题的 Android 桌面倒计时小组件及工坊应用，融合游戏暗黑奇幻视觉资产、锻金文字质感与 Material 3 交互体验。

---

## Features · 主要特性

- **4 Home Screen Widget Sizes · 四种桌面尺寸**
  - `4×1` Slim Strip · 纤细铭条
  - `4×2` Dual Altar · 黄金双联
  - `4×3` Relic Poster · 祭坛长画
  - `2×2` Emblem Tile · 圣徽方砖（supports optional minimal headerless mode）
- **4 Art Directions & 6 Relics · 四套艺术构图与六枚核心圣徽**
  - **Sculpted (千手浮雕)** / **Crimson (油画长卷)** / **Cathedral (无框悬浮)** / **Manuscript (古卷圣谕)**
  - Selectable game emblems (*Many Hands*, *Rose Eye*, *Cerim Whispers*, *Path of Torment*, *Hardcore*, *Hourglass*) and adaptive forged EN/CN wordmarks.
- **Instant Bilingual Switch (EN / 中文) · 无闪屏模糊溶变双语切换**
  - Live in-place `RenderEffect` blur-dissolve transition between English (`EN`) and Simplified Chinese (`中文`) without recreating the Activity, updating both the app UI and home-screen widgets simultaneously.
- **Android Adaptive Icon & Material You Monochrome · 自适应与主题图标**
  - Full `mipmap-anydpi-v26` Adaptive Icon with crimson-ember etched background, safe-zoned *Many Hands* foreground, and Android 13+ monochrome themed icon layer.
- **Low-Power Precision Updates · 省电按分钟精准刷新**
  - Minute-aligned `AlarmManager` ticks paired with a 15-minute `WorkManager` safety fallback and boot/time-change receivers.
- **GitHub Default Schedule Auto-Sync · 云端默认规则自动同步**
  - When custom dates or titles are not overridden, the app checks [`schedule.json`](schedule.json) every 6 hours (plus on launch, throttled, with GitHub Raw + jsDelivr mirror fallback) and exposes a one-tap **Reset / 恢复默认** action.
  - **2-Phase Open Beta Countdown / 公测两阶段自动衔接**：Once Open Beta opens (`2026-12-17 17:00 UTC`), the countdown automatically transitions to Open Beta Close (`2027-01-04 00:00 UTC` tentative, synced in real time via `schedule.json`).
- **In-App Update Detection & Signed Upgrade · 应用自动检查更新与内建升级**
  - Automatically checks GitHub Releases every 12 hours (plus manual **Check Update / 检查应用更新**), surfaces an in-app banner & release notes dialog, and supports SHA-256 verified in-place APK upgrades via `FileProvider`.

---

## Default Schedule & Auto-Sync · 默认时间节点与规则同步

Built-in default milestones (also published in [`schedule.json`](schedule.json)):
- **Open Beta / 公测更新**: `2026-12-17 17:00 UTC` → automatically transitions after launch to **Beta Ends / 公测结束** *(tentative / 暂定)*: `2027-01-04 00:00 UTC`
- **Version 1.0 / 正式版 1.0** *(tentative / 暂定)*: `2027-03-11 00:00 UTC`

Once any date or text field is manually edited, auto-sync preserves your custom values for that item until you tap **Reset / 恢复默认**.

---

## Download & Install · 下载与安装

1. Open [**GitHub Releases**](https://github.com/Venompool888/nrfw-countdown-widget/releases) and download the latest signed `.apk` (and optionally verify its checksum against `SHA256SUMS.txt`).
2. Install the APK on your Android device (Android 8.0+ / API 26+).
   > **Note / 注意**：If you previously installed a local `debug` build, uninstall it first before installing an officially signed Release APK (Android rejects cross-signature updates).
3. Open the app, customize your style and target timestamps, and tap **Pin** / **钉选桌面** (or add the widget from your launcher's widget picker).

---

## Building from Source · 从源码构建

### Prerequisites
- JDK 17+
- Android SDK (`compileSdk = 36`, `minSdk = 26`, `targetSdk = 35`)

### Debug Build
```bash
./gradlew assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`.

*(Optimized fonts and art assets are already committed under `app/src/main/assets/`; `prepare_android_assets.py` is only an optional local extraction helper and is not needed to build the project.)*

### Signed Release Build
Provide signing credentials via environment variables:
```bash
export NRFW_KEYSTORE_PATH=/path/to/release.keystore
export NRFW_KEYSTORE_PASSWORD=your_store_password
export NRFW_KEY_ALIAS=your_key_alias
export NRFW_KEY_PASSWORD=your_key_password

./gradlew assembleRelease
```
Output: `app/build/outputs/apk/release/app-release.apk`.

### GitHub Actions Release Signing Secrets
When pushing a `v*` tag to GitHub, `.github/workflows/build-apk.yml` automatically signs, verifies (`apksigner` / `aapt2`), hashes (`SHA256SUMS.txt`), and publishes a GitHub Release when these repository secrets are configured (falling back to a Debug build on PRs/forks without secrets):

| Secret | Description |
| --- | --- |
| `NRFW_KEYSTORE_BASE64` | Base64-encoded JKS / PKCS12 release keystore |
| `NRFW_KEYSTORE_PASSWORD` | Keystore password |
| `NRFW_KEY_ALIAS` | Signing key alias |
| `NRFW_KEY_PASSWORD` | Signing key password |

---

## Disclaimer · 免责声明

This is an unofficial, non-commercial fan project created for personal desktop customization. *No Rest for the Wicked* and all game artwork, logos, icons, and typography assets are the property of Moon Studios and their respective rights holders. Source code is licensed under the [MIT License](LICENSE); third-party game assets are excluded from the MIT grant.
