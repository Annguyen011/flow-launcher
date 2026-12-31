# Flow Launcher — Features

## Phase 1 — Core Launcher
- Real Android Home Launcher (`ACTION_MAIN`, `CATEGORY_HOME`, `CATEGORY_DEFAULT`).
- Official default launcher prompt (`RoleManager.ROLE_HOME` / `ACTION_HOME_SETTINGS`).
- Real installed app discovery across Personal & Work profiles (`LauncherApps` + `UserManager`) with live install/update/uninstall tracking.
- Minimalist one-handed Home Screen with transparent wallpaper, auto-contrast scrim, clock, date, battery, favorites, folders, and quick access bar.
- Vertical Alphabet Navigation scrubber (`#`, `A–Z`) with Vietnamese diacritic bucketing, left/right handedness, sensitivity control, haptic feedback, and overlay letter bubble.
- Instant local search: Vietnamese diacritic-insensitive, acronyms (`fb`, `yt`, `cai dat`), fuzzy subsequence & typo tolerance, launch-frequency priority, and optional local search history.
- Room + DataStore persistence across reboots and process death.

## Phase 2 — Personalization
- 5 original themes (**Pure Black**, **Snow White**, **Graphite**, **Forest**, **Ocean**) + **Material You** (Dynamic Color on Android 12+) + custom accent color swatches + live preview.
- Icon size, icon shape (System, Circle, Squircle, Rounded Square), font family (Sans, Serif, Monospace), font scale, app spacing, text-only mode, ultra-minimal mode, and third-party Icon Pack (`appfilter.xml`) support.
- App Context Menu: Open, Add/Remove Favorite, Rename, Add to Folder, Mark as Distracting, Hide, App Info, Uninstall via Android, App Shortcuts, and inline app notifications.
- Pop-up Folders & Quick Access Panel bottom sheets.
- Configurable Gestures: Swipe Up, Swipe Down, Swipe Left, Swipe Right, Double Tap, Long Press Home.
- Searchable 15-category Settings screen and 7-step skippable Onboarding.

## Phase 3 — Advanced Features
- `NotificationListenerService`: unread badges, inline previews, open, dismiss, `RemoteInput` direct reply, sensitive content hiding.
- `AppWidgetHost`: real Android widget picker, bind & configure flows, height resizing, and swipeable Widget Stacks.
- Built-in Widgets: Clock (Digital Minimal, Digital Bold, Analog, 12h/24h), Calendar (`CalendarContract`, opt-in), Weather (Open-Meteo free API with city search & offline cache), Battery, and Music (`MediaSession` Play/Pause/Next/Previous).
- Backup & Restore: Schema-versioned JSON export/import via Storage Access Framework (excluding notification content and secrets).

## Phase 4 — Production Quality
- Digital Wellbeing: Opt-in `UsageStatsManager` daily usage stats, per-app daily time goals with reminders, and Focus Mode.
- Vietnamese & English localization with runtime language switching.
- Unit tests, Android Lint, R8/ProGuard release minification, and full documentation.
