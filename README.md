<div align="center">

# Flow Launcher

**Minimalist · Vietnamese-First · Ultra-Lightweight · Privacy-First Android Home Launcher**

[![Android CI](https://github.com/Annguyen011/flow-launcher/actions/workflows/android-ci.yml/badge.svg)](https://github.com/Annguyen011/flow-launcher/actions/workflows/android-ci.yml)
![Version](https://img.shields.io/badge/release-v1.1.0-60A5FA?style=flat)
![Release APK](https://img.shields.io/badge/release%20APK-2.5%20MB-34D399?style=flat)
![Android](https://img.shields.io/badge/Android-8.0%20%E2%80%93%2015%20(API%2026%E2%80%9335)-A78BFA?style=flat)
![Kotlin](https://img.shields.io/badge/Kotlin%20%2B%20Compose-Material%203-F472B6?style=flat)

<br/>

<img src="docs/screenshots/hero_showcase.jpg" alt="Flow Launcher v1.1.0 — Home Screen, App List & Layered Recents Deck" width="100%"/>

*Minh họa giao diện Flow Launcher v1.1.0: Màn hình chính tối giản + Thanh Recents bên trái · Danh sách ứng dụng A–Z siêu mượt với bộ icon vector Lawnicons · Ngăn xếp ứng dụng gần đây dạng thẻ xếp lớp.*

</div>

---

## 5 Curated Themes & Signature Icon Artistry

<div align="center">
<img src="docs/screenshots/themes_showcase.jpg" alt="Flow Launcher 5 Curated Themes — Lucian Lab, Pure AMOLED, Nordic Frost, Tokyo Night, Snow White" width="100%"/>
</div>

| Theme | Aesthetic | Signature Icon Style |
|-------|-----------|----------------------|
| **Lucian Lab** | Obsidian · Swiss Minimal | Frosted smoked glass, 45° sheen & Swiss registration dot |
| **Pure AMOLED** | True `#000000` · OLED Saver | Pitch-black core with glowing double hairline neon rim |
| **Nordic Frost** | Arctic Slate · Calm Blue | Soft circular glacier pebble with top ice specular glow |
| **Tokyo Night** | Midnight · Cyberpunk Neon | Chamfered cut-corner badge, magenta→cyan neon border & CRT micro-lines |
| **Snow White** | Alabaster · Crisp Light | Tactile porcelain tile with clean ink contrast & cobalt pip |

---

## Highlights (v1.1.0)

### Core Experience & Navigation
- **Real Android Home Launcher**: `ACTION_MAIN`, `CATEGORY_HOME`, `CATEGORY_DEFAULT`, Work-Profile-safe `LauncherApps` API, Adaptive Icons, and official `RoleManager.ROLE_HOME` (with `ACTION_HOME_SETTINGS` fallback for Android 8–9).
- **Icon-First Minimalist Home Screen**: Clean typography clock (Digital Minimal, Digital Bold, Analog, 12h/24h, optional seconds), battery, resumed-only IO hardware telemetry (RAM, storage, battery temp, network), calendar, Open-Meteo weather, MediaSession music, and pure-icon glass dock.
- **Left Quick Recents Rail + Layered Stacked Deck**: Tap the floating vertical glass rail on the left edge to open the GPU-accelerated **Layered Stacked Cards** Recents Deck — swipe sideways cleanly to remove items, pin apps, or jump to System Recents.
- **Zero-Lag Native Alphabet Scrubber**: Native `RecyclerView` with zero Compose recomposition during scroll, background icon pre-warming, left/right-handed scrubber, Vietnamese diacritic bucketing (`Cài đặt` → `C`, `Đồng hồ` → `D`), and GPU teardrop indicator.

### Smart & Productivity Features (100% Offline)
- **Smart Home Screen**: Learns local launch habits across 4 time-of-day buckets (Morning, Workday, Evening, Night) and surfaces contextual icon suggestions automatically — zero cloud, zero tracking.
- **65+ Bundled Lawnicons (Apache 2.0) + Smart Icon Engine**: Crisp hand-drawn vector icons covering 241+ popular Android, Vietnamese (`Zalo`, `Momo`, `Shopee`, `Grab`), and OEM packages, with **Glass**, **Monochrome**, **Outline**, and **Material You** styles + third-party Icon Pack (`appfilter.xml`) support.
- **Focus Profiles (Study · Work · Leisure · Sleep)**: Each profile has its own dedicated **App List**, **Widget Visibility**, and **Theme**, enforced consistently across Home, All Apps, Search, Suggestions, Recents, and Folders.
- **Theme Studio**: Create custom themes with live preview, **Export `.json`**, **Import `.json`** (SAF), and **Share** directly via Android Share Sheet.
- **Universal Search 2.0**: Instant offline Vietnamese search (`cai dat`, `fb`, `yt`, `< 100 ms` across 500 apps), **Quick Calculator** (`125000 * 3 + 50000`), **Contacts Search** (opt-in `READ_CONTACTS` with Call/SMS buttons), **App Shortcuts**, and **System Settings** (Wi-Fi, Bluetooth, Pin, Màn hình, Bộ nhớ, Nhà phát triển...).

### Stability, Privacy & OEM Compatibility
- **Privacy-First Notifications**: Default-on OTP/2FA & lockscreen content redaction, Work/Personal profile separation, inline `RemoteInput` direct reply, zero logging, and instant state wipe on access revoke.
- **Non-Destructive Room Migrations & Safe Backup**: Room DB v2 (`MIGRATION_1_2` + exported schema) and 1.5 MB stream-bounded transactional JSON Backup & Restore with Preview, **Replace / Merge**, and automatic pre-restore safety backup.
- **Optimized for Low-End & 90Hz Devices**: Tuned for **OPPO CPH2083 (Android 9)** and **itel P55s (Android 13/14, 90Hz)** plus Xiaomi, Samsung, Realme, and Vivo — `RGB_565` downsampled wallpaper cache, automatic 90Hz/120Hz display mode selection, notch/punch-hole cutout support, and 1-tap OEM battery stability guide.

---

## Measured Footprint (v1.1.0)

| Metric | Measured Value | Notes |
|--------|----------------|-------|
| Release APK (R8 + shrinkResources) | **2.5 MB** | `app-release-unsigned.apk` |
| Release AAB (`bundleRelease`) | **5.2 MB** | `app-release.aab` |
| Automated Unit Tests (`./gradlew test`) | **18 / 18 PASSED** | Debug & Release variants |
| Strict Android Lint (`./gradlew lint`) | **0 Errors** | `abortOnError = true`, `checkReleaseBuilds = true` |
| 500-App Vietnamese Search Latency | **< 100 ms** | Zero-allocation single-pass diacritic folding |
| Physical Device RAM (OPPO CPH2083, Debug APK) | **~56 MB Total PSS** | Java Heap `6.5 MB`, Native Heap `4.8 MB` |

---

## Upgrading from v1.0.0

> **Signing Migration Notice**: `v1.0.0` was signed with a local debug certificate. Starting with `v1.1.0`, Release builds no longer use the debug keystore.
> - To upgrade in-place over `v1.0.0`, install `FlowLauncher-v1.1.0-debug.apk`.
> - When switching to an officially signed Release APK: export your JSON backup in `v1.0.0` (*Settings → System & Backup → Export*), uninstall `v1.0.0`, install the signed `v1.1.0` APK, and import your backup.

---

## Build on Fedora Linux

### Prerequisites
- **JDK 17** (Temurin 17 or `java-17-openjdk-devel`)
- **Android SDK** (`platform-tools`, `platforms;android-35`, `build-tools;35.0.0`)

```bash
export JAVA_HOME=~/Android/jdk-17
export ANDROID_HOME=~/Android/Sdk
export PATH="$ANDROID_HOME/platform-tools:$PATH"
```

### Build, Test, Lint & Bundle
```bash
./gradlew test
./gradlew lint
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew bundleRelease
```

### Release Signing (Never Commit Keystores)
Provide your release keystore via environment variables (`FLOW_KEYSTORE_PATH`, `FLOW_KEYSTORE_PASSWORD`, `FLOW_KEY_ALIAS`, `FLOW_KEY_PASSWORD`) or an untracked `keystore.properties` file in the repo root:
```properties
storeFile=/path/to/flow-release.jks
storePassword=***
keyAlias=flow-release
keyPassword=***
```

## Install via ADB (USB Debugging)
```bash
adb devices -l
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.flow.launcher/.MainActivity
```

## Set as Default Android Launcher
1. Open **Flow Launcher** → tap the **Home** badge or go to *Settings → System & Backup → Default Home App*.
2. On **Android 10–15** (e.g., **itel P55s**), select **Flow Launcher** in the official `RoleManager.ROLE_HOME` dialog.
3. On **Android 8–9** (e.g., **OPPO CPH2083**), choose **Flow Launcher** in **Default Home App** settings.

---

## Documentation
- [AUDIT_REPORT.md](AUDIT_REPORT.md) — v1.0.0 Audit & v1.1.0 Remediation
- [ARCHITECTURE.md](ARCHITECTURE.md) — Clean Architecture, Room v2, and API decisions
- [FEATURES.md](FEATURES.md) — Complete feature overview
- [PERFORMANCE_REPORT.md](PERFORMANCE_REPORT.md) — Measured sizes, search latency, and RAM
- [TEST_REPORT.md](TEST_REPORT.md) — Unit tests, Lint gate, and physical device verification
- [SECURITY.md](SECURITY.md) — Security posture & permissions audit
- [PRIVACY.md](PRIVACY.md) — Privacy policy
- [ROADMAP.md](ROADMAP.md) — Roadmap beyond v1.1.0
- [CHANGELOG.md](CHANGELOG.md) — Release history

## Attribution & License
- Bundled monochrome vector icons are sourced from [Lawnicons](https://github.com/LawnchairLauncher/lawnicons) (**Apache License 2.0**).
- Optional weather data is provided by [Open-Meteo.com](https://open-meteo.com/).
- Project License: *Pending owner confirmation* (MIT / Apache-2.0 / GPL-3.0).
