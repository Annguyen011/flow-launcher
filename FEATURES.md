# Flow Launcher — Features (v1.1.0)

## Core Launcher & Stability
- **Real Android Home Launcher**: `ACTION_MAIN`, `CATEGORY_HOME`, `CATEGORY_DEFAULT`, `RoleManager.ROLE_HOME` (API 29+) with `ACTION_HOME_SETTINGS` fallback (API 26–28).
- **Work-Profile-Safe App Launching**: `LauncherApps` + `UserManager` isolation, typed error handling (`SecurityException`, disabled activity, uninstalled app), and atomic SQLite launch counters.
- **Non-Destructive Persistence**: Room DB v2 with explicit `MIGRATION_1_2` and exported schemas + DataStore preferences with range sanitization.
- **Safe Backup & Restore**: 1.5 MB stream-bounded JSON import/export via Storage Access Framework, backup preview dialog, **Replace** or **Merge** modes, automatic pre-restore safety backup, cross-device user serial remapping, and atomic Room transaction + DataStore rollback.

## Home Screen, Navigation & Search
- **One-Handed Minimalist Home**: System wallpaper with automatic contrast adaptation, customizable clock (Digital Minimal, Digital Bold, Analog, 12h/24h, optional seconds), date, battery, system stats HUD, calendar, weather, music, folders, and favorites.
- **Smart Home Screen (On-Device)**: Learns launch habits by 4 time buckets (Morning, Workday, Evening, Night) 100% offline and surfaces contextual app suggestions.
- **Ultra-Smooth Alphabet Navigation**: Native `RecyclerView` app list + left/right-handed vertical scrubber (`#`, `A–Z`) with Vietnamese diacritic bucketing, overlay bubble, and haptic feedback.
- **Universal Search 2.0**:
  - Instant offline Vietnamese diacritic-insensitive search (`cai dat` → Cài đặt), acronyms (`fb`, `yt`), fuzzy subsequence + typo tolerance, and launch-frequency ranking.
  - **Quick Calculator**: Live safe math evaluation directly in the search bar (e.g., `125000 * 3 + 50000`).
  - **Settings Quick Jump**: Jump directly to Settings sections from search.

## Customization, Themes & Icons
- **5 Curated Themes + Theme Studio**: **Lucian Lab**, **Pure AMOLED**, **Nordic Frost**, **Tokyo Night**, and **Snow White**, plus custom theme color controls and custom wallpapers.
- **Smart Icon Engine**: Uniform icon styling across all apps — **Original**, **Glass**, **Monochrome**, **Outline**, and **Material You** — alongside third-party Icon Pack (`appfilter.xml`) support, icon shapes, text-only mode, and low-memory cache trimming.

## Focus Mode, Recents & Notifications
- **Unified Focus Mode & Profiles**: Choose **Off**, **Study**, **Work**, **Leisure**, or **Sleep** profiles with dedicated theme adaptations. Consistently hides distracting apps across Home, All Apps, Search, Suggestions, Recents, and Folders, with an optional confirmation dialog if you intentionally need to open one.
- **Recents Deck 2.0**: Theme-matched Recent App History with app pinning, swipe-to-remove from history, and honest copy distinguishing launcher history from Android System Recents.
- **Privacy-First Notifications**: `NotificationListenerService` with unread badges, inline previews, dismiss, and `RemoteInput` direct reply. **Default-on** sensitive/OTP/lockscreen redaction, Work/Personal profile separation, zero logging, and instant cleanup when access is revoked.

## Widgets, Gestures & Wellbeing
- **Real `AppWidgetHost` + Widget Stacks**: `SavedStateHandle`-backed bind/configure lifecycle, height resizing, swipeable Widget Stacks, and orphaned widget ID cleanup.
- **Built-in Widgets**: Clock, Calendar (`CalendarContract` opt-in), Weather (Open-Meteo with `Mutex` dedupe, debounced city search, offline cache, attribution), Battery, and Music (`MediaSession`).
- **Digital Wellbeing**: Opt-in `UsageStatsManager` with 5-minute TTL cache, day/timezone rollover, daily usage stats, and per-app time goals.
- **Configurable Gestures & Bilingual UI**: Swipe Up/Down/Left/Right, Double Tap, Long Press, optional Lock Screen Accessibility Service, and Vietnamese/English localization.
