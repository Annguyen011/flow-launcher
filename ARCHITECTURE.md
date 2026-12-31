# Flow Launcher — Architecture (v1.1.0)

## Architectural Overview

Flow Launcher follows **Clean Architecture** and **MVVM** with **Unidirectional Data Flow (UDF)** using Kotlin Coroutines and `StateFlow`. Responsibilities are organized into layered packages inside `:app` to keep Gradle build times fast without unnecessary multi-module KSP/Hilt overhead:

```text
com.flow.launcher/
├── core/
│   ├── common/          # AppKey (ComponentName + UserSerial), VietnameseTextUtils (zero-alloc folding),
│   │                    # QuickCalculator (pure-Kotlin safe math evaluator)
│   ├── designsystem/    # 5 curated themes (Lucian Lab, Pure AMOLED, Nordic Frost, Tokyo Night,
│   │                    # Snow White) + Custom Theme Studio + Focus Profile theme overrides
│   ├── database/        # Room Database v2 (FlowDatabase, MIGRATION_1_2, exported schemas/,
│   │                    # Entities, atomic DAOs, Hilt module)
│   ├── preferences/     # DataStore Preferences (LauncherSettings + sanitized(), SettingsRepository)
│   └── platform/        # DefaultLauncherHelper, AppIconCache (Smart Icon Engine + onTrimMemory),
│                        # FlowAccessibilityService, WallpaperContrastHelper, LocaleHelper
├── data/
│   ├── apps/            # AppRepository (LauncherApps API, Work Profile isolation, LaunchResult,
│   │                    # atomic launch counters, time-bucket habits, pinned recents, folders)
│   ├── notifications/   # FlowNotificationListenerService (OTP/lockscreen redaction, profile-aware
│   │                    # keys, MediaSession cleanup), NotificationRepository
│   ├── widgets/         # WidgetHostManager (AppWidgetHost), BuiltInWidgetsRepository (try/finally
│   │                    # + Mutex dedupe + coordinate validation)
│   ├── settings/        # BackupRestoreManager (1.5MB bounded stream, preview, Replace/Merge,
│   │                    # auto-safety backup, transactional Room + DataStore rollback)
│   └── wellbeing/       # WellbeingRepository (UsageStatsManager + 5-min TTL + day/timezone rollover)
├── domain/
│   ├── model/           # Immutable domain models (AppItem, FolderModel, BackupPayload, etc.)
│   └── usecase/         # SearchAppsUseCase (offline Vietnamese/acronym/fuzzy ranking)
└── feature/
    ├── home/            # LauncherViewModel (SavedStateHandle widget lifecycle, unified Focus Mode),
    │                    # HomeScreen, AppRowItem, Smart Home time suggestions
    ├── applist/         # Native RecyclerView AppList, AlphabetScrubber, AlphabetBubbleOverlay
    ├── search/          # Universal Search 2.0 (Apps + Quick Calculator + Settings Quick Jump)
    ├── recents/         # Recents Deck 2.0 (Recent App History + Pinning + Focus Mode filtering)
    ├── folders/         # AppContextMenuSheet, FolderPopupSheet, QuickPanelSheet, WidgetPickerSheet
    ├── widgets/         # BuiltInWidgets (Clock, Analog, Calendar, Weather, Battery, Music, AppWidgetStack)
    ├── onboarding/      # Skippable OnboardingScreen
    └── settings/        # Visual Settings 2.0 (Theme Studio, Smart Icon Style, Focus Profiles, Backup Preview)
```

## Key Technical Decisions (v1.1.0)

1. **Non-Destructive Room Migrations (`FlowDatabase` v1 → v2)**:
   - Removed `fallbackToDestructiveMigration()` in production.
   - Enabled `exportSchema = true` with KSP `room.schemaLocation = "$projectDir/schemas"` tracked in Git (`schemas/.../2.json`).
   - Added explicit `MIGRATION_1_2` creating `app_time_habits` and `pinned_recents` while preserving all v1.0.0 user data (favorites, folders, customizations, widgets, search history, usage goals).
2. **Work-Profile-Safe App Launching & Atomic Counters (`AppRepository`)**:
   - Apps are keyed by `packageName/className#userSerialNumber` (`AppKey`).
   - `launchApp` returns a typed `LaunchResult` (`Success`, `AppNotFound`, `ActivityDisabled`, `SecurityDenied`, `WorkProfileUnavailable`, `Failed`).
   - Never falls back to a Personal Profile activity when launching a Work Profile app.
   - Launch counts and time-bucket habits are recorded atomically in SQLite only when launch succeeds.
3. **Unified Focus Mode & Profiles (`LauncherViewModel`)**:
   - A single filtered app source applies Focus Mode consistently across **Home, All Apps, Search, Smart Suggestions, Recents Deck, and Folders**, while keeping Hidden Apps distinct from Focus Mode.
   - Distracting apps can still be opened intentionally after explicit confirmation.
   - Focus Profiles (`STUDY`, `WORK`, `LEISURE`, `SLEEP`) dynamically adapt the active theme without losing user preferences.
4. **Smart Icon Engine (`AppIconCache`)**:
   - Supports `GLASS`, `MONOCHROME`, `OUTLINE`, `MATERIAL_YOU`, and `ORIGINAL` styles plus third-party `appfilter.xml` icon packs.
   - Cache keys include `(appKey, iconPack, smartIconStyle, accentColor)` so theme/style switches never serve stale icons.
   - Responds to `Application.onTrimMemory` (`TRIM_MEMORY_UI_HIDDEN` / `TRIM_MEMORY_BACKGROUND`).
5. **Process-Death-Safe Widget Lifecycle (`SavedStateHandle`)**:
   - Pending `appWidgetId` and `stackId` survive Activity recreation and process death via `SavedStateHandle`.
   - Cancelled or failed binds/configures immediately call `deleteAppWidgetId` to prevent orphaned widget IDs.
6. **Zero-Allocation Vietnamese Search (`VietnameseTextUtils` & `SearchAppsUseCase`)**:
   - Single-pass character folding for all Vietnamese diacritics and `đ/Đ` without `Normalizer.normalize` or `Regex.split` allocations.
   - Searches 500+ apps in well under 100 ms on JVM.
7. **Android API Limitations & Honest Fallbacks**:
   - **Default Home Selection**: Uses `RoleManager.ROLE_HOME` on API 29+ and `Settings.ACTION_HOME_SETTINGS` on API 26–28.
   - **Recents Deck vs. System Recents**: Clearly distinguishes Flow Launcher's *Recent App History* from Android's *System Recents*; removing an item from history never claims to kill background processes.
   - **Focus Mode**: Filters distracting apps inside Flow Launcher; does not claim unsupported OS-level app blocking.
   - **Weather**: Uses Open-Meteo's free API (`try/finally` disconnect, `Mutex` deduplication, coordinate validation, offline cache) with attribution and zero hardcoded API secrets.
