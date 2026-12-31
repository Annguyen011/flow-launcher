# Changelog

## [1.1.0] - 2026-12-31

> **Important Upgrade Notice (Signing Migration from v1.0.0)**  
> `v1.0.0` was signed with the local Android Debug certificate. Starting with `v1.1.0`, Release builds no longer use the debug keystore. When installing an officially signed `v1.1.0` Release APK over `v1.0.0`, Android will reject an in-place signature mismatch:
> 1. Open **Flow Launcher v1.0.0 → Settings → Backup & Restore → Export JSON Backup**.
> 2. Uninstall `v1.0.0`.
> 3. Install signed `v1.1.0` Release APK.
> 4. Import your JSON backup (with preview & Merge/Replace support).

### Fixed (P0 Stability & Security)
- **Release Signing Separation**: Removed debug signing from `release` build type in `app/build.gradle.kts`; loads release keystore from `FLOW_KEYSTORE_*` environment variables or untracked `keystore.properties` (builds unsigned release APK & AAB otherwise).
- **Strict Android Lint Quality Gate**: Enabled `abortOnError = true` and `checkReleaseBuilds = true` with `app/lint.xml`; resolved all production Lint errors (`[ResourceType]` wallpaper bitmap handling, `[NewApi]` `@RequiresApi(O_MR1)`).
- **Non-Destructive Room Database Migrations**: Removed `fallbackToDestructiveMigration()`, enabled `exportSchema = true` (`app/schemas/.../2.json`), and implemented `MIGRATION_1_2` preserving all user data across upgrades.
- **Transactional Backup & Restore**: Added 1.5 MB stream-bounded UTF-8 reader, JSON schema & record cap validation, backup preview dialog, **Replace / Merge** modes, automatic pre-restore safety backup, cross-device user serial remapping, and atomic Room transaction + DataStore rollback.
- **Unified Focus Mode**: Applied Focus Mode filtering consistently across Home, All Apps, Search, Smart Suggestions, Recents Deck, and Folders, with an explicit confirmation dialog to open a distracting app when needed.
- **Work-Profile-Safe App Launching**: Added typed `LaunchResult`, prevented Work Profile → Personal Profile fallback, handled `SecurityException` / disabled / uninstalled activities, and switched launch counters to atomic SQLite increments only on successful launches.
- **Notification & OTP Privacy (Default-On)**: Defaulted `hideSensitiveNotificationContent = true`, added OTP/2FA redaction (`NotificationPrivacyFilter`), lock-screen redaction (`KeyguardManager.isDeviceLocked`), Work/Personal profile key separation, instant state wipe on listener disconnect, and `PendingIntent.CanceledException` handling.
- **Process-Death-Safe Widget Lifecycle**: Persisted pending `appWidgetId` and `stackId` in `SavedStateHandle`, cleaning up orphaned widget IDs on cancel/error.

### Fixed (P1 Reliability & Performance)
- **Weather & Networking**: Added `try/finally` `disconnect()`, `Mutex` in-flight deduplication, debounced city search, coordinate bounds validation, loading/offline/error states, and Open-Meteo attribution.
- **Digital Wellbeing**: Added 5-minute TTL cache and day/timezone rollover refresh in `WellbeingRepository`.
- **Search Performance**: Rewrote `VietnameseTextUtils.normalize()` and prefix matching to eliminate `Normalizer` and `Regex.split` allocations (< 100 ms for 500 Vietnamese+English apps).

### Added (v1.1.0 Features & DevOps)
- **Smart Home Screen (On-Device)**: Time-bucket habit tracking (`app_time_habits`) suggesting contextually relevant apps by time of day, 100% offline.
- **Smart Icon Engine**: Uniform icon styles (**Original**, **Glass**, **Monochrome**, **Outline**, **Material You**) with cache key isolation and `onTrimMemory` support.
- **Focus Profiles**: **Study**, **Work**, **Leisure**, and **Sleep** modes with automatic theme adaptation.
- **Theme Studio**: Custom theme color configuration alongside 5 curated themes (**Lucian Lab**, **Pure AMOLED**, **Nordic Frost**, **Tokyo Night**, **Snow White**).
- **Universal Search 2.0**: Added pure-Kotlin **Quick Calculator** and **Settings Quick Jump** directly in Search.
- **Recents Deck 2.0**: Added app pinning (`pinned_recents`), Focus Mode filtering, and honest *Recent App History* copy.
- **CI/CD & Documentation**: Added `.github/workflows/android-ci.yml`, GitHub Issue Templates, `AUDIT_REPORT.md`, `SECURITY.md`, `ROADMAP.md`, `PERFORMANCE_REPORT.md`, and expanded unit test suite to 14 tests.

---

## [1.0.0] - 2026-12-31

### Added
- Complete Android Home Launcher (`com.flow.launcher`) using Kotlin, Jetpack Compose, Material 3, Hilt, Room, and DataStore.
- One-handed minimalist Home Screen with live wallpaper contrast adaptation, Digital/Analog Clock, Date, Battery, Calendar, Weather (Open-Meteo), Music (`MediaSession`), and swipeable `AppWidgetHost` Widget Stacks.
- Left/right-handed Alphabet Navigation scrubber with Vietnamese diacritic grouping and haptic feedback.
- Instant offline search with Vietnamese diacritic normalization, acronyms (`fb`, `yt`, `cai dat`), fuzzy matching, and frequency ranking.
- Curated themes, custom wallpapers, and third-party Icon Pack support.
- App Context Menu with App Shortcuts, Folders, Rename, Hide, and inline Notification Direct Reply (`RemoteInput`).
- Configurable Gesture Manager and optional Lock Screen Accessibility Service.
- Digital Wellbeing (`UsageStatsManager` daily stats, time goals, Focus Mode).
- JSON Backup & Restore via Storage Access Framework.
- Vietnamese & English localization and Onboarding.
