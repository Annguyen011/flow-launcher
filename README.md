# Flow Launcher

[![Android CI](https://github.com/Annguyen011/flow-launcher/actions/workflows/android-ci.yml/badge.svg)](https://github.com/Annguyen011/flow-launcher/actions/workflows/android-ci.yml)

**Flow Launcher** (`com.flow.launcher`) is a minimalist, ultra-lightweight (**2.4 MB** R8 release APK), privacy-first Android Home Launcher built with **Kotlin**, **Jetpack Compose**, and **Native RecyclerView** — engineered for Vietnamese-first usability, one-handed navigation, and low-end Android devices.

## Highlights (v1.1.0)

- **Real Android Launcher**: `ACTION_MAIN`, `CATEGORY_HOME`, `CATEGORY_DEFAULT`, Work-Profile-safe `LauncherApps` API, Adaptive Icons, and official `RoleManager.ROLE_HOME` (with `ACTION_HOME_SETTINGS` fallback on Android 8–9).
- **Smart Home Screen (100% Offline)**: One-handed minimalist layout with system wallpaper contrast adaptation, customizable clock, date, battery, system stats HUD, calendar, Open-Meteo weather, MediaSession music, and on-device time-of-day app habit suggestions.
- **Ultra-Smooth Alphabet Navigation**: Native `RecyclerView` app list + left/right-handed vertical scrubber (`#`, `A–Z`) with Vietnamese diacritic bucketing (`Cài đặt` → `C`, `Đồng hồ` → `D`), real-time overlay bubble, and haptic feedback.
- **Universal Search 2.0**: Diacritic-insensitive Vietnamese search (`cai dat` → Cài đặt), acronyms (`fb`, `yt`), fuzzy typo tolerance (< 100 ms across 500 apps), built-in **Quick Calculator**, and **Settings Quick Jump**.
- **5 Curated Themes + Theme Studio**: **Lucian Lab**, **Pure AMOLED**, **Nordic Frost**, **Tokyo Night**, and **Snow White**, plus custom theme colors and bespoke minimalist wallpapers.
- **Smart Icon Engine**: Uniform icon styles (**Original**, **Glass**, **Monochrome**, **Outline**, **Material You**) plus third-party Icon Pack (`appfilter.xml`) support and `onTrimMemory` cache management.
- **Focus Profiles & Recents Deck 2.0**: Unified Focus Mode (**Study**, **Work**, **Leisure**, **Sleep**) across Home, All Apps, Search, Suggestions, Recents, and Folders, plus pinnable Recent App History.
- **Privacy-First Notifications**: Default-on OTP/sensitive & lockscreen content redaction, Work/Personal profile isolation, inline `RemoteInput` direct reply, zero logging, and instant cleanup on access revoke.
- **Safe Persistence & Backup**: Non-destructive Room v2 migrations (`MIGRATION_1_2` + exported schema) and stream-bounded transactional JSON Backup & Restore with Preview, **Replace / Merge**, and automatic pre-restore safety backup.
- **Bilingual**: Vietnamese (`vi`) and English (`en`) UI.

## Upgrading from v1.0.0 to Official Release v1.1.0

`v1.0.0` was signed with a local debug key. Starting with `v1.1.0`, Release builds require a dedicated release keystore and will not overwrite a debug-signed `v1.0.0` installation directly:
1. Export a backup in `v1.0.0` (*Settings → Backup & Restore → Export JSON*).
2. Uninstall `v1.0.0`.
3. Install the signed `v1.1.0` APK and import your backup.

## Build on Fedora Linux

### Prerequisites
- **JDK 17** (e.g., Temurin 17 or `java-17-openjdk-devel`)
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

Outputs:
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk` (20 MB)
- Release APK (unsigned by default): `app/build/outputs/apk/release/app-release-unsigned.apk` (2.4 MB)
- Release AAB: `app/build/outputs/bundle/release/app-release.aab` (5.0 MB)

### Release Signing (Never Commit Secrets)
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
1. Open **Flow Launcher** → **Set as Default Launcher** (Onboarding, Home banner, or *Settings → Advanced*).
2. On **Android 10+ (API 29+)**, select **Flow Launcher** in the official `RoleManager.ROLE_HOME` prompt.
3. On **Android 8–9 (API 26–28)**, select **Flow Launcher** in **Default Home App** settings.

## Documentation
- [AUDIT_REPORT.md](AUDIT_REPORT.md) — v1.0.0 Audit & v1.1.0 Remediation
- [ARCHITECTURE.md](ARCHITECTURE.md) — Clean Architecture, Room v2, and API decisions
- [FEATURES.md](FEATURES.md) — Complete feature overview
- [PERFORMANCE_REPORT.md](PERFORMANCE_REPORT.md) — Measured sizes, search latency, and RAM
- [TEST_REPORT.md](TEST_REPORT.md) — Unit tests, Lint gate, and physical device verification
- [SECURITY.md](SECURITY.md) — Security posture, permissions audit, and vulnerability reporting
- [PRIVACY.md](PRIVACY.md) — Privacy policy
- [ROADMAP.md](ROADMAP.md) — Roadmap beyond v1.1.0
- [CHANGELOG.md](CHANGELOG.md) — Release history

## License
*Pending owner confirmation* — Please confirm your preferred license (e.g., MIT, Apache-2.0, or GPL-3.0) before adding a `LICENSE` file.
