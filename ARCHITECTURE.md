# Flow Launcher — Architecture

## Architectural Overview

Flow Launcher follows **Clean Architecture** and **MVVM** with **Unidirectional Data Flow (UDF)** using Kotlin Coroutines and `StateFlow`. To keep Gradle build times fast without unnecessary multi-module KSP/Hilt overhead, responsibilities are strictly separated into layered packages inside `:app`:

```text
com.flow.launcher/
├── core/
│   ├── common/          # AppKey (ComponentName + UserSerial), VietnameseTextUtils
│   ├── designsystem/    # 5 themes, Material You, Typography, 4dp spacing tokens
│   ├── database/        # Room Database (FlowDatabase, Entities, DAOs, Hilt module)
│   ├── preferences/     # DataStore Preferences (LauncherSettings, SettingsRepository)
│   └── platform/        # DefaultLauncherHelper, AppIconCache (LruCache + Icon Packs),
│                        # FlowAccessibilityService, WallpaperContrastHelper, LocaleHelper
├── data/
│   ├── apps/            # AppRepository (LauncherApps API, Work Profiles, Shortcuts, Folders)
│   ├── notifications/   # FlowNotificationListenerService, NotificationRepository, MediaSession
│   ├── widgets/         # WidgetHostManager (AppWidgetHost), BuiltInWidgetsRepository
│   ├── settings/        # BackupRestoreManager (JSON + SAF + schema validation)
│   └── wellbeing/       # WellbeingRepository (UsageStatsManager + daily goals)
├── domain/
│   ├── model/           # Immutable domain models (AppItem, FolderModel, BackupPayload, etc.)
│   └── usecase/         # SearchAppsUseCase (offline Vietnamese/acronym/fuzzy ranking)
└── feature/
    ├── home/            # LauncherViewModel, HomeScreen, AppRowItem
    ├── applist/         # AppListScreen, AlphabetScrubber, AlphabetBubbleOverlay
    ├── search/          # SearchScreen
    ├── folders/         # AppContextMenuSheet, FolderPopupSheet, QuickPanelSheet, WidgetPickerSheet
    ├── widgets/         # BuiltInWidgets (Clock, Analog, Calendar, Weather, Battery, Music, AppWidgetStack)
    ├── onboarding/      # 7-step skippable OnboardingScreen
    └── settings/        # Searchable 15-section SettingsScreen
```

## Key Technical Decisions

1. **LauncherApps API + UserHandle Serial (`AppKey`)**:
   Apps are uniquely keyed by `packageName/className#userSerialNumber`, preventing collisions between Personal and Work Profile instances of the same app.
2. **Icon Performance (`AppIconCache`)**:
   A bounded `LruCache<String, ImageBitmap>` (max 260 entries) decodes adaptive icons and optional third-party icon pack (`appfilter.xml`) drawables on `Dispatchers.IO`, avoiding frame drops during `LazyColumn` scrolling.
3. **Offline-First Search (`VietnameseTextUtils` & `SearchAppsUseCase`)**:
   Normalizes NFD combining diacritics and `đ/Đ`, extracts word + CamelCase acronyms, checks known shorthands (`fb`, `yt`, `cai dat`), and falls back to subsequence + Levenshtein matching with launch-frequency boosting.
4. **Android API Limitations & Fallbacks**:
   - **Default Home Selection**: Uses `RoleManager.ROLE_HOME` on API 29+ and falls back to `Settings.ACTION_HOME_SETTINGS` on API 26–28.
   - **Lock Screen Gesture**: Uses public `AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN` (API 28+) strictly opt-in, with zero hidden APIs and zero screen-content inspection.
   - **App Shortcuts**: Requires shortcut host permission (granted when Flow Launcher is the default Home app); gracefully returns empty list when not default.
   - **Focus Mode**: Hides user-marked distracting apps from the launcher UI rather than claiming unsupported system-level app blocking.
   - **Weather**: Uses Open-Meteo's free public API (no API key / secret required), caches results locally, and degrades cleanly when offline.
