# Flow Launcher — Development Checklist

## Environment & Setup
- [x] Workspace inspection
- [x] JDK 17 + Android SDK (API 35) + ADB setup
- [x] Gradle Wrapper initialization
- [x] Git repository initialization

## Phase 1 — Core Launcher
- [x] AndroidManifest.xml with `ACTION_MAIN`, `CATEGORY_HOME`, `CATEGORY_DEFAULT`, package visibility
- [x] Core platform helpers: `LauncherApps` wrapper, `RoleManager.ROLE_HOME` default launcher helper, icon `LruCache`
- [x] Room Database (`AppCustomizationEntity`, `FavoriteAppEntity`, `FolderEntity`, `FolderAppEntity`, `WidgetSlotEntity`, `SearchHistoryEntity`, `UsageGoalEntity`)
- [x] Preferences DataStore (`LauncherSettings`)
- [x] Vietnamese & English string resources (`values/strings.xml`, `values-vi/strings.xml`)
- [x] Home Screen: minimalist one-handed layout, transparent wallpaper background, auto-contrast scrim/text, clock/date/battery/favorites/quick-access
- [x] Alphabet Navigation: vertical scrubber, left/right-handed placement, Vietnamese diacritic normalization, haptic feedback, real-time scroll, overlay bubble
- [x] Application Search: local instant search, Vietnamese diacritic-insensitive, acronym (`fb`, `yt`, `cai dat`), fuzzy matching, usage priority, optional history
- [x] Default Home App selection & Onboarding flow
- [x] Phase 1 Build & Unit Tests

## Phase 2 — Personalization
- [x] Original Design System & 5 Themes: Pure Black, Snow White, Graphite, Forest, Ocean + Material You / Dynamic Color
- [x] Icon Pack support (third-party `appfilter.xml` loader) + icon shape, size, text-only mode
- [x] App Context Menu (Open, App Info, Favorite/Unfavorite, Rename, Hide, Add to Folder, Uninstall via Android, App Shortcuts, Inline Notifications)
- [x] Quick Panels & Pop-up Folders
- [x] Gesture System (Swipe up/down/left/right, Double tap, Long press -> configurable actions + optional Accessibility Lock Screen)
- [x] Comprehensive Settings with search bar (15 categories)
- [x] Phase 2 Build & Unit Tests

## Phase 3 — Advanced Features
- [x] `NotificationListenerService` (`FlowNotificationListenerService`) — badges, grouped preview, open, dismiss, `RemoteInput` direct reply, hide sensitive content, zero logging/network
- [x] `AppWidgetHost` integration — picker, bind permission, configure, resize, remove, Widget Stacks with swipe switching
- [x] Built-in Widgets: Clock (Digital/Analog 12h/24h), Calendar (`CalendarContract` opt-in), Weather (Open-Meteo free API, manual city search, cache, offline fallback), Battery, Music (`MediaSession`)
- [x] Backup & Restore (JSON with schema version validation via Storage Access Framework, excluding sensitive data)
- [x] Phase 3 Build & Unit Tests

## Phase 4 — Production Quality
- [x] Digital Wellbeing (`UsageStatsManager` opt-in: daily usage, time goals, reminders, Focus Mode hiding distracting apps)
- [x] Performance optimization (LazyColumn stable keys, icon LruCache, IO dispatchers, optimized Vietnamese search < 100ms for 250+ apps)
- [x] Unit Tests + Lint
- [x] Documentation: `README.md`, `ARCHITECTURE.md`, `FEATURES.md`, `TEST_REPORT.md`, `CHANGELOG.md`, `PRIVACY.md`
- [x] Debug APK (19 MB) & Release APK (2.1 MB) build
- [x] Deploy & install on connected USB Android device via ADB (OPPO CPH2083, zero crashes)
