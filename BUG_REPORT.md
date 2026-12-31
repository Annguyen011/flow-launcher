# Flow Launcher v1.1.2 — Bug Report & Root-Cause Analysis

**Date**: 2027-01-01  
**Target Version**: `v1.1.2` (`versionCode = 4`, `applicationId = com.flow.launcher`)  
**Audited Baseline**: `v1.1.1` (`commit 94decd1`)

---

## 1. Verified Bugs & Fixes in v1.1.2

| ID | Priority | Symptom Reported / Audited | Root Cause in v1.1.1 | Fix Applied in v1.1.2 |
|----|----------|----------------------------|----------------------|-----------------------|
| BUG-01 | **P0** | Swiping a card or tapping "Clear All" in Flow Recents did not close Android tasks, yet labels implied clearing running apps. | `AppRepository.dismissRecentApp()` and `clearAllRecentApps()` only zeroed `lastLaunchedAt` in Room DB; Android forbids third-party launchers from closing other apps' OS tasks. | Clearly separated **Flow Recent History** vs **Android System Recents**; renamed actions to *"Xóa khỏi lịch sử"* / *"Xóa toàn bộ lịch sử"*; promoted **"Đa nhiệm hệ thống"** as primary button; added `preferSystemRecents` setting. |
| BUG-02 | **P0** | `GLOBAL_ACTION_RECENTS` was not selectable as a dedicated gesture action and repeatedly opened Accessibility Settings on failure. | `GestureAction` only had `OPEN_RECENTS`; `openSystemRecents()` blindly emitted `OpenAccessibilitySettings` on every failure. | Added `GestureAction.OPEN_SYSTEM_RECENTS` & `GestureAction.OPEN_FLOW_RECENTS`; added `SystemActionResult` (`SUCCESS`, `SERVICE_NOT_CONNECTED`, `ACTION_REJECTED`); prevented repeated Accessibility Settings loops and added navigation-bar fallback guidance. |
| BUG-03 | **P0** | Launching an app from Stealth Vault and returning Home could leave Settings/Vault state inconsistent; hidden-app system notifications were auto-canceled without explicit opt-in. | `StealthVaultDialog` dismissed on click regardless of `LaunchResult`; `onResume` did not track `externalAppLaunched` vs `awaitingActivityResult`; `FlowNotificationListenerService` auto-canceled hidden app notifications unconditionally. | Added Navigation State Manager (`externalAppLaunched`, `launchedFromVault`, `awaitingActivityResult`) in `LauncherViewModel` + `MainActivity.onResume()`; made system notification dismissal strictly opt-in (`autoDismissHiddenSystemNotifications = false` default); added *"Buộc dừng trong cài đặt Android"* and *"Mở đa nhiệm Android"* inside Stealth Vault. |
| BUG-04 | **P0** | Opening Android App Info / Force Stop failed silently if `LauncherApps.startAppDetailsActivity()` was unavailable. | `AppRepository.openAppInfo()` had no fallback and returned `Unit`. | Added fallback to `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` (personal profile only) and returned `Boolean` with error Toast on failure; never claims app was force-stopped. |
| BUG-05 | **P1** | Swiping a pinned card in Recents Deck failed to remove it; `clearAllRecentApps()` had a read-modify-write race condition that could clobber `launchCount`. | `dismissRecentApp()` did not unpin from `pinned_recents`; `clearAllRecentApps()` used `getAll()` → `upsertAll()`. | Replaced with atomic SQL `UPDATE app_customizations SET lastLaunchedAt = 0` (`FlowDaos.kt`), added `dismissRecentApp(appKey, alsoUnpin)` and `clearAllRecentApps(includePinned)` with explicit dialog when pinned cards exist. |
| BUG-06 | **P1** | Search `autoOpenSingleResult` could accidentally launch hidden or Focus-blocked apps. | `LauncherViewModel.updateSearchQuery()` passed `uiState.value.allApps` instead of `uiState.value.visibleApps`. | Switched auto-open to `uiState.value.visibleApps` with `includeHidden = false`. |
| BUG-07 | **P1** | Transient `LauncherApps` failure could wipe the visible app list; no manual refresh button in Settings. | `refreshInstalledApps()` unconditionally overwrote `rawInstalledApps.value`. | Preserved previous valid non-empty snapshot on transient empty query, exposed `isLoadingApps`, and added **"Làm mới danh sách ứng dụng"** in Settings. |
| BUG-08 | **P1** | `refreshEnvironmentState()` triggered redundant `iconCache.preloadBatch()` loops on resume. | Unconditional `preloadBatch` inside `refreshEnvironmentState()`. | Removed redundant resume icon preload (icons stay warm in `LruCache` across `UI_HIDDEN`/`BACKGROUND`). |

---

## 2. Honest Android Platform Limitations (No Root / No Hidden API)

To maintain full Google Play compliance, security, and transparency, Flow Launcher **does not** and **cannot** perform the following without root or OS system privileges:

1. **Closing / Killing Other Apps' OS Tasks**: Third-party Android launchers cannot programmatically remove another app from Android System Recents or force-stop its background process (`killBackgroundProcesses()` is a no-op for force-stopping on modern Android; `finishAndRemoveTask()` only affects Flow Launcher's own task). Users must either:
   - Open **Android System Recents** (via the *"Đa nhiệm hệ thống"* button, `OPEN_SYSTEM_RECENTS` gesture, or Android's navigation bar/gesture) and swipe the task away, OR
   - Tap **"Buộc dừng trong cài đặt Android"** (opens official Android App Info) and confirm Force Stop manually.
2. **Hiding Apps from Android OS**: Hiding an app in Flow's **Stealth Vault** hides it across every Flow Launcher surface (Home, All Apps, Search, Smart Suggestions, Recents, Folders), but does not uninstall or hide it from Android System Settings or Play Store.
3. **Device Testing Scope**: Automated ADB verification in this run was performed on **OPPO CPH2083 (Android 9 / API 28)** — the device physically connected via USB. **P50s / itel P55s (Transsion itelOS)** was **NOT physically connected** during this build and is explicitly recorded as **NOT TESTED ON PHYSICAL P50s** in `TEST_REPORT.md`.
