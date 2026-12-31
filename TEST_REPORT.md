# Flow Launcher — Test & Verification Report (v1.1.0)

**Date**: 2026-12-31  
**Version**: `1.1.0` (`versionCode = 2`)  
**Build Environment**: Fedora Linux 44, Temurin JDK 17.0.21.1, Gradle 8.11.1, AGP 8.7.3, Kotlin 2.0.21, Android SDK API 35  
**Target Physical Device**: OPPO CPH2083 (Android 9 / API 28), USB ADB *(device serial redacted)*

---

## 1. Build & Quality Gate Verification

| Task | Result | Output / Notes |
|------|--------|----------------|
| `./gradlew test` | **PASSED** | 14/14 unit tests passed across `testDebugUnitTest` & `testReleaseUnitTest` (17s) |
| `./gradlew lint` | **PASSED** | Strict quality gate (`abortOnError = true`, `checkReleaseBuilds = true`, `app/lint.xml`) — **0 errors** |
| `./gradlew assembleDebug` | **PASSED** | `app/build/outputs/apk/debug/app-debug.apk` (**20 MB**) |
| `./gradlew assembleRelease` | **PASSED** | `app/build/outputs/apk/release/app-release-unsigned.apk` (**2.4 MB**, R8 + resource shrinking, cleanly unsigned) |
| `./gradlew bundleRelease` | **PASSED** | `app/build/outputs/bundle/release/app-release.aab` (**5.0 MB**) |
| Room Exported Schema | **PASSED** | `app/schemas/com.flow.launcher.core.database.FlowDatabase/2.json` (9.3 KB) |

### Signing Verification (`apksigner`)
- `app-debug.apk`: Signed with local debug key (`CN=Android Debug`).
- `app-release-unsigned.apk`: Verified **unsigned** (`Missing META-INF/MANIFEST.MF`) — confirms debug signing is no longer attached to release builds.

### Artifact SHA-256 Checksums
```text
0caa1db1e0762cc8cd294751335a159055ac91e365554a2e328e114a1311f4d0  app/build/outputs/apk/debug/app-debug.apk
79b0238c5670af6e19c3cdbb4043240df63913673d710f6e200fe39b9564e4e0  app/build/outputs/apk/release/app-release-unsigned.apk
379dacb3d79b2eb21f179095dc5bee6ff751c7ce0523653e57ba85f858c4f969  app/build/outputs/bundle/release/app-release.aab
```

---

## 2. Automated Unit Tests (`./gradlew test`)

**14/14 unit tests PASSED** across both Debug and Release variants:

| Test Suite | Test Case | Result |
|------------|-----------|--------|
| `VietnameseTextUtilsTest` | `normalize_removesVietnameseDiacriticsAndHandlesDStroke` | **PASS** |
| `VietnameseTextUtilsTest` | `alphabetBucket_mapsDiacriticsAndSymbolsCorrectly` | **PASS** |
| `VietnameseTextUtilsTest` | `matchScore_findsFbYtAndCaiDat` | **PASS** |
| `VietnameseTextUtilsTest` | `matchScore_prioritizesFrequentlyUsedApps` | **PASS** |
| `VietnameseTextUtilsTest` | `searchPerformance_over250AppsUnder100ms` | **PASS** |
| `AppKeyAndBackupTest` | `appKey_roundTripWithWorkProfileSerial` | **PASS** |
| `AppKeyAndBackupTest` | `backupPayload_jsonRoundTripPreservesSchemaAndData` | **PASS** |
| `V110StabilityAndFeatureTests` | `quickCalculator_evaluatesValidExpressionsAndRejectsInvalid` | **PASS** |
| `V110StabilityAndFeatureTests` | `notificationPrivacyFilter_detectsOtpAndSensitiveCodes` | **PASS** |
| `V110StabilityAndFeatureTests` | `backupValidation_rejectsMalformedJsonAndUnsupportedSchema` | **PASS** |
| `V110StabilityAndFeatureTests` | `backupValidation_rejectsOversizedPayload` | **PASS** |
| `V110StabilityAndFeatureTests` | `launcherSettings_sanitizedClampsOutOfRangeValues` | **PASS** |
| `V110StabilityAndFeatureTests` | `weatherCoordinates_validatesBounds` | **PASS** |
| `V110StabilityAndFeatureTests` | `search500VietnameseApps_staysUnder100ms` | **PASS** |

---

## 3. Physical Device In-Place Upgrade Verification (OPPO CPH2083, Android 9)

- **Installed Version Before**: `versionCode=1`, `versionName=1.0.0`
- **Upgrade Command**: `adb install -r app/build/outputs/apk/debug/app-debug.apk` → **Success**
- **Installed Version After**: `versionCode=2`, `versionName=1.1.0`
- **Room `MIGRATION_1_2` & Launch Check**: `am force-stop` + `am start -W -n com.flow.launcher/.MainActivity` → Process active (`pid 6417`)
- **Crash Check** (`adb logcat -d -s AndroidRuntime:E`): **0 crashes / 0 uncaught exceptions**
- **Memory Snapshot** (`dumpsys meminfo com.flow.launcher`, Debug APK): Dalvik Heap Alloc `5,056 KB` (~4.9 MB), Native Heap `33,552 KB`, Graphics `14,915 KB`, Total PSS `169,086 KB` (includes 65 MB uncompressed debug `.apk mmap`).

---

## 4. Compatibility & Extended Test Matrix

| Area | Status | Notes |
|------|--------|-------|
| Android 9 (API 28) — OPPO CPH2083 | **PASSED** (Upgrade + Launch + 0 crashes) | Physical device via USB ADB |
| Android 10–15 / Samsung / Xiaomi / Pixel / Realme | **NOT TESTED** | Devices/emulators not attached in this environment |
| Compose UI Instrumentation Tests (`connectedAndroidTest`) | **NOT TESTED** | Requires unlocked device/emulator |
| Jetpack Macrobenchmark & Startup Benchmark | **NOT TESTED** | Requires unlocked Android 13+ reference device |
| Work Profile Multi-User Runtime Test | **NOT TESTED** | Unit-tested via `AppKey` + `FlowNotificationListenerService` profile-key isolation; requires physical device with provisioned Work Profile for E2E |
| Room `MigrationTestHelper` Instrumentation Test | **NOT TESTED** | Real v1.0.0 → v1.1.0 upgrade verified on OPPO CPH2083; instrumentation test requires `androidTest` runner |
