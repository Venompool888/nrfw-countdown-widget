<p align="center">
  <a href="https://github.com/Venompool888/nrfw-countdown-widget/releases/latest">
    <img src="docs/images/hero-banner.png" alt="NRFW Countdown Widget — 恶意不息倒计时工坊" width="100%" />
  </a>
</p>

<p align="center">
  <a href="https://github.com/Venompool888/nrfw-countdown-widget/releases/latest">
    <img src="https://img.shields.io/github/v/release/Venompool888/nrfw-countdown-widget?style=for-the-badge&label=RELEASE&labelColor=141216&color=C99E4E" alt="Latest Release" />
  </a>
  <a href="https://github.com/Venompool888/nrfw-countdown-widget/releases">
    <img src="https://img.shields.io/github/downloads/Venompool888/nrfw-countdown-widget/total?style=for-the-badge&label=DOWNLOADS&labelColor=141216&color=8C5E2A" alt="Total Downloads" />
  </a>
  <img src="https://img.shields.io/badge/ANDROID-8.0%2B%20(API%2026%2B)-3A6B35?style=for-the-badge&labelColor=141216&logo=android&logoColor=E5C075" alt="Android 8.0+" />
  <a href="https://github.com/Venompool888/nrfw-countdown-widget/actions/workflows/build-apk.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/Venompool888/nrfw-countdown-widget/build-apk.yml?branch=main&style=for-the-badge&label=BUILD&labelColor=141216" alt="Build Status" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/github/license/Venompool888/nrfw-countdown-widget?style=for-the-badge&label=LICENSE&labelColor=141216&color=524433" alt="MIT License" />
  </a>
</p>

<p align="center">
  <strong>An unofficial Android home-screen countdown widget &amp; companion workshop for <em>No Rest for the Wicked</em>, fusing authentic forged-gold game artwork with Material 3 craft.</strong><br/>
  <sub>一款为《恶意不息》打造的 Android 桌面倒计时小组件与工坊应用，融合游戏原版锻金美术与 Material 3 交互体验。</sub>
</p>

<p align="center">
  <a href="https://github.com/Venompool888/nrfw-countdown-widget/releases/download/v1.2.0/NRFW-Countdown-Widget-v1.2.0.apk">
    <img src="docs/images/btn-download-apk.svg" height="52" alt="Download APK v1.2.0" />
  </a>
  &nbsp;
  <a href="https://github.com/Venompool888/nrfw-countdown-widget/releases/latest">
    <img src="docs/images/btn-github-releases.svg" height="52" alt="All GitHub Releases" />
  </a>
  &nbsp;
  <a href="schedule.json">
    <img src="docs/images/btn-schedule-json.svg" height="52" alt="Live Schedule JSON" />
  </a>
</p>

<p align="center">
  <sub>
    <strong>Direct Download / 直链下载：</strong>
    <a href="https://github.com/Venompool888/nrfw-countdown-widget/releases/download/v1.2.0/NRFW-Countdown-Widget-v1.2.0.apk"><code>NRFW-Countdown-Widget-v1.2.0.apk</code></a>
    &nbsp;·&nbsp;
    <a href="https://github.com/Venompool888/nrfw-countdown-widget/releases/download/v1.2.0/SHA256SUMS.txt"><code>SHA256SUMS.txt</code></a>
    &nbsp;·&nbsp;
    <a href="https://raw.githubusercontent.com/Venompool888/nrfw-countdown-widget/main/schedule.json"><code>schedule.json (Raw)</code></a>
  </sub>
</p>

---

## Workshop Showcase · 双语工坊实机展示

<p align="center">
  <img src="docs/images/showcase-workshop.png" alt="Bespoke Bilingual Workshop Showcase on Pixel" width="100%" />
</p>

- **Zero-Flash Blur-Dissolve Language Switch · 无闪屏模糊溶变中英切换**
  - Switch live between **EN** and **中文** via GPU `RenderEffect` blur-dissolve without recreating the Activity, updating both the app workshop and pinned home-screen widgets simultaneously.
- **80% NRFW Dark Fantasy × 20% Material 3 · 暗金美术与现代工坊布局**
  - Edge-to-edge layout with status-bar scrim protection, tactile spring press feedback, staggered card entrance, and docked bottom apply bar.

---

## Widget Gallery · 四种桌面尺寸与构图

<p align="center">
  <img src="docs/images/showcase-widgets.png" alt="4 Widget Sizes and 4 Art Directions" width="100%" />
</p>

| Size · 尺寸 | Layout · 版式 | Art Directions · 艺术构图 | Highlights · 亮点 |
| :--- | :--- | :--- | :--- |
| **`4×1`** Slim Strip | Header wordmark + twin live countdowns | **Sculpted · 千手浮雕** | Crisp supersampled gold-foil digits tailored for narrow home-screen rows |
| **`4×2`** Dual Altar | Wide wordmark + side-by-side milestones | **Crimson · 油画长卷** | Balanced two-column altar with game serif & tabular fonts |
| **`4×3`** Relic Poster | Tall centerpiece poster + vertical axis | **Manuscript · 古卷圣谕** | Maximum legibility for primary Beta & 1.0 launch tracking |
| **`2×2`** Emblem Tile | Compact tile *(optional headerless mode)* | **Cathedral · 无框悬浮** | Translucent stained-glass & 6 selectable game emblems (`Hands`, `Rose Eye`, `Whispers`, `Torment`, `Hardcore`, `Hourglass`) |

---

## Adaptive Icon & Themed Monochrome · 自适应与主题单色图标

<p align="center">
  <img src="docs/images/showcase-icons.png" alt="Android Adaptive Icon and Material You Monochrome" width="100%" />
</p>

Full `mipmap-anydpi-v26` Android Adaptive Icon with crimson-ember etched rings background, safe-zoned *Many Hands* foreground, and Android 13+ Material You monochrome layer (`uiLoadingImage`) that tints cleanly with your wallpaper palette.

---

## Live Schedule Sync & Auto-Update · 实时规则订阅与版本自动升级

- **2-Phase Open Beta Auto-Transition · 公测两阶段无缝切换**：
  Once Open Beta goes live, all 4 widget sizes automatically switch from **Open Beta Launch** to **Beta Ends** without manual edits.
- **Non-Intrusive Cloud Sync · 无感订阅官方默认规则**：
  Unedited dates and titles sync every **6 hours** in the background (via [`schedule.json`](schedule.json), GitHub Raw + `ETag` caching + jsDelivr mirror fallback). Manually customized fields are preserved until you tap **Reset / 恢复默认**.
- **In-App Release Checker & SHA-256 Upgrade · 应用内自动检查更新与直装升级**：
  Automatically polls [GitHub Releases](https://github.com/Venompool888/nrfw-countdown-widget/releases/latest) every **12 hours** (or anytime via **Check Update / 检查应用更新**), verifies the release APK against its SHA-256 digest over strict GitHub HTTPS hosts, and launches an in-place upgrade via `FileProvider`.

| Milestone · 命运节点 | Default Target (UTC) | Behavior · 规则说明 |
| :--- | :--- | :--- |
| **Open Beta · 公测更新** | `2026-12-17 17:00 UTC` | Primary countdown prior to Beta launch · 公测开启前主倒计时 |
| **Beta Ends · 公测结束** | `2027-01-04 00:00 UTC` *(tentative / 暂定)* | Automatically activates once Open Beta begins · 开测后自动接管显示 |
| **Version 1.0 · 正式版 1.0** | `2027-03-11 00:00 UTC` *(tentative / 暂定)* | Full release milestone synced via [`schedule.json`](schedule.json) |

---

## Install & Upgrade · 安装与升级指南

1. Tap **[DOWNLOAD APK (v1.2.0)](https://github.com/Venompool888/nrfw-countdown-widget/releases/download/v1.2.0/NRFW-Countdown-Widget-v1.2.0.apk)** above (or pick any version from [Releases](https://github.com/Venompool888/nrfw-countdown-widget/releases)).
2. Install on Android **8.0+ (API 26+)**.
   - Upgrading from an earlier official Release (`v1.1.0+`) installs **in-place** and keeps your home-screen widgets intact.
   - If you previously installed a local `debug` build, uninstall it first before installing an officially signed Release APK.
3. Open **NRFW Countdown / 恶意不息倒计时**, pick your widget size, art style, and language (**EN / 中文**), and tap **Pin / 钉选桌面** (or add the widget from your launcher's widget picker).

---

<details>
<summary><strong>Building from Source &amp; CI Signing Setup · 源码构建与自动签名密钥说明</strong></summary>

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
When pushing a `v*` tag, [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) automatically signs, verifies (`apksigner` / `aapt2`), generates `SHA256SUMS.txt`, and publishes a GitHub Release when these secrets are configured (falling back to Debug APKs on forks/PRs without secrets):

| Secret | Description |
| --- | --- |
| `NRFW_KEYSTORE_BASE64` | Base64-encoded JKS / PKCS12 release keystore |
| `NRFW_KEYSTORE_PASSWORD` | Keystore password |
| `NRFW_KEY_ALIAS` | Signing key alias |
| `NRFW_KEY_PASSWORD` | Signing key password |

</details>

---

## Disclaimer & License · 免责声明与开源协议

This is an unofficial, non-commercial fan project created for personal desktop customization. *No Rest for the Wicked* (《恶意不息》) and all game artwork, logos, icons, and typography assets are the property of **Moon Studios** and their respective rights holders.  
Original source code in this repository is licensed under the [MIT License](LICENSE); third-party game assets are explicitly excluded from the MIT grant.
