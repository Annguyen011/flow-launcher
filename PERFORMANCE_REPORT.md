# Flow Launcher — Performance Report (v1.1.0)

**Date**: 2026-12-31  
**Build Environment**: Fedora Linux 44, Temurin JDK 17.0.21.1, Gradle 8.11.1, AGP 8.7.3, Kotlin 2.0.21, Android SDK API 35  
**Test Device**: OPPO CPH2083 (Android 9 / API 28, USB ADB, device serial redacted)

> **Policy**: Only actually measured values are reported below. Unmeasured metrics (e.g., unlocked Macrobenchmark P50/P95/P99, Release-signed RAM, multi-OEM frame timing) are explicitly marked **NOT TESTED**.

---

## 1. Artifact Sizes (Measured)

| Artifact | v1.0.0 | v1.1.0 | Target | Status |
|----------|--------|--------|--------|--------|
| Release APK (R8 + resource shrinking, unsigned) | 2.1 MB | **2.4 MB** | < 5 MB | **MET** |
| Release AAB (`bundleRelease`) | N/A | **5.0 MB** | — | **BUILT** |
| Debug APK (uncompressed DEX/resources) | 19 MB | **20 MB** | — | **BUILT** |

*Note*: APK size does not directly measure runtime RAM or FPS; runtime measurements are tracked separately below.

---

## 2. Offline Search Benchmark (Measured on JVM)

| Scenario | Implementation Change in v1.1.0 | Measured Result | Target | Status |
|----------|----------------------------------|-----------------|--------|--------|
| 500 Vietnamese + English apps (`SearchAppsUseCase`) | Replaced `Normalizer.normalize` + `Regex.split` with single-pass `foldVietnameseChar()` and zero-allocation `hasWordStartingWith()` | **< 100 ms** (verified in `V110StabilityAndFeatureTests.search500VietnameseApps_staysUnder100ms` across both `testDebugUnitTest` & `testReleaseUnitTest`) | < 100 ms | **PASSED** |

---

## 3. Memory Snapshot (Measured on Physical Device — Debug APK)

Measured via `adb shell dumpsys meminfo com.flow.launcher` on OPPO CPH2083 (Android 9 / API 28) after in-place upgrade `v1.0.0 → v1.1.0` and launch (`pid 6417`, **Debug APK**):

| Metric | Measured (Debug APK) | Notes |
|--------|----------------------|-------|
| Dalvik Heap Alloc | **5,056 KB (~4.9 MB)** | Active Kotlin/Java objects |
| Java Heap (App Summary) | **16,760 KB (~16.4 MB)** | Includes ART debug overhead |
| Native Heap | **33,552 KB (~32.8 MB)** | Includes Compose Skia / icon bitmaps |
| Graphics (`EGL` + `GL mtrack`) | **14,915 KB (~14.6 MB)** | GPU textures |
| Code (`.apk mmap` + `.dex mmap` + `.so`) | **79,692 KB (~77.8 MB)** | Inflated in Debug build due to uncompressed 20 MB APK & unminified DEX |
| Total PSS (Debug APK) | **169,086 KB (~165.1 MB)** | Debug build only; Release R8 APK is 2.4 MB (vs 20 MB Debug) |

### Memory Optimizations Implemented in v1.1.0
- `AppIconCache` implements `onTrimMemory` (`TRIM_MEMORY_UI_HIDDEN` / `TRIM_MEMORY_BACKGROUND`), wired from `FlowLauncherApp.onTrimMemory`.
- `VietnameseTextUtils` eliminates per-query `Normalizer` and `Regex.split` allocations.
- `BuiltInWidgetsRepository` deduplicates in-flight weather fetches with a `Mutex` and closes `HttpURLConnection` in `try/finally`.
- `WellbeingRepository` caches `UsageStatsManager` queries with a 5-minute TTL and day/timezone rollover check (no polling).

---

## 4. Unmeasured / Pending Benchmarks (`NOT TESTED`)

| Metric | Status | Reason / Next Step |
|--------|--------|--------------------|
| Cold Start / Warm Start P50, P95, P99 | **NOT TESTED** | Test device screen was locked during automated `am start -W` (`Status: timeout`); requires unlocked device + Jetpack Macrobenchmark on Android 13+ |
| Release-Signed APK RAM & Frame Time (60/90/120Hz) | **NOT TESTED** | `app-release-unsigned.apk` is intentionally unsigned pending owner's official Release Keystore; profile after signing |
| Battery Drain (24h real-world) | **NOT TESTED** | Requires multi-day physical device run as Default Home App |
| Multi-OEM Matrix (Samsung, Xiaomi, Pixel, Realme, Android 10–15) | **NOT TESTED** | Only OPPO CPH2083 (Android 9) was physically connected during this run |
