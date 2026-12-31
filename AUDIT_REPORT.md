# Flow Launcher — v1.0.0 Baseline Audit Report

**Audit Date**: 2026-12-31  
**Baseline Commit**: `046d949` (`main`)  
**Baseline Release**: `v1.0.0`  
**Verification Tooling**: JDK 17.0.21.1, Gradle 8.11.1, AGP 8.7.3, `apksigner` (build-tools 35.0.0), Android 9 physical test device (OPPO CPH2083, serial redacted)

---

## Confirmed Findings by Priority

### P0 — Critical / Release Blockers

| ID | Area | Confirmed Issue in v1.0.0 | Target Fix in v1.1.0 |
|----|------|---------------------------|----------------------|
| **P0-1** | Release Signing (`app/build.gradle.kts`) | `release` build type uses `signingConfigs.getByName("debug")`. Confirmed via `apksigner verify`: `CN=Android Debug`. | Separate debug/release signing. Load release keystore from `keystore.properties` or env vars (`FLOW_KEYSTORE_*`); otherwise emit unsigned release APK/AAB. Document v1.0.0 → v1.1.0 migration warning (backup JSON → uninstall debug-signed v1.0.0 → install officially signed v1.1.0). |
| **P0-2** | Lint Quality Gate (`app/build.gradle.kts`) | `lint { abortOnError = false; checkReleaseBuilds = false }` allows builds to pass with lint errors. | Enable `abortOnError = true`, `checkReleaseBuilds = true`, fix all real errors, add structured `app/lint.xml` without abusive `@SuppressLint`. |
| **P0-3** | Room Database (`FlowDatabase.kt`) | `.fallbackToDestructiveMigration()` and `exportSchema = false` risk wiping user favorites/folders/widgets on schema upgrades. | Remove destructive migration, enable `exportSchema = true` with KSP `room.schemaLocation`, implement explicit `MIGRATION_1_2`, commit schema JSONs, add migration verification tests. |
| **P0-4** | Backup & Restore (`BackupRestoreManager.kt`) | Reads entire file via `readText()` before checking 2 MB limit; multi-table Room clear+insert lacks `withTransaction`; no rollback on failure; `usageGoals` not cleared/replaced consistently; lacks setting clamping & Merge/Replace modes. | Stream-bounded reader (2 MB hard cap during read), strict schema/range/record-count validation, atomic `db.withTransaction`, snapshot rollback for Room + DataStore, preview before restore, Merge vs Replace, auto-safety backup. |
| **P0-5** | Focus Mode Consistency (`LauncherViewModel.kt`, `RecentsDeckScreen.kt`) | Search uses unfiltered `core.apps`, Recents Deck does not filter distracting apps, Folders do not honor Focus Mode, no confirmation flow to temporarily open distracting apps. | Unified filtered app source across Home, All Apps, Search, Suggestions, Recents, Folders; distinct Hide vs Focus Mode; confirmation dialog to open distracting apps; Focus Profiles (Study / Work / Leisure / Sleep). |
| **P0-6** | App Launching (`AppRepository.kt`) | Nullable `launcherApps?.startMainActivity(...)` returns `true` even if `launcherApps == null`; package fallback risks launching Personal Profile instead of Work Profile; read-modify-write launchCount race condition. | Explicit `LaunchResult` sealed type; check `launcherApps != null`; never fallback across user profiles; handle `SecurityException` & `ActivityNotFoundException`; atomic SQL `incrementLaunchCount`; never increment on failed launch. |
| **P0-7** | Notification Privacy (`FlowNotificationListenerService.kt`, `LauncherSettings.kt`) | `hideSensitiveNotificationContent` defaults to `false`; no lock-screen (`KeyguardManager`) check; no OTP/verification code redaction; Work Profile notifications merged by `packageName` alone; media/notification state not cleared on permission revoke. | Default `hideSensitiveNotificationContent = true`; check `KeyguardManager.isDeviceLocked`; redact OTP/6-digit verification codes; key notifications by `packageName#userSerial`; clear state immediately when access is revoked; handle `PendingIntent.CanceledException`. |
| **P0-8** | Widget Lifecycle (`MainActivity.kt`, `LauncherViewModel.kt`, `WidgetHostManager.kt`) | `pendingWidgetId` / `pendingWidgetProvider` stored in plain `MainActivity` fields (lost on process death / config change); `stackId` not preserved; missing provider fallback. | Persist `pendingWidgetId` & `pendingStackId` in `SavedStateHandle`; clean up allocated widget IDs on cancel/error; validate dimensions; graceful fallback UI for uninstalled widget providers. |

### P1 — High Priority

| ID | Area | Confirmed Issue in v1.0.0 | Target Fix in v1.1.0 |
|----|------|---------------------------|----------------------|
| **P1-1** | Weather & Network (`BuiltInWidgetsRepository.kt`) | `HttpURLConnection` not closed in `try/finally`; no in-flight deduplication; no coordinate bounds validation; no city search debounce/cancellation; no explicit loading/error/attribution state. | `try/finally` disconnect, in-flight mutex/dedupe, coordinate validation, debounced cancellable city search, explicit `WeatherUiState` (loading/offline/error/lastUpdated), Open-Meteo attribution. |
| **P1-2** | Digital Wellbeing (`WellbeingRepository.kt`) | Usage stats refreshed only on Settings visit; stale data used for launch reminders; no TTL cache or day-rollover check. | TTL-cached refresh (5 min) + automatic day/timezone rollover check + weekly summary support. |
| **P1-3** | Localization (`values/strings.xml`, `values-vi/strings.xml`) | Mixed hard-coded strings in several screens; missing plurals. | Move shared UI strings & plurals to XML resources and keep Vietnamese/English consistent across onboarding, settings, dialogs, and errors. |

### P2 — Product & Performance Upgrades (v1.1.0)

- **Smart Home Screen**: Local time-of-day habit tracking (Morning / Work / Evening / Night) + Smart App Suggestions.
- **Smart Icon Engine**: 4 built-in styles (`MONOCHROME`, `OUTLINE`, `GLASS`, `MATERIAL_YOU`) + byte-bounded `LruCache` + `onTrimMemory` handling + Work Profile badge.
- **Advanced Focus Profiles**: Study, Work, Leisure, Sleep modes with per-profile theme & distracting app rules.
- **Theme Studio**: Custom theme builder with live preview, save/duplicate, JSON export/import, and reset.
- **Universal Search 2.0**: Instant local search across Apps, App Shortcuts, Settings, Quick Calculator (`25*4+10`), and opt-in Contacts.
- **CI/CD & Repo Quality**: GitHub Actions pipeline (`.github/workflows/android-ci.yml`), `SECURITY.md`, `ROADMAP.md`, `PERFORMANCE_REPORT.md`, issue templates, redacted device serials.

---

## v1.1.2 Audit Addendum — Task Management, Stealth Vault & Lifecycle

**Audit Date**: 2027-01-01  
**Target Release**: `v1.1.2` (`versionCode = 4`)  
**Verification Device**: OPPO CPH2083 (Android 9 / API 28, serial redacted). **Physical P50s**: `NOT TESTED` (not connected via USB).

| ID | Area | Confirmed Finding in v1.1.1 | Resolution in v1.1.2 |
|----|------|-----------------------------|----------------------|
| **P0-9** | Recents Deck (`RecentsDeckScreen.kt`, `AppRepository.kt`) | `dismissRecentApp()` and `clearAllRecentApps()` only mutated Room `lastLaunchedAt`, misleading users into believing Android background tasks were closed. | Separated **Flow Recent History** from **Android System Recents**; renamed actions to *"Xóa khỏi lịch sử"* / *"Xóa toàn bộ lịch sử"*; promoted **"Đa nhiệm hệ thống"** button; added `preferSystemRecents` setting. |
| **P0-10** | System Recents Integration (`FlowAccessibilityService.kt`, `LauncherSettings.kt`) | `GLOBAL_ACTION_RECENTS` lacked dedicated gesture actions and error/fallback handling when Accessibility Service is disconnected or OEM-killed. | Added `GestureAction.OPEN_SYSTEM_RECENTS` and `GestureAction.OPEN_FLOW_RECENTS`, `SystemActionResult` (`SUCCESS` / `SERVICE_NOT_CONNECTED` / `ACTION_REJECTED`), session-throttled Accessibility prompt, and system nav fallback message. |
| **P0-11** | Stealth Vault & Force Stop (`StealthVaultDialog.kt`, `FlowNotificationListenerService.kt`, `AppRepository.kt`) | Opening/closing Vault could not terminate external apps; hidden app notifications were cancelled in the Android shade unconditionally; `openAppInfo` lacked `ACTION_APPLICATION_DETAILS_SETTINGS` fallback. | Added explicit *"Buộc dừng trong cài đặt Android"* (using `LauncherApps.startAppDetailsActivity` → personal-profile `ACTION_APPLICATION_DETAILS_SETTINGS` fallback) and *"Mở đa nhiệm Android"*; defaulted `autoDismissHiddenSystemNotifications = false` (opt-in only); Vault resets navigation to Home on successful launch. |
| **P0-12** | Activity Lifecycle & Navigation (`MainActivity.kt`, `LauncherViewModel.kt`) | `onResume()` did not distinguish returning from an external app vs returning from Settings/SAF/Widget config; redundant `preloadBatch()` ran on resume. | Added Navigation State Manager (`externalAppLaunched`, `launchedFromVault`, `awaitingActivityResult`, `returnToPreviousScreenAfterApp`), preserved Settings/SAF/Widget flows, and removed redundant resume icon preloading. |
| **P1-4** | Pinned Recents (`FlowDaos.kt`, `AppRepository.kt`) | Swiping a pinned card only reset `lastLaunchedAt = 0`, leaving pinned cards stuck in Recents; `clearAll` was non-atomic. | Added atomic SQL `clearLastLaunchedAt` and `clearAllLastLaunchedAt`, clean unpin-on-swipe, and Clear History dialog (*Giữ thẻ đã ghim* vs *Xóa tất cả kể cả thẻ ghim*). |
| **P1-5** | Hidden Apps & Search Auto-Open (`LauncherViewModel.kt`, `AppRepository.kt`) | `updateSearchQuery` auto-open path read unfiltered `allApps` instead of `visibleApps`; `refreshInstalledApps()` lacked snapshot preservation and loading indicator. | Unified Search and auto-open on `visibleApps` (`includeHidden = false`); preserved last valid snapshot on `LauncherApps` error; added `isLoadingApps` and manual *"Làm mới danh sách ứng dụng"* in Settings. |

### Honest Android OS Limitations (Confirmed)
- Third-party Android launchers **cannot** force-stop other apps or close other apps' OS tasks programmatically without root or restricted hidden APIs.
- Flow Launcher strictly distinguishes four separate states: **Removed from Flow History**, **Removed from Android Recents**, **Background process still exists**, and **Force stopped by user** (manually in Android App Info).

