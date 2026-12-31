# Flow Launcher — v1.1.0 Upgrade & Production Checklist

| ID | Priority | Task | Affected Files | Status | Verification |
|----|----------|------|----------------|--------|--------------|
| T-01 | P0 | Separate Debug & Release Signing (no debug key on release; env / `keystore.properties` + AAB) | `app/build.gradle.kts`, `.gitignore` | **DONE** | `apksigner` confirmed release APK unsigned; `bundleRelease` built 5.0 MB AAB |
| T-02 | P0 | Enable Strict Android Lint Quality Gate (`abortOnError = true`, `checkReleaseBuilds = true`) | `app/build.gradle.kts`, `app/lint.xml`, `SettingsScreen.kt`, `WallpaperContrastHelper.kt` | **DONE** | `./gradlew lint` PASSED with 0 errors |
| T-03 | P0 | Remove destructive Room migration; add `MIGRATION_1_2` + `exportSchema = true` | `FlowDatabase.kt`, `Entities.kt`, `FlowDaos.kt`, `app/schemas/.../2.json` | **DONE** | Verified real `v1.0.0 → v1.1.0` upgrade on OPPO CPH2083 with 0 crashes |
| T-04 | P0 | Safe transactional Backup & Restore (1.5 MB stream cap, preview, Replace/Merge, rollback) | `BackupRestoreManager.kt`, `LauncherViewModel.kt`, `MainActivity.kt` | **DONE** | Unit tests for malformed JSON, bad schema, oversized payload PASSED |
| T-05 | P0 | Unified Focus Mode across Home, All Apps, Search, Suggestions, Recents, Folders + confirm dialog | `LauncherViewModel.kt`, `SearchScreen.kt`, `RecentsDeckScreen.kt`, `MainActivity.kt` | **DONE** | Compiled, linted, verified in ViewModel pipeline |
| T-06 | P0 | Work-Profile-safe App Launching (`LaunchResult`) + atomic SQLite launch counters | `AppRepository.kt`, `FlowDaos.kt` | **DONE** | Never crosses Work → Personal profile; atomic SQL counter |
| T-07 | P0 | Default-on Notification & OTP privacy, lockscreen redaction, Work profile keys, instant wipe | `FlowNotificationListenerService.kt`, `LauncherSettings.kt` | **DONE** | `NotificationPrivacyFilter` unit test PASSED |
| T-08 | P0 | Process-death-safe Widget lifecycle (`SavedStateHandle` for widgetId & stackId) | `LauncherViewModel.kt`, `MainActivity.kt` | **DONE** | `SavedStateHandle` persisted; orphaned widget IDs freed |
| T-09 | P1 | Hardened Weather networking (`try/finally`, `Mutex` dedupe, debounced search, bounds check) | `BuiltInWidgetsRepository.kt`, `LauncherViewModel.kt` | **DONE** | Coordinate validation unit test PASSED |
| T-10 | P1 | Digital Wellbeing TTL cache (5 min) + day/timezone rollover | `WellbeingRepository.kt` | **DONE** | Compiled & linted |
| T-11 | P1 | Smart Home Screen (on-device time-bucket habit suggestions) | `Entities.kt`, `FlowDaos.kt`, `AppRepository.kt`, `LauncherViewModel.kt` | **DONE** | Compiled & upgraded on device |
| T-12 | P1 | Smart Icon Engine (`GLASS`, `MONOCHROME`, `OUTLINE`, `MATERIAL_YOU`) + `onTrimMemory` | `AppIconCache.kt`, `FlowLauncherApp.kt`, `SettingsScreen.kt` | **DONE** | Cache key includes style/accent; `TRIM_MEMORY_UI_HIDDEN` |
| T-13 | P1 | Focus Profiles (`STUDY`, `WORK`, `LEISURE`, `SLEEP`) + Theme Studio custom colors | `LauncherSettings.kt`, `FlowTheme.kt`, `SettingsScreen.kt` | **DONE** | Compiled & linted |
| T-14 | P1 | Universal Search 2.0 (Quick Calculator + Settings Quick Jump + zero-alloc Vietnamese search) | `QuickCalculator.kt`, `VietnameseTextUtils.kt`, `SearchScreen.kt` | **DONE** | 500-app Vietnamese search < 100 ms & Calculator unit tests PASSED |
| T-15 | P1 | Recents Deck 2.0 (Pinning + Focus Mode + honest history-only copy) | `RecentsDeckScreen.kt`, `AppRepository.kt`, `Entities.kt` | **DONE** | Compiled & linted |
| T-16 | P1 | GitHub Actions CI/CD, Issue Templates, Security/Performance/Test/Audit Docs | `.github/workflows/android-ci.yml`, `*.md` | **DONE** | All docs synced with real measured results; device serial redacted |
| T-17 | P2 | Official Release Keystore, License choice & GitHub Release | Owner decision | **PARTIAL** | v1.1.2 signed with v1.0.0-compatible key; License pending owner confirmation |
| T-18 | P0 | v1.1.2: Separate Flow Recent History vs Android System Recents + `preferSystemRecents` | `RecentsDeckScreen.kt`, `LauncherViewModel.kt`, `LauncherSettings.kt` | **DONE** | Build + 21/21 tests + strict Lint PASSED |
| T-19 | P0 | v1.1.2: Dedicated `OPEN_SYSTEM_RECENTS` / `OPEN_FLOW_RECENTS` gestures + `SystemActionResult` (no Accessibility loop) | `FlowAccessibilityService.kt`, `LauncherViewModel.kt`, `SettingsScreen.kt` | **DONE** | Build + unit tests PASSED |
| T-20 | P0 | v1.1.2: Navigation State Manager (`externalAppLaunched`, `launchedFromVault`, `awaitingActivityResult`) | `LauncherViewModel.kt`, `MainActivity.kt` | **DONE** | Build + OPPO upgrade verified |
| T-21 | P0 | v1.1.2: Stealth Vault opt-in system notification dismissal + "Buộc dừng trong cài đặt Android" + System Recents | `StealthVaultDialog.kt`, `FlowNotificationListenerService.kt`, `AppRepository.kt` | **DONE** | Default-off opt-in unit test PASSED |
| T-22 | P1 | v1.1.2: Atomic SQL `dismissRecentApp` / `clearAllRecentApps` + Pinned Recents + Search auto-open filter fix + App List snapshot protection | `FlowDaos.kt`, `AppRepository.kt`, `LauncherViewModel.kt` | **DONE** | Build + 21/21 tests PASSED |
| T-23 | P1 | v1.1.2: Physical P50s device verification via ADB | Physical P50s | **NOT TESTED** | Device not attached via USB during this cycle (OPPO CPH2083 verified) |
