package com.flow.launcher

import android.Manifest
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.unit.dp
import com.flow.launcher.data.update.AppUpdateState
import java.io.File
import java.util.Locale
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.flow.launcher.core.designsystem.FlowLauncherTheme
import com.flow.launcher.core.platform.OemCompatibilityHelper
import com.flow.launcher.core.preferences.AppSortOrder
import com.flow.launcher.core.preferences.AppViewLayoutOption
import com.flow.launcher.core.preferences.CustomThemeConfig
import com.flow.launcher.core.preferences.FlowThemePreset
import com.flow.launcher.core.preferences.HandednessOption
import com.flow.launcher.data.settings.RestoreMode
import com.flow.launcher.feature.applist.AlphabetScrubber
import com.flow.launcher.feature.applist.AppListScreen
import com.flow.launcher.feature.applist.AppListScrollBridge
import com.flow.launcher.feature.folders.AppContextMenuSheet
import com.flow.launcher.feature.folders.FolderPopupSheet
import com.flow.launcher.feature.folders.QuickPanelSheet
import com.flow.launcher.feature.folders.WidgetPickerSheet
import com.flow.launcher.feature.home.HomeScreen
import com.flow.launcher.feature.home.LauncherDestination
import com.flow.launcher.feature.home.LauncherEffect
import com.flow.launcher.feature.home.LauncherViewModel
import com.flow.launcher.feature.notifications.NotificationCenterSheet
import com.flow.launcher.feature.onboarding.OnboardingScreen
import com.flow.launcher.feature.recents.RecentsDeckScreen
import com.flow.launcher.feature.search.SearchScreen
import com.flow.launcher.feature.settings.SettingsScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = viewModel.getPendingWidgetId()
        val stackId = viewModel.getPendingWidgetStackId()
        val info = if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            viewModel.widgetHostManager.appWidgetManager.getAppWidgetInfo(id)
        } else null
        if (result.resultCode == Activity.RESULT_OK && id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            viewModel.onWidgetBound(id, info, stackId)
        } else if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            viewModel.onWidgetAddCancelled(id)
        }
    }

    private val configureWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = viewModel.getPendingWidgetId()
        val stackId = viewModel.getPendingWidgetStackId()
        if (result.resultCode == Activity.RESULT_OK && id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            viewModel.onWidgetConfigured(id, stackId)
        } else if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            viewModel.onWidgetAddCancelled(id)
        }
    }

    private val defaultLauncherResult = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshEnvironmentState()
    }

    private var pendingThemeExportConfig: CustomThemeConfig? = null

    private val calendarPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.refreshEnvironmentState()
    }

    private val contactsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.updateSettings { it.copy(enableContactsSearch = true) }
            Toast.makeText(this, "Contacts search enabled", Toast.LENGTH_SHORT).show()
        }
    }

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackup(uri)
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importBackup(uri)
    }

    private val exportThemeLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val cfg = pendingThemeExportConfig ?: viewModel.uiState.value.settings.customTheme
        pendingThemeExportConfig = null
        if (uri != null) viewModel.exportThemeConfig(this, uri, cfg)
    }

    private val importThemeLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importThemeConfig(this, uri)
    }

    private val pickAvatarLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) viewModel.saveUserAvatar(this, uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        OemCompatibilityHelper.configureWindowForDevice(this)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val state = viewModel.uiState.value
                when {
                    state.selectedAppForMenu != null -> viewModel.dismissAppMenu()
                    state.openFolder != null -> viewModel.openFolder(null)
                    state.showQuickPanel -> viewModel.toggleQuickPanel(false)
                    state.showWidgetPicker -> viewModel.setShowWidgetPicker(false)
                    state.destination != LauncherDestination.HOME &&
                        state.destination != LauncherDestination.ONBOARDING -> {
                        viewModel.returnHome()
                    }
                    // On Home screen: do not exit the launcher
                }
            }
        })

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            var appListInitialLetter by remember { mutableStateOf<Char?>(null) }
            var showNotificationCenter by remember { mutableStateOf(false) }

            // Auto-sync system status bar & navigation bar icon colors with effective theme (incl. Focus Profile & Custom Theme!)
            val effectiveSettings = state.settings.effectiveForActiveProfile()
            val isLightTheme = if (effectiveSettings.useCustomTheme) {
                effectiveSettings.customTheme.isLight
            } else {
                effectiveSettings.themePreset == FlowThemePreset.SNOW_WHITE ||
                    effectiveSettings.themePreset == FlowThemePreset.PAPER_SEPIA
            }
            LaunchedEffect(isLightTheme) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = isLightTheme
                controller.isAppearanceLightNavigationBars = isLightTheme
            }

            LaunchedEffect(Unit) {
                viewModel.effects.collect { effect ->
                    handleEffect(effect)
                }
            }

            FlowLauncherTheme(
                settings = state.settings,
                wallpaperDark = state.isWallpaperDark
            ) {
                val scrollBridge = remember { AppListScrollBridge() }
                val availableLetters = remember(state.visibleApps) {
                    state.visibleApps.map { it.alphabetBucket }.distinct().sortedWith(
                        compareBy<Char> { if (it == '#') 0 else 1 }.thenBy { it }
                    )
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (state.destination) {
                        LauncherDestination.ONBOARDING -> {
                            OnboardingScreen(
                                state = state,
                                onSelectLanguage = viewModel::setLanguage,
                                onSelectTheme = { preset ->
                                    viewModel.updateSettings { it.copy(themePreset = preset) }
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onSelectHandedness = { h ->
                                    viewModel.updateSettings { it.copy(handedness = h) }
                                },
                                onRequestDefaultLauncher = viewModel::requestDefaultLauncher,
                                onOpenNotificationAccess = viewModel::openNotificationAccess,
                                onRequestCalendarPermission = viewModel::requestCalendarPermission,
                                onOpenUsageAccess = viewModel::openUsageAccess,
                                onComplete = viewModel::completeOnboarding
                            )
                        }

                        LauncherDestination.HOME -> {
                            HomeScreen(
                                state = state,
                                iconCache = viewModel.iconCache,
                                widgetHostManager = viewModel.widgetHostManager,
                                onAppClick = { viewModel.launchApp(it) },
                                onAppLongClick = viewModel::openAppMenu,
                                onFolderClick = { viewModel.openFolder(it.id) },
                                onOpenAppListAtLetter = { letter ->
                                    appListInitialLetter = letter
                                    viewModel.navigateTo(LauncherDestination.APP_LIST)
                                },
                                onOpenSearch = { viewModel.navigateTo(LauncherDestination.SEARCH) },
                                onOpenQuickPanel = { viewModel.toggleQuickPanel(true) },
                                onOpenSettings = { viewModel.navigateTo(LauncherDestination.SETTINGS) },
                                onRequestDefaultLauncher = viewModel::requestDefaultLauncher,
                                onRemoveWidget = viewModel::removeWidget,
                                onMediaPlayPause = viewModel::mediaPlayPause,
                                onMediaNext = viewModel::mediaNext,
                                onMediaPrev = viewModel::mediaPrevious,
                                onGestureSwipeUp = { viewModel.executeGesture(state.settings.swipeUpAction) },
                                onGestureSwipeDown = { viewModel.executeGesture(state.settings.swipeDownAction) },
                                onGestureSwipeLeft = { viewModel.executeGesture(state.settings.swipeLeftAction) },
                                onGestureSwipeRight = { viewModel.executeGesture(state.settings.swipeRightAction) },
                                onGestureDoubleTap = { viewModel.executeGesture(state.settings.doubleTapAction) },
                                onGestureLongPress = { viewModel.executeGesture(state.settings.longPressHomeAction) },
                                onToggleFocusMode = {
                                    viewModel.updateSettings { it.copy(focusModeEnabled = !it.focusModeEnabled) }
                                },
                                onCycleFocusProfile = viewModel::cycleFocusProfile,
                                onOpenRecents = viewModel::openRecentsPreferred,
                                onOpenFlowHistory = viewModel::openFlowRecentsHistory,
                                onOpenNotificationCenter = { showNotificationCenter = true },
                                onDismissNotification = viewModel::dismissNotification,
                                onReorderHomeCards = { newOrder ->
                                    viewModel.updateSettings { it.copy(homeCardOrder = newOrder) }
                                },
                                onReorderFavorites = viewModel::reorderFavorites,
                                onPickAvatar = {
                                    viewModel.markAwaitingActivityResult(true)
                                    pickAvatarLauncher.launch("image/*")
                                },
                                onClearAvatar = { viewModel.clearUserAvatar(this@MainActivity) },
                                onSelectThemePreset = { preset ->
                                    viewModel.updateSettings {
                                        it.copy(
                                            themePreset = preset,
                                            useCustomTheme = false,
                                            useThemeWallpaper = true
                                        )
                                    }
                                }
                            )
                        }

                        LauncherDestination.APP_LIST -> {
                            AppListScreen(
                                state = state,
                                initialLetter = appListInitialLetter,
                                iconCache = viewModel.iconCache,
                                scrollBridge = scrollBridge,
                                onAppClick = { viewModel.launchApp(it) },
                                onAppLongClick = viewModel::openAppMenu,
                                onCycleLayoutMode = {
                                    val modes = AppViewLayoutOption.entries
                                    val next = modes[(modes.indexOf(state.settings.appViewLayout) + 1) % modes.size]
                                    viewModel.updateSettings { it.copy(appViewLayout = next) }
                                },
                                onToggleSortOrder = {
                                    val next = if (state.settings.appSortOrder == AppSortOrder.ALPHABETICAL) {
                                        AppSortOrder.FREQUENCY
                                    } else AppSortOrder.ALPHABETICAL
                                    viewModel.updateSettings { it.copy(appSortOrder = next) }
                                },
                                onOpenSearch = { viewModel.navigateTo(LauncherDestination.SEARCH) },
                                onBack = {
                                    appListInitialLetter = null
                                    viewModel.returnHome()
                                }
                            )
                        }

                        LauncherDestination.SEARCH -> {
                            SearchScreen(
                                state = state,
                                iconCache = viewModel.iconCache,
                                onQueryChange = viewModel::updateSearchQuery,
                                onAppClick = { viewModel.launchApp(it, fromSearch = true) },
                                onAppLongClick = viewModel::openAppMenu,
                                onShortcutClick = viewModel::launchShortcut,
                                onLoadShortcuts = viewModel::searchAppShortcuts,
                                onRequestContactsPermission = {
                                    contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                },
                                onOpenSettings = { viewModel.navigateTo(LauncherDestination.SETTINGS) },
                                onClearHistory = viewModel::clearSearchHistory,
                                onBack = viewModel::returnHome
                            )
                        }

                        LauncherDestination.RECENTS -> {
                            RecentsDeckScreen(
                                state = state,
                                iconCache = viewModel.iconCache,
                                onOpenApp = { viewModel.launchApp(it) },
                                onDismissRecent = { app -> viewModel.dismissRecentApp(app, alsoUnpin = true) },
                                onTogglePinRecent = viewModel::togglePinRecent,
                                onOpenAppInfo = viewModel::openAppInfo,
                                onClearAll = { includePinned -> viewModel.clearAllRecents(includePinned) },
                                onOpenSystemRecents = viewModel::openSystemRecents,
                                onRefreshSync = { viewModel.syncRecentsWithSystem(notifyToast = true) },
                                onOpenUsageAccess = {
                                    viewModel.markAwaitingActivityResult(true)
                                    viewModel.openUsageAccess()
                                },
                                onTogglePreferSystemRecents = { enabled ->
                                    viewModel.updateSettings { it.copy(preferSystemRecents = enabled) }
                                },
                                onToggleAutoClearAfterSystemRecents = { enabled ->
                                    viewModel.updateSettings { it.copy(clearRecentsOnSystemOverviewReturn = enabled) }
                                },
                                onOpenSearch = { viewModel.navigateTo(LauncherDestination.SEARCH) },
                                onBack = viewModel::returnHome
                            )
                        }

                        LauncherDestination.SETTINGS -> {
                            SettingsScreen(
                                state = state,
                                viewModel = viewModel,
                                onExportBackup = {
                                    viewModel.markAwaitingActivityResult(true)
                                    exportBackupLauncher.launch("flow-launcher-backup.json")
                                },
                                onImportBackup = {
                                    viewModel.markAwaitingActivityResult(true)
                                    importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                onExportThemeFile = { cfg ->
                                    pendingThemeExportConfig = cfg
                                    viewModel.markAwaitingActivityResult(true)
                                    val safeName = cfg.name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "custom" }
                                    exportThemeLauncher.launch("flow-theme-$safeName.json")
                                },
                                onImportThemeFile = {
                                    viewModel.markAwaitingActivityResult(true)
                                    importThemeLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                onBack = viewModel::returnHome
                            )
                        }
                    }

                    // Single persistent AlphabetScrubber across HOME & APP_LIST:
                    // Touching a letter on Home opens AppList and keeps scrubbing seamlessly in ONE gesture!
                    if (state.settings.showAlphabetScrollbar &&
                        (state.destination == LauncherDestination.HOME || state.destination == LauncherDestination.APP_LIST)
                    ) {
                        val scrubberOnRight = state.settings.handedness == HandednessOption.RIGHT
                        AlphabetScrubber(
                            availableLetters = availableLetters,
                            hapticEnabled = state.settings.hapticFeedback,
                            sensitivity = state.settings.alphabetSensitivity,
                            isOnRight = scrubberOnRight,
                            activeLetterOverride = if (state.destination == LauncherDestination.APP_LIST) {
                                scrollBridge.activeLetter
                            } else null,
                            scrollProgress = {
                                if (state.destination == LauncherDestination.APP_LIST) {
                                    scrollBridge.getScrollProgress()
                                } else 0f
                            },
                            onFractionChanged = { fraction ->
                                if (state.destination == LauncherDestination.HOME) {
                                    val idx = (fraction * availableLetters.size).toInt()
                                        .coerceIn(0, (availableLetters.size - 1).coerceAtLeast(0))
                                    appListInitialLetter = availableLetters.getOrNull(idx)
                                    viewModel.navigateTo(LauncherDestination.APP_LIST)
                                } else {
                                    scrollBridge.onFractionScroll?.invoke(fraction)
                                }
                            },
                            onLetterSelected = { ch ->
                                if (state.destination == LauncherDestination.HOME) {
                                    appListInitialLetter = ch
                                    viewModel.navigateTo(LauncherDestination.APP_LIST)
                                } else {
                                    scrollBridge.onLetterJump?.invoke(ch)
                                }
                            },
                            modifier = Modifier
                                .align(if (scrubberOnRight) Alignment.CenterEnd else Alignment.CenterStart)
                                .windowInsetsPadding(WindowInsets.safeDrawing)
                                .fillMaxHeight(0.80f)
                        )
                    }
                }

                // Overlays: Context Menu, Pop-up Folder, Quick Panel, Widget Picker
                state.selectedAppForMenu?.let { app ->
                    AppContextMenuSheet(
                        app = app,
                        shortcuts = state.selectedAppShortcuts,
                        notifications = state.notificationsByPackage[app.packageName].orEmpty(),
                        folders = state.folders,
                        hideSensitive = state.settings.hideSensitiveNotificationContent,
                        onDismiss = viewModel::dismissAppMenu,
                        onOpen = { viewModel.launchApp(app) },
                        onToggleFavorite = { viewModel.toggleFavorite(app) },
                        onRename = { newName -> viewModel.renameApp(app, newName) },
                        onHide = { viewModel.setAppHidden(app, true) },
                        onToggleDistracting = { viewModel.setAppDistracting(app, !app.isDistracting) },
                        onAppInfo = { viewModel.openAppInfo(app) },
                        onUninstall = { viewModel.requestUninstall(app) },
                        onAddToFolder = { fid -> viewModel.addAppToFolder(fid, app.id) },
                        onCreateFolderWithApp = { name -> viewModel.createFolder(name, app.id) },
                        onLaunchShortcut = viewModel::launchShortcut,
                        onOpenNotification = { viewModel.openNotification(it); viewModel.dismissAppMenu() },
                        onDismissNotification = viewModel::dismissNotification,
                        onReplyNotification = viewModel::replyNotification
                    )
                }

                state.openFolder?.let { folder ->
                    FolderPopupSheet(
                        folder = folder,
                        allApps = state.allApps,
                        settings = state.settings,
                        iconCache = viewModel.iconCache,
                        notificationsByPkg = state.notificationsByPackage,
                        onDismiss = { viewModel.openFolder(null) },
                        onAppClick = { viewModel.launchApp(it) },
                        onRemoveApp = { appKey -> viewModel.removeAppFromFolder(folder.id, appKey) },
                        onDeleteFolder = { viewModel.deleteFolder(folder.id) }
                    )
                }

                if (state.showQuickPanel) {
                    QuickPanelSheet(
                        state = state,
                        onDismiss = { viewModel.toggleQuickPanel(false) },
                        onToggleFocusMode = {
                            viewModel.updateSettings { it.copy(focusModeEnabled = !it.focusModeEnabled) }
                        },
                        onOpenWidgetPicker = { viewModel.setShowWidgetPicker(true) },
                        onOpenSettings = { viewModel.navigateTo(LauncherDestination.SETTINGS) },
                        onCreateFolder = { name -> viewModel.createFolder(name) },
                        onOpenFolder = { folder -> viewModel.openFolder(folder.id) },
                        onOpenNotification = viewModel::openNotification
                    )
                }

                if (showNotificationCenter) {
                    NotificationCenterSheet(
                        notificationsByPackage = state.notificationsByPackage,
                        allApps = state.allApps,
                        iconCache = viewModel.iconCache,
                        hasAccess = viewModel.hasNotificationAccess(),
                        hideSensitive = state.settings.hideSensitiveNotificationContent,
                        onGrantAccess = {
                            showNotificationCenter = false
                            viewModel.openNotificationAccess()
                        },
                        onOpenNotification = viewModel::openNotification,
                        onDismissNotification = viewModel::dismissNotification,
                        onReplyNotification = viewModel::replyNotification,
                        onDismiss = { showNotificationCenter = false }
                    )
                }

                // In-App Auto-Update Dialog (GitHub Releases with SHA-256 & signature verification)
                val updateState by viewModel.updateState.collectAsStateWithLifecycle()
                val isViUpdate = resources.configuration.locales[0]?.language == "vi"
                when (val u = updateState) {
                    is AppUpdateState.UpdateAvailable -> {
                        val sizeMb = String.format(Locale.US, "%.1f MB", u.info.assetSizeBytes / (1024f * 1024f))
                        AlertDialog(
                            onDismissRequest = viewModel::dismissUpdateDialog,
                            title = {
                                Text(
                                    if (isViUpdate) "Có bản cập nhật mới v${u.info.versionName}"
                                    else "Update Available: v${u.info.versionName}"
                                )
                            },
                            text = {
                                Column {
                                    Text(
                                        text = if (isViUpdate) {
                                            "Phiên bản hiện tại: v${BuildConfig.VERSION_NAME} → v${u.info.versionName} ($sizeMb)\n" +
                                                "Tự động tải, kiểm tra mã băm SHA-256 và cài đặt trực tiếp."
                                        } else {
                                            "Current: v${BuildConfig.VERSION_NAME} → v${u.info.versionName} ($sizeMb)\n" +
                                                "Downloads, verifies SHA-256 checksum, and launches installer."
                                        },
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    if (u.info.releaseNotes.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = u.info.releaseNotes.take(420),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { viewModel.downloadAndInstallUpdate(u.info) }) {
                                    Text(if (isViUpdate) "Tải & Cập nhật ngay" else "Download & Update")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = viewModel::dismissUpdateDialog) {
                                    Text(if (isViUpdate) "Để sau" else "Later")
                                }
                            }
                        )
                    }

                    is AppUpdateState.Downloading -> {
                        val dlMb = String.format(Locale.US, "%.1f", u.downloadedBytes / (1024f * 1024f))
                        val totalMb = if (u.totalBytes > 0L) String.format(Locale.US, "%.1f", u.totalBytes / (1024f * 1024f)) else "?"
                        AlertDialog(
                            onDismissRequest = {},
                            title = { Text(if (isViUpdate) "Đang tải v${u.info.versionName}..." else "Downloading v${u.info.versionName}...") },
                            text = {
                                Column {
                                    LinearProgressIndicator(
                                        progress = { (u.progressPercent / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "${u.progressPercent}% ($dlMb / $totalMb MB)",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            },
                            confirmButton = {},
                            dismissButton = {
                                TextButton(onClick = viewModel::dismissUpdateDialog) {
                                    Text(if (isViUpdate) "Hủy" else "Cancel")
                                }
                            }
                        )
                    }

                    is AppUpdateState.ReadyToInstall -> {
                        AlertDialog(
                            onDismissRequest = viewModel::dismissUpdateDialog,
                            title = {
                                Text(
                                    if (isViUpdate) "Đã tải xong v${u.info.versionName}"
                                    else "Ready to Install v${u.info.versionName}"
                                )
                            },
                            text = {
                                Text(
                                    if (u.signatureMatchesCurrent) {
                                        if (isViUpdate) "Đã xác minh mã băm SHA-256 & chữ ký khớp 100%. Nhấn Cài đặt để cập nhật đè không mất dữ liệu."
                                        else "SHA-256 and signing certificate verified. Tap Install to upgrade in-place."
                                    } else {
                                        if (isViUpdate) "Cảnh báo: Bản hiện tại trên máy dùng chữ ký cũ khác với bản mới. Hãy xuất sao lưu JSON và gỡ bản cũ trước khi cài."
                                        else "Warning: Existing app uses a different signing certificate. Export backup JSON and uninstall old version first."
                                    }
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = { viewModel.installDownloadedApk(u.info, u.apkFilePath) }) {
                                    Text(if (isViUpdate) "Cài đặt ngay" else "Install Now")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = viewModel::dismissUpdateDialog) {
                                    Text(if (isViUpdate) "Đóng" else "Close")
                                }
                            }
                        )
                    }

                    is AppUpdateState.NeedsInstallPermission -> {
                        AlertDialog(
                            onDismissRequest = viewModel::dismissUpdateDialog,
                            title = { Text(if (isViUpdate) "Cần quyền cài bản cập nhật" else "Allow App Updates") },
                            text = {
                                Text(
                                    if (isViUpdate) "Hãy bật 'Cho phép từ nguồn này' cho Flow Launcher (1 lần duy nhất) để tự động cài đặt bản cập nhật."
                                    else "Enable 'Allow from this source' for Flow Launcher once to install updates directly."
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = { viewModel.installDownloadedApk(u.info, u.apkFilePath) }) {
                                    Text(if (isViUpdate) "Mở Cài đặt quyền" else "Open Permission Settings")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = viewModel::dismissUpdateDialog) {
                                    Text(if (isViUpdate) "Đóng" else "Close")
                                }
                            }
                        )
                    }

                    is AppUpdateState.Error -> {
                        AlertDialog(
                            onDismissRequest = viewModel::dismissUpdateDialog,
                            title = { Text(if (isViUpdate) "Cập nhật không thành công" else "Update Failed") },
                            text = { Text(u.message) },
                            confirmButton = {
                                TextButton(onClick = { viewModel.checkForAppUpdate(silent = false) }) {
                                    Text(if (isViUpdate) "Thử lại" else "Retry")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = viewModel::dismissUpdateDialog) {
                                    Text(if (isViUpdate) "Đóng" else "Close")
                                }
                            }
                        )
                    }

                    else -> Unit
                }

                // Guided 1-tap setup dialog when opening REAL Android System Recents without Accessibility enabled yet
                if (state.showSystemRecentsGuide) {
                    val isVi = resources.configuration.locales[0]?.language == "vi"
                    AlertDialog(
                        onDismissRequest = viewModel::dismissSystemRecentsGuide,
                        title = {
                            Text(if (isVi) "Mở Đa nhiệm thật của điện thoại" else "Open Real Android Recents")
                        },
                        text = {
                            Text(
                                if (isVi) {
                                    "Android không cho phép launcher bên thứ ba tự tắt app đang chạy trong hệ thống.\n\n" +
                                        "Hãy bật Flow Accessibility 1 lần duy nhất để nút Multi mở thẳng Đa nhiệm thật của máy — khi đó vuốt app lên là tắt thật khỏi điện thoại 100%."
                                } else {
                                    "Android does not allow third-party launchers to close other apps' system tasks.\n\n" +
                                        "Enable Flow Accessibility once so tapping Multi opens Android's real System Recents directly."
                                }
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                viewModel.dismissSystemRecentsGuide()
                                viewModel.markAwaitingActivityResult(true)
                                viewModel.openAccessibilitySettings()
                            }) {
                                Text(if (isVi) "Bật ngay (1 lần)" else "Enable Once")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = viewModel::openFlowRecentsHistory) {
                                Text(if (isVi) "Xem lịch sử Flow" else "Open Flow History")
                            }
                        }
                    )
                }

                // Mindful confirmation dialog when opening a distracting app in Focus Mode (P0-5)
                state.pendingDistractingApp?.let { distractingApp ->
                    AlertDialog(
                        onDismissRequest = viewModel::dismissDistractingConfirm,
                        title = { Text("Focus Mode Active") },
                        text = {
                            Text("${distractingApp.displayLabel} is marked as distracting. Open anyway?")
                        },
                        confirmButton = {
                            TextButton(onClick = { viewModel.launchApp(distractingApp, bypassFocusConfirm = true) }) {
                                Text("Open Anyway")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = viewModel::dismissDistractingConfirm) {
                                Text("Stay Focused")
                            }
                        }
                    )
                }

                // Backup Preview + Merge/Replace confirmation dialog (P0-4)
                state.pendingBackupPreview?.let { preview ->
                    AlertDialog(
                        onDismissRequest = viewModel::dismissBackupPreview,
                        title = { Text("Restore Backup (v${preview.schemaVersion})") },
                        text = {
                            Text(
                                "Contains ${preview.favoritesCount} favorites, ${preview.foldersCount} folders, " +
                                    "and ${preview.goalsCount} usage goals.\n\nChoose Replace to overwrite or Merge to keep existing items."
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = { viewModel.confirmRestoreBackup(RestoreMode.REPLACE) }) {
                                Text("Replace")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { viewModel.confirmRestoreBackup(RestoreMode.MERGE) }) {
                                Text("Merge")
                            }
                        }
                    )
                }

                if (state.showWidgetPicker) {
                    val providers = remember { viewModel.widgetHostManager.getInstalledProviders() }
                    WidgetPickerSheet(
                        providers = providers,
                        onSelect = { info -> viewModel.onWidgetProviderSelected(info) },
                        onDismiss = { viewModel.setShowWidgetPicker(false) }
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.widgetHostManager.startListening()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onLauncherResumed()
    }

    override fun onStop() {
        super.onStop()
        viewModel.widgetHostManager.stopListening()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.returnHome()
        }
    }

    private fun handleEffect(effect: LauncherEffect) {
        when (effect) {
            is LauncherEffect.Toast -> {
                Toast.makeText(this, effect.message, Toast.LENGTH_SHORT).show()
            }
            LauncherEffect.RequestDefaultLauncher -> {
                runCatching {
                    defaultLauncherResult.launch(viewModel.defaultLauncherHelper.createRequestDefaultLauncherIntent())
                }
            }
            LauncherEffect.OpenNotificationAccessSettings -> {
                runCatching {
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }
            }
            LauncherEffect.OpenUsageAccessSettings -> {
                runCatching {
                    startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                }
            }
            LauncherEffect.OpenAccessibilitySettings -> {
                runCatching {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
            }
            LauncherEffect.RequestCalendarPermission -> {
                calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
            }
            LauncherEffect.ExpandStatusBar -> {
                Toast.makeText(this, "Enable Accessibility Service to expand notifications via gesture", Toast.LENGTH_SHORT).show()
            }
            is LauncherEffect.BindWidget -> {
                val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, effect.appWidgetId)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, effect.provider.provider)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, effect.provider.profile)
                }
                runCatching { bindWidgetLauncher.launch(intent) }
                    .onFailure { viewModel.onWidgetAddCancelled(effect.appWidgetId) }
            }
            is LauncherEffect.ConfigureWidget -> {
                val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = effect.provider.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, effect.appWidgetId)
                }
                runCatching { configureWidgetLauncher.launch(intent) }
                    .onFailure { viewModel.onWidgetAddCancelled(effect.appWidgetId) }
            }
            is LauncherEffect.InstallUpdateApk -> {
                runCatching {
                    val file = File(effect.filePath)
                    if (file.exists()) {
                        startActivity(viewModel.appUpdateRepository.createInstallApkIntent(file))
                    } else {
                        Toast.makeText(this, "Không tìm thấy file APK vừa tải", Toast.LENGTH_SHORT).show()
                    }
                }.onFailure { err ->
                    Toast.makeText(this, "Không thể mở trình cài đặt: ${err.message}", Toast.LENGTH_SHORT).show()
                }
            }
            LauncherEffect.OpenUnknownSourcesSettings -> {
                runCatching {
                    startActivity(viewModel.appUpdateRepository.createUnknownSourcesSettingsIntent())
                }
            }
        }
    }
}
