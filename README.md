# Flow Launcher

**Flow Launcher** is a minimalist, ultra-lightweight, privacy-first Android Home Launcher written in **Kotlin** and **Jetpack Compose**, engineered for smooth one-handed navigation and low-end device performance.

## Highlights

- **Real Android Launcher**: Supports `ACTION_MAIN`, `CATEGORY_HOME`, `CATEGORY_DEFAULT`, `LauncherApps` API, Work Profiles, Adaptive Icons, and official `RoleManager.ROLE_HOME` (with `ACTION_HOME_SETTINGS` fallback on Android 8–9).
- **One-Handed Minimalist Home**: System wallpaper with automatic contrast scrim, customizable clock (Digital Minimal, Digital Bold, Analog), date, battery, optional Open-Meteo weather, opt-in Calendar events, MediaSession music controls, folders, and favorite apps.
- **Alphabet Navigation**: Left/right-handed vertical scrubber with Vietnamese diacritic grouping (`Cài đặt` → `C`, `Đồng hồ` → `D`, digits/symbols → `#`), real-time scroll, overlay bubble, and optional haptic feedback.
- **Instant Local Search**: Diacritic-insensitive Vietnamese (`cai dat` → Cài đặt), acronyms & shorthands (`fb` → Facebook, `yt` → YouTube), fuzzy subsequence + typo tolerance, and launch-frequency ranking — 100% offline.
- **Notifications & Quick Actions**: `NotificationListenerService` with unread badges, inline previews, dismiss, and `RemoteInput` direct reply — zero logging, zero network transmission.
- **Real Widgets & Stacks**: `AppWidgetHost` integration with swipeable Widget Stacks (`HorizontalPager`), bind/configure flows, and height resizing.
- **5 Original Themes + Material You**: Pure Black (AMOLED), Snow White, Graphite, Forest, Ocean, plus Android 12+ Dynamic Color and third-party Icon Pack (`appfilter.xml`) support.
- **Digital Wellbeing & Backup**: Opt-in `UsageStatsManager` daily usage & time goals, Focus Mode (hides distracting apps), and JSON Backup & Restore via Storage Access Framework.
- **Bilingual**: Full Vietnamese (`vi`) and English (`en`) UI.

## Build on Fedora Linux

### Prerequisites

- **JDK 17** (e.g., Temurin 17 or `java-17-openjdk-devel`)
- **Android SDK** (`platform-tools`, `platforms;android-35`, `build-tools;35.0.0`)

```bash
export JAVA_HOME=~/Android/jdk-17
export ANDROID_HOME=~/Android/Sdk
export PATH="$ANDROID_HOME/platform-tools:$PATH"
```

### Build, Test & Lint

```bash
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew test
./gradlew lint
```

Outputs:
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK (unsigned): `app/build/outputs/apk/release/app-release-unsigned.apk`

## Install via ADB (USB Debugging)

1. Enable **Developer Options** and **USB Debugging** on your Android phone (Android 8.0 / API 26+).
2. Connect via USB and verify device authorization:
   ```bash
   adb devices -l
   ```
3. Install the Debug APK:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
4. Launch Flow Launcher:
   ```bash
   adb shell am start -n com.flow.launcher/.MainActivity
   ```

## Set as Default Android Launcher

1. Open **Flow Launcher** and tap **Set as Default Launcher** (in Onboarding, Home banner, or *Settings → Advanced Settings*).
2. On **Android 10+ (API 29+)**, Android opens the official `RoleManager.ROLE_HOME` dialog — select **Flow Launcher** and tap **Set as default**.
3. On **Android 8–9 (API 26–28)**, Android opens **Default Home App** settings (`Settings.ACTION_HOME_SETTINGS`) — choose **Flow Launcher**.

## Documentation

- [ARCHITECTURE.md](ARCHITECTURE.md)
- [FEATURES.md](FEATURES.md)
- [PRIVACY.md](PRIVACY.md)
- [TEST_REPORT.md](TEST_REPORT.md)
- [CHANGELOG.md](CHANGELOG.md)
