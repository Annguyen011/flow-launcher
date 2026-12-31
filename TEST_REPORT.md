# Flow Launcher — Test & Verification Report (v1.1.2)

**Date**: 2027-01-01  
**Version**: `1.1.2` (`versionCode = 4`, `applicationId = com.flow.launcher`)  
**Build Environment**: Fedora Linux 44, Temurin JDK 17.0.21.1, Gradle 8.11.1, AGP 8.7.3, Kotlin 2.0.21, Android SDK API 35  
**Connected Physical Test Device**: OPPO CPH2083 (Android 9 / API 28, USB ADB, *device serial redacted*)  
**P50s / Transsion itelOS Device**: **NOT TESTED** *(device was not physically connected via USB during this test cycle)*

---

## 1. Clean Build, Unit Tests & Strict Lint Verification

| Command | Result | Output / Notes |
|---------|--------|----------------|
| `./gradlew clean test` | **PASSED** | **21 / 21 unit tests PASSED** across Debug & Release (0 compiler warnings) |
| `./gradlew lint` | **PASSED** | Strict quality gate (`abortOnError = true`, `checkReleaseBuilds = true`) — **0 errors** |
| `./gradlew assembleDebug` | **PASSED** | `app/build/outputs/apk/debug/app-debug.apk` (**19 MB**) |
| `./gradlew assembleRelease` | **PASSED** | `FlowLauncher-v1.1.2-release-signed.apk` (**2.4 MB**, R8 + shrinkResources) |
| `./gradlew bundleRelease` | **PASSED** | `app/build/outputs/bundle/release/app-release.aab` (**5.2 MB**) |
| `apksigner verify --verbose` | **PASSED** | **`Verifies`** · APK Signature Scheme v2 = `true`, v3 = `true` · SHA-256 `f14d0ad0...599bf6` (matches `v1.0.0` / `v1.1.1`) |

### Artifact SHA-256 Checksums
```text
fe21de96c2e189cd990a9d33e8d1a9405920b9d717cda255c5e747a4c5e36099  FlowLauncher-v1.1.2-release-signed.apk
d2459930ca40e3ab3a9aa582db05d375d826992756defb6a5afb0cfd4a750390  FlowLauncher-v1.1.2-debug.apk
53bbb10314bf75767fba2f9f2356b33908f7377b968aa1f24e8d6be438d9e8d9  FlowLauncher-v1.1.2-release.aab
```

---

## 2. Physical Device In-Place Upgrade Verification (OPPO CPH2083, Android 9)

- **Default Home Check** (`cmd package resolve-activity ... CATEGORY_HOME`): `com.flow.launcher/.MainActivity` (`isDefault=true`)
- **Installed Before**: `versionCode=3`, `versionName=1.1.1`
- **Upgrade Command**: `adb install -r FlowLauncher-v1.1.2-release-signed.apk` → **Success** (in-place update, zero data loss)
- **Installed After**: `versionCode=4`, `versionName=1.1.2`
- **Crash Check** (`adb logcat -d -s AndroidRuntime:E`): **0 crashes / 0 exceptions**
- **Memory Snapshot** (`dumpsys meminfo com.flow.launcher`, Signed Release APK):
  - Java Heap: **4,380 KB (~4.3 MB)**
  - Native Heap: **28,324 KB (~27.7 MB)**
  - Graphics: **13,023 KB (~12.7 MB)**
  - Total PSS: **64,531 KB (~63.0 MB)**

---

## 3. Regression Checklist & Outcome Distinction

| Scenario | Verified Outcome / Status |
|----------|---------------------------|
| 1. Automated Unit Tests (Vietnamese search, Calculator, OTP filter, Backup validation, Focus Profiles, Stealth Vault PIN hash, v1.1.2 opt-in defaults) | **PASSED (21/21)** |
| 2. In-place upgrade `v1.1.1 → v1.1.2` on OPPO CPH2083 (Android 9) | **PASSED** (0 crashes, settings/favorites preserved) |
| 3. Flow History removal vs Android Recents vs Background Process vs Manual Force Stop | **Distinctly modeled & labeled in UI** — removing from Flow History never claims OS task closure; System Recents (`GLOBAL_ACTION_RECENTS`) & Android App Info ("Buộc dừng trong cài đặt Android") are clearly separated. |
| 4. Physical P50s / itelOS (Transsion) E2E testing (Back/Home gestures, Accessibility persistence, 90Hz, reboot, process death) | **NOT TESTED** (physical P50s device not attached over USB) |
| 5. Interactive UI scenarios (1–21 on unlocked Android 13–15 device) | **NOT TESTED** (requires physical unlocked Android 13+ / P50s device) |
