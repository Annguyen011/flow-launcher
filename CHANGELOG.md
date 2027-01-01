# Changelog

## [1.2.8] - 2027-01-01

### Performance — Butter-Smooth Transitions & Zero-Jank Frame Pacing
- **Warm Mounted Home Screen + Hoisted Single Wallpaper**: Hoisted `ThemeWallpaperArtwork` once at the root layer (eliminating duplicate GPU overdraw) and kept `HomeScreen` mounted underneath overlays with GPU-only `graphicsLayer` fade/scale transitions — returning to Home is now instant (0ms re-inflation, zero BroadcastReceiver or avatar disk reload).
- **Zero-Contention App List Entry & RenderThread Prefetch**: Deferred missing-only icon pre-warming by 220ms after App List entry and enabled `LinearLayoutManager.isItemPrefetchEnabled = true` (`initialPrefetchItemCount = 12`) + expanded ViewHolder pool (36/40) for locked 60/90/120Hz scrolling.
- **Reduced Recomposition & Wakeups**: Added `.distinctUntilChanged()` on `uiState` and skipped the 650ms OEM UsageEvents follow-up when Usage Access is off.

---

## [1.2.7] - 2027-01-01

### Fixed & Improved — High-Legibility Weather & Accurate Dynamic Battery
- **Accurate Real-Time Battery % & Proportional Icon**: Fixed a bug where non-battery broadcasts (`ACTION_POWER_SAVE_MODE_CHANGED`) could reset battery to `100%`; switched to reading Android `BatteryManager.BATTERY_PROPERTY_CAPACITY` + refreshing on every `onResume()`; replaced the static always-full battery icon with a custom proportional `DynamicBatteryIcon` whose fill bar and color accurately match `0%–100%` (green when charging, amber ≤ 30%, red ≤ 15%).
- **Clear Weather Glance Pill (Sun / Rain / Temp)**: Replaced tiny low-contrast gray cloud text with a crisp high-contrast `WeatherGlancePill` featuring custom color-coded Sun, Partly Cloudy, Rain, Thunderstorm, Fog, and Snow vector icons, bold temperature (`°C`), clear Vietnamese/English labels (*Nắng đẹp, Mưa phùn, Có mưa, Mưa rào, Mưa dông*), daily high/low range (`↑ ↓`), and 1-tap refresh.

---

## [1.2.6] - 2027-01-01

### Added — Visual "What's New" Update Preview Carousel
- **Visual-First Update Dialog (`UpdateVisualDialog.kt`)**: Replaced text-heavy changelog paragraphs with a sleek swipeable `HorizontalPager` visual preview carousel showing real GitHub Release preview images (`.png`/`.jpg`/`.webp` assets or markdown images) or bespoke vector UI mockup cards with ultra-short 1-line headlines and animated page dots.

---

## [1.2.5] - 2027-01-01

### Improved — Automatic Post-Install Update APK Cleanup
- **Zero Leftover Storage (`AppUpdateRepository.cleanupDownloadedUpdates`)**: Automatically deletes downloaded update APK files from `cacheDir/updates/` on first launch after installing an update (and immediately if an update download/install is canceled), keeping device storage completely clean.

---

## [1.2.4] - 2027-01-01

### Fixed — Eliminate Stale "Open App" & Media Icons on Home Screen
- **Clean Multi Pill Without Stale Icons**: Removed misleading mini recent-app icons from the top-left **Multi (`Đa nhiệm`)** pill so closed apps never remain visually stuck as "running" on the Home Screen. 1-tap opens real Android System Recents; long-press opens Flow Open History.
- **Immediate Media Session Cleanup**: Added `onSessionDestroyed()` handling and filtered out `STATE_STOPPED` / `STATE_NONE` / `STATE_ERROR` controllers in `FlowNotificationListenerService`, plus forced live media/notification refresh on `onResume()` so closed music/video apps vanish immediately from Home.
- **Zero-Permission System Recents Return Cleanup**: Tracked `openedSystemRecents` directly when launching Android System Recents via Flow so non-pinned Flow history clears automatically upon returning to Home even without Usage Access.

---

## [1.2.3] - 2027-01-01

### Added — In-App Version Check & Auto-Update (GitHub Releases)
- **Built-in Updater (`AppUpdateRepository`)**: Added **"Kiểm tra & Cập nhật tự động"** directly in *Settings → App Updates*, plus optional quiet 24-hour auto-check (`autoCheckUpdates = true`).
- **SHA-256 & Signing Verification**: Streams official signed APK releases directly from `github.com/Annguyen011/flow-launcher/releases/latest` with live download progress (`%` & MB), verifies the downloaded file against `SHA256SUMS.txt`, checks signing certificate compatibility against the installed app, and launches Android's native installer via `FileProvider` (auto-resuming after one-time `Install Unknown Apps` approval).

---

## [1.2.2] - 2027-01-01

### Fixed — Root-Cause UX Fix for Closing Real Android Tasks
- **Real Android System Recents by Default (`preferSystemRecents = true`, `clearRecentsOnSystemOverviewReturn = true`)**: Tapping the **Multi** pill or swiping up on Home now defaults to opening **Android's real System Recents** via `GLOBAL_ACTION_RECENTS` (including a one-time migration for existing installs), so swiping apps away truly closes tasks in Android instead of only clearing Flow's local history.
- **1-Tap Guided Accessibility Setup Dialog**: If Flow Accessibility is not enabled yet when opening Multi, Flow shows a clear 1-tap setup dialog (*"Bật ngay (1 lần)"* → opens Accessibility Settings) plus a secondary *"Xem lịch sử Flow"* option (long-pressing the Multi pill on Home also opens Flow History directly).
- **Direct ⏻ Force Stop Shortcut on Every History Card**: Replaced the generic info icon on Flow History cards with a red **⏻ (`PowerSettingsNew`)** shortcut directly to Android's App Info / Force Stop screen, plus a clear one-time reminder that Flow History dismissal does not terminate OS tasks.

---

## [1.2.1] - 2027-01-01

### Improved — Transsion / itelOS (itel P50 / P55) & Android 13–14 Recents Sync
- **Boot-Time Cutoff Pruning**: Automatically removes stale pre-reboot recent apps using `SystemClock.elapsedRealtime()` (zero extra permissions).
- **Dynamic OEM / Transsion Launcher Filtering**: Dynamically excludes all `CATEGORY_HOME` and Transsion/itelOS stock launcher packages (`com.transsion.hilauncher`, `com.transsion.XOSLauncher`, `com.itel.launcher`, `com.android.systemui`) from polluting the Multi pill.
- **Double-Pass Buffer Sync (0ms + 650ms)**: Runs an immediate + 650ms follow-up sync on `onResume()` to catch delayed `UsageStatsManager` buffer flushes on itelOS / Android 13–14.
- **Direct System Recents Return Detection + 1-Tap Controls**: Detects when returning directly from Android/itelOS System Recents Overview; adds 1-tap **"Tự dọn sau Đa nhiệm máy"** (`clearRecentsOnSystemOverviewReturn`, preserving pinned apps & active MediaSession) and **"Ưu tiên Đa nhiệm máy"** (`preferSystemRecents`) chips directly inside Recents Deck.

---

## [1.2.0] - 2027-01-01

### Security & Official Release Signing
- **Official Release Signing Key (`Annguyen011`)**: Transitioned from the temporary `Android Debug` certificate to a dedicated 4096-bit RSA production Release Keystore (`CN=Annguyen011, OU=Flow Launcher, O=Copyright Annguyen011, L=Ho Chi Minh City, ST=Vietnam, C=VN`), verified with APK Signature Scheme v2/v3 and Play-ready AAB signing.
- **Upgrade Notice (from `v1.0.0` – `v1.1.3`)**: Because Android enforces matching signing certificates for in-place updates, users upgrading from `v1.0.0`–`v1.1.3` should **Export JSON Backup** in *Settings → Backup & Restore*, uninstall the previous debug-signed build, install `v1.2.0`, and **Import JSON** to restore all settings. All future updates (`v1.2.0+`) will upgrade in-place seamlessly.

---

## [1.1.3] - 2027-01-01

### Added & Improved
- **Airy Edge-to-Edge Top Control Bar**: Moved the Multi (Recents) pill to the top-left row and removed the 44dp left vertical rail so the Clock and app list sit cleanly flush to the left (`12dp`). Aligned the Quick Theme (`🎨`), 6-dot Card Reorder (`⋮⋮`), and Focus buttons flush to the right edge (`12dp`), outside the A–Z scrubber padding.
- **Drag-to-Reorder Home Cards & Favorites**: Tap the 6-dot button (`⋮⋮`) or long-press the Clock to drag and reorder Home sections (`Clock`, `Smart Suggestions`, `Widgets`, `Folders`, `Favorites`, `Recent Apps`) and individual favorite apps directly on the Home screen with haptic feedback and instant persistence (`homeCardOrder`).
- **Custom Profile Avatar & Quick Theme Sheet**: Tap the circular Avatar on the top-left (or `🎨` on the top-right) to pick any personal photo from the gallery (center-cropped to a lightweight local `256×256` JPEG with zero storage permissions) and switch between 6 curated themes (*Lucian Lab, Snow White, Warm Paper, Nordic, Tokyo Night, AMOLED*) in one tap.
- **Android System Recents Sync**: Automatically syncs the Multi pill and Recents Deck on every `onResume()` using `ApplicationInfo.FLAG_STOPPED` (auto-pruning force-stopped apps without extra permissions) and `UsageStatsManager.queryEvents()` (syncing apps opened outside Flow when Usage Access is granted), plus a live sync status banner inside Recents Deck.
- **Brighter, Calmer Visual Polish**: Softened the atmospheric wallpaper scrim for cleaner brightness and comfortable daily readability.

---

## [1.1.2] - 2027-01-01

### Fixed (P0 — Stability, Recents, Stealth Vault & Lifecycle)
- **Recents Deck Honest Separation**: Clearly separated **Flow Recent History** from **Android System Recents**; renamed actions to *"Xóa khỏi lịch sử"* and *"Xóa toàn bộ lịch sử"*; promoted **"Đa nhiệm hệ thống"** as primary action; added `preferSystemRecents` setting.
- **Real Android System Recents Gestures**: Added dedicated `GestureAction.OPEN_SYSTEM_RECENTS` and `GestureAction.OPEN_FLOW_RECENTS` with `SystemActionResult` (`SUCCESS`, `SERVICE_NOT_CONNECTED`, `ACTION_REJECTED`), preventing repeated Accessibility Settings loops and providing navigation-bar fallback guidance.
- **Activity Lifecycle & Home Navigation State Manager**: Tracked `externalAppLaunched`, `launchedFromVault`, and `awaitingActivityResult` in `LauncherViewModel` + `MainActivity.onResume()` so returning from external apps (and Stealth Vault) reliably lands on Home without breaking Settings permission/widget/SAF result flows. Added optional `returnToPreviousScreenAfterApp` toggle.
- **Stealth Vault Lifecycle & Opt-in Notification Dismissal**: Made system status-bar notification dismissal for hidden apps strictly **opt-in** (`autoDismissHiddenSystemNotifications = false` by default — default only hides previews inside Flow). Added *"Buộc dừng trong cài đặt Android"* and *"Mở đa nhiệm Android"* directly inside Stealth Vault; only dismisses Vault when app launch succeeds.
- **Force Stop / App Info Fallback**: `AppRepository.openAppInfo()` now falls back to `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` (personal profile only) if `LauncherApps.startAppDetailsActivity()` is unavailable, reporting failure clearly without ever falsely claiming an app was force-stopped.

### Fixed (P1 — Pinned Recents, Search, Snapshot Safety & Performance)
- **Atomic Pinned Recents & History**: Replaced read-modify-write `dismissRecentApp` / `clearAllRecentApps` with atomic SQL queries (`clearLastLaunchedAt`, `clearAllLastLaunchedAt`); swiping a pinned card now handles unpinning cleanly, and Clear History lets users choose between keeping or clearing pinned cards.
- **Search Auto-Open Leak**: Fixed `updateSearchQuery()` auto-open to strictly use Focus & Hidden-filtered `visibleApps` instead of `allApps`.
- **App List Snapshot Protection & Manual Refresh**: Preserved previous valid app list if `LauncherApps` transiently returns empty, exposed `isLoadingApps`, and added **"Làm mới danh sách ứng dụng"** in Settings.
- **Performance**: Removed redundant `iconCache.preloadBatch()` during `refreshEnvironmentState()`.

---

## [1.1.1] - 2026-12-31

### Added
- **65+ Bundled Lawnicons (Apache 2.0)**: Hand-crafted monochrome vector icons mapped across 241+ popular Android, Vietnamese (`Zalo`, `Momo`, `Shopee`, `Grab`), and OEM packages, plus signature per-theme icon artistry.
- **Stealth Hidden Apps Vault (Két Ứng Dụng Ẩn)**: Secret 7-tap entry on the Settings version footer, salted SHA-256 PIN (4–6 digits, excluded from backups), auto-lock on `ON_PAUSE`/Home, zero-trace launching, auto-silenced notifications (with Notification Access), and 1-tap official Android Permissions/Force Stop shortcut.
- **Left Quick Recents Rail & Layered Stacked Recents Deck**: 1-tap vertical glass rail on the opposite edge of A–Z scrubber opening GPU-accelerated layered cards with sideways swipe-to-dismiss.
- **Live Now Playing Media Card**: Real 96×96 album artwork thumbnail, animated 3-bar equalizer, progress bar, instant `MediaSessionManager.OnActiveSessionsChangedListener`, and tap-to-open media app.
- **Icon-First Minimalist Home & Subtle Copyright Signature**: Pure-icon bottom glass dock, icon-only Smart Home strip & Focus Mode pill, optional `© Annguyen011 · Flow` signature on Home (toggleable in Settings), and clickable GitHub attribution in Settings.
- **OPPO & itel P55s (90Hz) OEM Optimizer**: `OemCompatibilityHelper` with 90Hz/120Hz display mode selection, notch/punch-hole cutout support, `RGB_565` downsampled wallpaper cache, and 1-tap OEM battery stability guide.

### Fixed & Optimized
- **Zero-Recomposition App List Scrolling & Wake-from-Idle Stutter**: Eliminated Compose state writes during `RecyclerView` scroll, kept icon cache warm across `UI_HIDDEN`/`BACKGROUND`, moved `onResume` IPC to `Dispatchers.IO`, and added selective per-package icon eviction.
- **8 Deep Audit Fixes**: Resumed-only `Dispatchers.IO` telemetry strip, dynamic time-bucket Smart Home habits, Android 14/15 `RECEIVER_NOT_EXPORTED`, `HorizontalPager` widget keys & missing-provider fallback, `showClockSeconds`, accurate light/dark status bar contrast for Custom Themes & Focus Profiles, and Vietnamese Onboarding localization.
- **Release Signing & Lean Packaging (2.4 MB Signed APK)**: Removed unused `navigation-compose`, stripped unused locale packs (`vi`/`en` only) & debug metadata, enabled APK Signature Scheme v2 + v3 matching `v1.0.0` SHA-256 for seamless in-place updates, and automated signed builds in GitHub Actions.

---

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
