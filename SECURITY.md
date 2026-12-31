# Security Policy — Flow Launcher

## Supported Versions

| Version | Supported |
|---------|-----------|
| 1.1.x | Yes |
| 1.0.x | Upgrade recommended (see signing migration notes) |

## Security & Privacy Guarantees

- **Zero Ads & Zero Telemetry**: No analytics SDKs, no crash-reporting beacons, no remote telemetry.
- **No Hard-Coded Secrets**: Release signing keys and passwords are read exclusively from local untracked `keystore.properties` or CI environment variables (`FLOW_KEYSTORE_*`). Weather uses Open-Meteo's public keyless API.
- **Notification Privacy**: Sensitive content hiding is **enabled by default**. OTP/verification codes and locked-screen notifications are automatically masked. Notification contents are never persisted, never logged to Logcat, and never included in backups.
- **Least-Privilege Permissions**:
  - `QUERY_ALL_PACKAGES`: Required on Android 11+ for a Home Launcher to list and launch installed user applications (documented for Google Play policy review).
  - `INTERNET` / `ACCESS_NETWORK_STATE`: Used only when Weather widget or Network HUD is enabled.
  - `READ_CALENDAR`, `PACKAGE_USAGE_STATS`, `NotificationListenerService`, `AccessibilityService`: Strictly opt-in; revoking any of them never breaks core launcher functionality.
  - `FlowAccessibilityService` declares `canRetrieveWindowContent="false"` and does not read screen content.

## Reporting a Vulnerability

Please open a private security advisory on GitHub or contact the repository maintainer directly. Include reproduction steps, Android version, and affected component.
