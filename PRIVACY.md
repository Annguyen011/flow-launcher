# Flow Launcher — Privacy Policy

**Effective Version**: v1.1.0 (`com.flow.launcher`)

Flow Launcher is built on a strict **offline-first, privacy-by-design** philosophy:

- **Zero Ads**: No advertising SDKs, ad networks, or sponsored placements.
- **Zero Trackers or Telemetry**: Flow Launcher does not collect analytics, usage telemetry, crash reports, or device identifiers.
- **No Account Required**: No sign-in, no cloud server, and no external account.
- **Notification & OTP Privacy (Default-On)**:
  - `hideSensitiveNotificationContent` is **enabled by default** in v1.1.0.
  - Notifications marked `VISIBILITY_PRIVATE` / `VISIBILITY_SECRET`, notifications arriving while the device is locked (`KeyguardManager.isDeviceLocked`), and messages containing OTP/2FA/verification patterns are redacted on the launcher UI.
  - Notification contents are held strictly in volatile memory for display and `RemoteInput` direct reply. They are **never logged**, **never persisted to disk**, **never included in backups**, and **never transmitted over the Internet**.
  - When Notification Access is revoked or the listener disconnects, Flow Launcher immediately clears in-memory notification and media session state.
- **Work Profile Isolation**: Personal and Work Profile apps and notifications are keyed separately by `userSerialNumber` so data is never mixed across profiles.
- **Optional Accessibility Service**: If enabled for Lock Screen or System Recents gestures, `FlowAccessibilityService` declares `canRetrieveWindowContent="false"` and never reads, inspects, or logs screen content.
- **Optional Network Access**: `INTERNET` permission is used solely when you explicitly enable the Weather widget (queries Open-Meteo with your manually chosen city coordinates; weather data attribution: *Open-Meteo.com*). No GPS/location permission is required for manual city search. All core launcher features operate 100% offline.
- **Local-Only Smart Suggestions**: Time-of-day habit suggestions (`app_time_habits` in local Room DB) are computed 100% on-device and never leave your phone.
- **Safe Backups**: JSON backups created via Storage Access Framework contain only launcher preferences, favorites, folders, and layout configuration—never notification contents, tokens, or credentials.
- **Least Privilege**: Calendar, Notification Access, Usage Access, and Accessibility permissions are all optional and can be revoked at any time in Android Settings without breaking core launcher functionality.
