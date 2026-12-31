# Flow Launcher — Roadmap

## v1.0.0 (Released)
- Core Android Home Launcher (`LauncherApps`, Work Profiles, `RoleManager.ROLE_HOME`).
- Minimalist Lucian.lab Home Screen, 5 curated themes with photographic wallpapers, Custom Theme Icons.
- Native `RecyclerView` App List, continuous A–Z teardrop scrollbar, zero-handoff Home-to-AppList scrubbing.
- Flowchart, Diagram/Mindmap, and Grid app views.
- Top Notification Pill, System Telemetry HUD (RAM, Storage, Battery Temp, Network), Recents Deck, Backup/Restore JSON.

## v1.1.0 (Current — Production Hardening & Smart Features)
- **P0 Stability**: Separated Release Signing, strict Android Lint Quality Gate, non-destructive Room `MIGRATION_1_2` with exported schemas, transactional stream-bounded Backup/Restore with Merge/Replace preview & rollback, unified Focus Mode across all surfaces, safe Work-Profile-aware App Launching with atomic launch counters, default-on Notification & OTP privacy, SavedStateHandle Widget lifecycle.
- **Smart Features**: Smart Home time-of-day habit suggestions, Smart Icon Engine (Glass, Monochrome, Outline, Material You) + `onTrimMemory`, Focus Profiles (Study, Work, Leisure, Sleep), Theme Studio custom colors, Universal Search 2.0 (Apps + Quick Calculator + Settings jump), Recents Deck 2.0 with pinning.
- **DevOps**: GitHub Actions CI/CD workflow (Debug + Release APK + AAB + Tests + Lint + SHA-256).

## v1.2.0 (Planned)
- Macrobenchmark & Baseline Profile generation for sub-500ms cold start on Android 13+.
- Folder drag-and-drop reordering & custom folder icons/colors.
- Theme Studio JSON export/import sharing UI & Clock Studio outline analog + stacked digital styles.
- Opt-in local Contacts search & App Shortcuts indexing inside Universal Search.
- Multi-device automated Compose UI instrumentation test matrix (Samsung, Xiaomi, Pixel, OPPO).
