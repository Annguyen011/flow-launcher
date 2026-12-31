# Flow Launcher — Test & Verification Report

**Date**: 2026-12-31  
**Build Environment**: Fedora Linux 44, Temurin JDK 17.0.21.1, Gradle 8.11.1, AGP 8.7.3, Kotlin 2.0.21, Android SDK API 35  
**Target Physical Device**: OPPO CPH2083 (Android 9 / API 28), USB ADB (`LZ55CE4SRC7TVWNB`)

---

## 1. Build Verification

| Task | Result | Output / Size |
|------|--------|---------------|
| `./gradlew assembleDebug` | **PASSED** | `app/build/outputs/apk/debug/app-debug.apk` (19 MB) |
| `./gradlew assembleRelease` | **PASSED** | `app/build/outputs/apk/release/app-release-unsigned.apk` (**2.1 MB**, R8 + resource shrinking enabled) |
| `./gradlew lint` | **PASSED** | Report at `app/build/reports/lint-results-debug.html` |

Zero Kotlin compiler warnings.

---

## 2. Automated Unit Tests (`./gradlew test`)

7/7 unit tests passed across both `testDebugUnitTest` and `testReleaseUnitTest`:

| Test Suite | Test Case | Result | Time |
|------------|-----------|--------|------|
| `VietnameseTextUtilsTest` | `normalize_removesVietnameseDiacriticsAndHandlesDStroke` | PASS | 89 ms (cold JVM) |
| `VietnameseTextUtilsTest` | `alphabetBucket_mapsDiacriticsAndSymbolsCorrectly` | PASS | < 1 ms |
| `VietnameseTextUtilsTest` | `matchScore_findsFbYtAndCaiDat` | PASS | < 1 ms |
| `VietnameseTextUtilsTest` | `matchScore_prioritizesFrequentlyUsedApps` | PASS | 5 ms |
| `VietnameseTextUtilsTest` | `searchPerformance_over250AppsUnder100ms` | PASS | **60 ms** (253 Vietnamese+English apps, < 100 ms target met) |
| `AppKeyAndBackupTest` | `appKey_roundTripWithWorkProfileSerial` | PASS | 20 ms |
| `AppKeyAndBackupTest` | `backupPayload_jsonRoundTripPreservesSchemaAndData` | PASS | 125 ms |

---

## 3. Physical Device Verification (ADB)

- **Install**: `adb install -r app/build/outputs/apk/debug/app-debug.apk` → **Success**
- **Launch**: `adb shell am start -W -n com.flow.launcher/.MainActivity` → Process started (`pid 23007`)
- **Crash Check** (`adb logcat -d -s AndroidRuntime:E`): **0 crashes / 0 exceptions**
- **Memory Snapshot** (`adb shell dumpsys meminfo com.flow.launcher` — Debug APK):
  - Native Heap Alloc: `11,077 KB` (~10.8 MB)
  - Dalvik Heap Alloc: `4,003 KB` (~3.9 MB)
  - Total PSS (Debug build with uncompressed APK/DEX mmap): `125,199 KB` (Release R8 APK is 2.1 MB vs 19 MB Debug)

### Notes / Unmeasured Benchmarks
- Cold start `WaitTime` on `am start -W` reported `Status: timeout` because the test device screen was locked during automated launch; warm/cold frame timing and Macrobenchmark should be run with the screen unlocked on Android 13+ reference hardware.
- Compose UI Instrumentation tests and Work Profile multi-user tests require an unlocked device/emulator with a configured Work Profile.
