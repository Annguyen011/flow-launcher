# Flow Launcher — Privacy Policy

Flow Launcher is built on a strict **offline-first, privacy-by-design** philosophy:

- **Zero Ads**: No advertising SDKs or sponsored placements.
- **Zero Trackers or Telemetry**: Flow Launcher does not collect analytics, usage telemetry, crash logs, or device identifiers.
- **No Account Required**: No sign-in, no cloud server, and no external account.
- **Notification Privacy**: If you choose to grant Notification Access, notification contents are held strictly in volatile memory for display and direct reply. They are **never logged**, **never persisted to disk**, **never included in backups**, and **never transmitted over the Internet**.
- **Optional Accessibility Service**: If enabled for the Lock Screen gesture, `FlowAccessibilityService` declares `canRetrieveWindowContent="false"` and does not inspect or log any screen content.
- **Optional Network Access**: Internet permission is used solely when you explicitly enable the Weather widget (queries Open-Meteo with your manually chosen city coordinates). All core launcher features operate 100% offline.
- **Least Privilege**: Calendar, Notification Access, Usage Access, and Accessibility permissions are all optional and can be revoked at any time in Android Settings without breaking core launcher functionality.
