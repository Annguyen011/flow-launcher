package com.flow.launcher.feature.home

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flow.launcher.BuildConfig
import com.flow.launcher.core.common.VietnameseTextUtils
import com.flow.launcher.core.database.SearchHistoryDao
import com.flow.launcher.core.database.SearchHistoryEntity
import com.flow.launcher.core.database.WidgetSlotEntity
import com.flow.launcher.core.platform.AppIconCache
import com.flow.launcher.core.platform.DefaultLauncherHelper
import com.flow.launcher.core.platform.FlowAccessibilityService
import com.flow.launcher.core.platform.IconPackInfo
import com.flow.launcher.core.platform.LocaleHelper
import com.flow.launcher.core.platform.SystemActionResult
import com.flow.launcher.core.platform.WallpaperContrastHelper
import com.flow.launcher.core.preferences.AppLanguageOption
import com.flow.launcher.core.preferences.AppSortOrder
import com.flow.launcher.core.preferences.CustomThemeConfig
import com.flow.launcher.core.preferences.FocusProfileConfig
import com.flow.launcher.core.preferences.FocusProfileMode
import com.flow.launcher.core.preferences.GestureAction
import com.flow.launcher.core.preferences.LauncherSettings
import com.flow.launcher.core.preferences.SettingsRepository
import com.flow.launcher.core.preferences.defaultFocusProfiles
import com.flow.launcher.feature.settings.ThemeStudioCodec
import com.flow.launcher.data.apps.AppRepository
import com.flow.launcher.data.apps.LaunchResult
import com.flow.launcher.data.notifications.NotificationRepository
import com.flow.launcher.data.settings.BackupPreview
import com.flow.launcher.data.settings.BackupRestoreManager
import com.flow.launcher.data.settings.RestoreMode
import com.flow.launcher.data.settings.RestoreResult
import com.flow.launcher.data.update.AppUpdateInfo
import com.flow.launcher.data.update.AppUpdateRepository
import com.flow.launcher.data.update.AppUpdateState
import com.flow.launcher.data.wellbeing.SystemRecentSnapshot
import com.flow.launcher.data.wellbeing.WellbeingRepository
import com.flow.launcher.data.widgets.BuiltInWidgetsRepository
import com.flow.launcher.data.widgets.GeocodingResult
import com.flow.launcher.data.widgets.WidgetHostManager
import com.flow.launcher.domain.model.AppItem
import com.flow.launcher.domain.model.AppShortcutItem
import com.flow.launcher.domain.model.AppUsageSummary
import com.flow.launcher.domain.model.BatteryStatus
import com.flow.launcher.domain.model.CalendarEventItem
import com.flow.launcher.domain.model.FolderModel
import com.flow.launcher.domain.model.LauncherNotification
import com.flow.launcher.domain.model.MediaPlaybackState
import com.flow.launcher.domain.model.WeatherData
import com.flow.launcher.domain.usecase.SearchAppsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LauncherDestination {
    HOME,
    APP_LIST,
    SEARCH,
    RECENTS,
    SETTINGS,
    ONBOARDING
}

sealed interface LauncherEffect {
    data class Toast(val message: String) : LauncherEffect
    data object RequestDefaultLauncher : LauncherEffect
    data object OpenNotificationAccessSettings : LauncherEffect
    data object OpenUsageAccessSettings : LauncherEffect
    data object OpenAccessibilitySettings : LauncherEffect
    data object RequestCalendarPermission : LauncherEffect
    data object ExpandStatusBar : LauncherEffect
    data class BindWidget(val appWidgetId: Int, val provider: AppWidgetProviderInfo) : LauncherEffect
    data class ConfigureWidget(val appWidgetId: Int, val provider: AppWidgetProviderInfo) : LauncherEffect
    data class InstallUpdateApk(val filePath: String) : LauncherEffect
    data object OpenUnknownSourcesSettings : LauncherEffect
}

@Immutable
data class LauncherUiState(
    val settings: LauncherSettings = LauncherSettings(),
    val destination: LauncherDestination = LauncherDestination.HOME,
    val allApps: List<AppItem> = emptyList(),
    val visibleApps: List<AppItem> = emptyList(),
    val favoriteApps: List<AppItem> = emptyList(),
    val suggestedApps: List<AppItem> = emptyList(),
    val recentApps: List<AppItem> = emptyList(),
    val folders: List<FolderModel> = emptyList(),
    val notificationsByPackage: Map<String, List<LauncherNotification>> = emptyMap(),
    val battery: BatteryStatus = BatteryStatus(),
    val calendarEvents: List<CalendarEventItem> = emptyList(),
    val weather: WeatherData? = null,
    val mediaState: MediaPlaybackState = MediaPlaybackState(),
    val widgetSlots: List<WidgetSlotEntity> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<AppItem> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val isDefaultLauncher: Boolean = true,
    val isWallpaperDark: Boolean = true,
    val selectedAppForMenu: AppItem? = null,
    val selectedAppShortcuts: List<AppShortcutItem> = emptyList(),
    val openFolder: FolderModel? = null,
    val showQuickPanel: Boolean = false,
    val showWidgetPicker: Boolean = false,
    val installedIconPacks: List<IconPackInfo> = emptyList(),
    val todayUsage: List<AppUsageSummary> = emptyList(),
    val citySearchResults: List<GeocodingResult> = emptyList(),
    val pinnedRecentKeys: Set<String> = emptySet(),
    val hasUsageAccessForRecentsSync: Boolean = false,
    val showSystemRecentsGuide: Boolean = false,
    val pendingDistractingApp: AppItem? = null,
    val pendingBackupPreview: BackupPreview? = null
)

@HiltViewModel
class LauncherViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val appRepository: AppRepository,
    private val settingsRepository: SettingsRepository,
    private val notificationRepository: NotificationRepository,
    val widgetHostManager: WidgetHostManager,
    private val builtInWidgetsRepository: BuiltInWidgetsRepository,
    private val wellbeingRepository: WellbeingRepository,
    val appUpdateRepository: AppUpdateRepository,
    private val backupRestoreManager: BackupRestoreManager,
    private val searchHistoryDao: SearchHistoryDao,
    private val searchAppsUseCase: SearchAppsUseCase,
    val iconCache: AppIconCache,
    val defaultLauncherHelper: DefaultLauncherHelper,
    private val wallpaperContrastHelper: WallpaperContrastHelper
) : ViewModel() {

    companion object {
        private const val KEY_PENDING_WIDGET_ID = "pending_widget_id"
        private const val KEY_PENDING_STACK_ID = "pending_widget_stack_id"
    }

    private val _destination = MutableStateFlow(LauncherDestination.HOME)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedAppForMenu = MutableStateFlow<AppItem?>(null)
    private val _selectedAppShortcuts = MutableStateFlow<List<AppShortcutItem>>(emptyList())
    private val _openFolderId = MutableStateFlow<Long?>(null)
    private val _showQuickPanel = MutableStateFlow(false)
    private val _showWidgetPicker = MutableStateFlow(false)
    private val _isDefaultLauncher = MutableStateFlow(defaultLauncherHelper.isDefaultLauncher())
    private val _iconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    private val _todayUsage = MutableStateFlow<List<AppUsageSummary>>(emptyList())
    private val _cityResults = MutableStateFlow<List<GeocodingResult>>(emptyList())
    private val _pendingDistractingApp = MutableStateFlow<AppItem?>(null)
    private val _pendingBackupPreview = MutableStateFlow<BackupPreview?>(null)
    private val _systemRecentSnapshot = MutableStateFlow(SystemRecentSnapshot())
    private val _dismissedRecentsAtMs = MutableStateFlow<Map<String, Long>>(emptyMap())
    private val _showSystemRecentsGuide = MutableStateFlow(false)
    private val _updateState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val updateState: StateFlow<AppUpdateState> = _updateState.asStateFlow()
    private var updateJob: Job? = null
    private var citySearchJob: Job? = null
    private var resumeRefreshJob: Job? = null
    private var recentsSyncJob: Job? = null
    private var lastEnvRefreshAtMs: Long = 0L
    @Volatile
    private var lastHandledSystemRecentsTs: Long = 0L
    @Volatile
    private var openedSystemRecents: Boolean = false
    @Volatile
    private var historyDismissNoteShownThisSession: Boolean = false

    // Navigation State Manager flags (P0-7: consistent Home return without breaking ActivityResult flows)
    @Volatile
    private var externalAppLaunched: Boolean = false
    @Volatile
    private var launchedFromVault: Boolean = false
    @Volatile
    private var awaitingActivityResult: Boolean = false
    @Volatile
    private var accessibilityPromptShownThisSession: Boolean = false

    val isLoadingApps: StateFlow<Boolean> = appRepository.isLoadingApps

    private val _effects = MutableSharedFlow<LauncherEffect>(extraBufferCapacity = 8)
    val effects: SharedFlow<LauncherEffect> = _effects.asSharedFlow()

    private val coreDataFlow = combine(
        settingsRepository.settingsFlow,
        appRepository.allApps,
        appRepository.folders,
        notificationRepository.notifications,
        widgetHostManager.widgetSlots
    ) { settings, apps, folders, notifs, widgets ->
        CoreBundle(settings, apps, folders, notifs, widgets)
    }

    private val widgetDataFlow = combine(
        builtInWidgetsRepository.batteryStatus,
        builtInWidgetsRepository.calendarEvents,
        builtInWidgetsRepository.weather,
        notificationRepository.mediaState,
        wallpaperContrastHelper.isWallpaperDark
    ) { battery, calendar, weather, media, wpDark ->
        WidgetBundle(battery, calendar, weather, media, wpDark)
    }

    private val uiOverlayFlow = combine(
        _destination,
        _searchQuery,
        _selectedAppForMenu,
        _selectedAppShortcuts,
        _openFolderId
    ) { dest, query, menuApp, shortcuts, folderId ->
        OverlayBundle(dest, query, menuApp, shortcuts, folderId)
    }

    private val extraUiFlow = combine(
        _showQuickPanel,
        _showWidgetPicker,
        _isDefaultLauncher,
        searchHistoryDao.observeRecent().map { list -> list.map { it.query } },
        _todayUsage
    ) { quickPanel, widgetPicker, isDefault, history, usage ->
        ExtraBundle(quickPanel, widgetPicker, isDefault, history, usage)
    }

    private val smartFlow = combine(
        _iconPacks,
        _cityResults,
        appRepository.pinnedRecentKeys,
        appRepository.observeSmartHabitKeysForNow(),
        combine(
            _pendingDistractingApp,
            _pendingBackupPreview,
            _systemRecentSnapshot,
            _dismissedRecentsAtMs,
            _showSystemRecentsGuide
        ) { d, b, sysRecents, dismissed, showGuide ->
            RecentsSyncBundle(d, b, sysRecents, dismissed, showGuide)
        }
    ) { packs, cities, pinned, habitKeys, syncBundle ->
        SmartBundle(
            packs = packs,
            cities = cities,
            pinnedRecents = pinned,
            habitKeys = habitKeys,
            pendingDistracting = syncBundle.pendingDistracting,
            pendingBackup = syncBundle.pendingBackup,
            systemRecentSnapshot = syncBundle.systemRecentSnapshot,
            dismissedRecentsAtMs = syncBundle.dismissedRecentsAtMs,
            showSystemRecentsGuide = syncBundle.showSystemRecentsGuide
        )
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        coreDataFlow,
        widgetDataFlow,
        uiOverlayFlow,
        extraUiFlow,
        smartFlow
    ) { core, widgets, overlay, extra, smart ->
        val settings = core.settings
        val effectiveDest = if (!settings.onboardingCompleted) {
            LauncherDestination.ONBOARDING
        } else {
            overlay.destination
        }

        // Unified Focus Mode active check (P0-5: consistent across Home, All Apps, Search, Suggestions, Recents, Folders)
        val focusActive = settings.focusModeEnabled ||
            settings.focusProfile == FocusProfileMode.STUDY ||
            settings.focusProfile == FocusProfileMode.WORK ||
            settings.focusProfile == FocusProfileMode.SLEEP

        val allowedApps = core.apps.filter { !it.isHidden && (!focusActive || !it.isDistracting) }

        val visibleApps = when (settings.appSortOrder) {
            AppSortOrder.ALPHABETICAL -> allowedApps.sortedBy { it.displayLabel.lowercase() }
            AppSortOrder.FREQUENCY -> allowedApps.sortedWith(
                compareByDescending<AppItem> { it.launchCount }
                    .thenBy { it.displayLabel.lowercase() }
            )
        }

        val favorites = allowedApps
            .filter { it.isFavorite }
            .sortedBy { it.favoriteOrder }
            .take(settings.maxFavoritesOnHome)

        val favIds = favorites.map { it.id }.toSet()
        val allowedById = allowedApps.associateBy { it.id }

        // Smart Home: prioritize time-of-day habit apps, then overall launch frequency
        val habitSuggestions = if (settings.smartTimeSuggestions) {
            smart.habitKeys.mapNotNull { allowedById[it] }.filter { it.id !in favIds }
        } else emptyList()
        val freqSuggestions = allowedApps
            .filter { it.id !in favIds && it.launchCount > 0 }
            .sortedByDescending { it.launchCount }
        val suggested = (habitSuggestions + freqSuggestions).distinctBy { it.id }.take(4)

        // Recents Deck 2.0 + Real Android System Sync:
        // Merges pinned cards + Flow history + Android UsageEvents foreground activity,
        // while automatically pruning apps force-stopped or destroyed in Android System Recents.
        val sysSnap = smart.systemRecentSnapshot
        val dismissedMap = smart.dismissedRecentsAtMs
        val recent = allowedApps
            .mapNotNull { app ->
                val isPinned = app.id in smart.pinnedRecents
                val isStopped = app.packageName in sysSnap.stoppedPackages
                val closedAt = sysSnap.closedPackagesAtMs[app.packageName] ?: 0L
                val dismissedAt = dismissedMap[app.packageName] ?: 0L
                val sysActiveAt = sysSnap.activePackagesLastUsedMs[app.packageName] ?: 0L

                val flowTs = if (app.lastLaunchedAt > 0L &&
                    app.lastLaunchedAt >= sysSnap.bootTimeMs &&
                    !isStopped &&
                    closedAt <= app.lastLaunchedAt
                ) {
                    app.lastLaunchedAt
                } else 0L

                val sysTs = if (sysActiveAt > 0L && !isStopped && sysActiveAt > dismissedAt && closedAt <= sysActiveAt) {
                    sysActiveAt
                } else 0L

                val effectiveTs = maxOf(flowTs, sysTs)
                if (isPinned || effectiveTs > 0L) app to effectiveTs else null
            }
            .sortedWith(
                compareByDescending<Pair<AppItem, Long>> { it.first.id in smart.pinnedRecents }
                    .thenByDescending { it.second }
            )
            .map { it.first }
            .take(12)

        val filteredFolders = core.folders.map { folder ->
            folder.copy(appKeys = folder.appKeys.filter { it in allowedById })
        }

        val hiddenPkgs = core.apps.filter { it.isHidden }.map { it.packageName }.toSet()
        com.flow.launcher.data.notifications.NotificationBridge.setHiddenConfig(
            packages = hiddenPkgs,
            autoDismissSystem = settings.autoDismissHiddenSystemNotifications
        )
        val filteredNotifs = core.notifications
            .filter { it.packageName !in hiddenPkgs }
            .filter { n ->
                settings.notificationAllowedPackages.isEmpty() ||
                    n.packageName in settings.notificationAllowedPackages
            }
            .groupBy { it.packageName }

        // Search strictly uses Focus-filtered allowedApps (never leaks hidden or Focus-blocked apps!)
        val searchResults = if (overlay.destination == LauncherDestination.SEARCH) {
            searchAppsUseCase(allowedApps, overlay.searchQuery, includeHidden = false)
        } else emptyList()

        val openFolder = overlay.openFolderId?.let { fid -> filteredFolders.firstOrNull { it.id == fid } }

        LauncherUiState(
            settings = settings,
            destination = effectiveDest,
            allApps = core.apps,
            visibleApps = visibleApps,
            favoriteApps = favorites,
            suggestedApps = suggested,
            recentApps = recent,
            folders = filteredFolders,
            notificationsByPackage = filteredNotifs,
            battery = widgets.battery,
            calendarEvents = widgets.calendar,
            weather = widgets.weather,
            mediaState = widgets.media,
            widgetSlots = core.widgets,
            searchQuery = overlay.searchQuery,
            searchResults = searchResults,
            searchHistory = extra.history,
            isDefaultLauncher = extra.isDefault,
            isWallpaperDark = widgets.wpDark,
            selectedAppForMenu = overlay.menuApp,
            selectedAppShortcuts = overlay.shortcuts,
            openFolder = openFolder,
            showQuickPanel = extra.quickPanel,
            showWidgetPicker = extra.widgetPicker,
            installedIconPacks = smart.packs,
            todayUsage = extra.usage,
            citySearchResults = smart.cities,
            pinnedRecentKeys = smart.pinnedRecents,
            hasUsageAccessForRecentsSync = sysSnap.hasUsageAccess,
            showSystemRecentsGuide = smart.showSystemRecentsGuide,
            pendingDistractingApp = smart.pendingDistracting,
            pendingBackupPreview = smart.pendingBackup
        )
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.Eagerly, LauncherUiState())

    init {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { s ->
                val effectivePreset = s.effectiveForActiveProfile().themePreset
                iconCache.setIconShape(s.iconShape)
                iconCache.setThemeStyle(effectivePreset, s.useThemeIcons, s.smartIconStyle)
                iconCache.setIconPack(s.iconPackPackage)
                if (s.showWeatherWidget) {
                    builtInWidgetsRepository.refreshWeather(s.weatherCity, s.weatherLat, s.weatherLon)
                }
                if (s.showCalendarWidget) {
                    builtInWidgetsRepository.refreshCalendarEvents()
                }
            }
        }
        // One-time migration for existing installs upgrading to v1.2.2+:
        // Switch default Multi action to REAL Android System Recents so closing apps truly closes OS tasks.
        viewModelScope.launch {
            val current = settingsRepository.getCurrent()
            if (!current.recentsPolicyMigratedV2) {
                settingsRepository.update {
                    it.copy(
                        preferSystemRecents = true,
                        clearRecentsOnSystemOverviewReturn = true,
                        recentsPolicyMigratedV2 = true
                    )
                }
            }
            // Automatically purge any already-installed or leftover downloaded update APKs to save storage!
            appUpdateRepository.cleanupDownloadedUpdates(onlyOlderOrEqualToVersion = BuildConfig.VERSION_NAME)
            // Quietly auto-check GitHub Releases at most once every 24 hours if enabled
            val now = System.currentTimeMillis()
            if (current.autoCheckUpdates && (now - current.lastUpdateCheckAtMs) >= 24L * 60L * 60L * 1000L) {
                delay(3_500L)
                checkForAppUpdate(silent = true)
            }
        }
        refreshEnvironmentState()
    }

    private var iconPacksLoaded = false

    fun refreshEnvironmentState(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastEnvRefreshAtMs < 15_000L) return
        lastEnvRefreshAtMs = now
        resumeRefreshJob?.cancel()
        resumeRefreshJob = viewModelScope.launch {
            // Defer non-critical wake-up IPC so the first frames after unlocking/resuming stay 100% stutter-free!
            if (!force) delay(250)
            val isDefault = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                defaultLauncherHelper.isDefaultLauncher()
            }
            if (_isDefaultLauncher.value != isDefault) {
                _isDefaultLauncher.value = isDefault
            }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                wallpaperContrastHelper.refresh()
            }
            if (!iconPacksLoaded) {
                iconPacksLoaded = true
                _iconPacks.value = iconCache.loadInstalledIconPacks()
            }
            val s = settingsRepository.getCurrent()
            builtInWidgetsRepository.refreshBattery()
            if (s.showCalendarWidget) builtInWidgetsRepository.refreshCalendarEvents()
            if (s.showWeatherWidget) {
                builtInWidgetsRepository.refreshWeather(s.weatherCity, s.weatherLat, s.weatherLon)
            }
            if (wellbeingRepository.hasUsageStatsPermission() && _destination.value == LauncherDestination.SETTINGS) {
                _todayUsage.value = wellbeingRepository.loadTodayUsage(appRepository.allApps.value)
            }
        }
    }

    fun markAwaitingActivityResult(awaiting: Boolean = true) {
        awaitingActivityResult = awaiting
    }

    fun refreshAppList() {
        appRepository.refreshInstalledApps()
        _effects.tryEmit(LauncherEffect.Toast("Refreshing installed apps..."))
    }

    /**
     * Called from MainActivity.onResume().
     * Cleanly restores Home (or keeps App List if user enabled returnToPreviousScreenAfterApp)
     * after returning from an external app, without breaking Settings/Permission/Widget result flows.
     */
    fun onLauncherResumed() {
        if (awaitingActivityResult) {
            awaitingActivityResult = false
            refreshEnvironmentState(force = true)
            syncRecentsWithSystem(notifyToast = false)
            // If user just returned from granting "Install Unknown Apps" permission, continue APK installation immediately!
            val pendingUpdate = _updateState.value
            if (pendingUpdate is AppUpdateState.NeedsInstallPermission &&
                appUpdateRepository.canRequestPackageInstalls()
            ) {
                _updateState.value = AppUpdateState.ReadyToInstall(
                    info = pendingUpdate.info,
                    apkFilePath = pendingUpdate.apkFilePath,
                    signatureMatchesCurrent = true
                )
                _effects.tryEmit(LauncherEffect.InstallUpdateApk(pendingUpdate.apkFilePath))
            }
            return
        }
        if (externalAppLaunched) {
            val fromVault = launchedFromVault
            externalAppLaunched = false
            launchedFromVault = false
            val keepPrevious = !fromVault &&
                uiState.value.settings.returnToPreviousScreenAfterApp &&
                _destination.value == LauncherDestination.APP_LIST
            if (!keepPrevious) {
                returnHome()
            } else {
                _selectedAppForMenu.value = null
                _openFolderId.value = null
                _showQuickPanel.value = false
            }
        }
        refreshEnvironmentState(force = false)
        builtInWidgetsRepository.refreshBattery()
        com.flow.launcher.data.notifications.FlowNotificationListenerService.refreshLiveState()
        if (openedSystemRecents) {
            openedSystemRecents = false
            if (uiState.value.settings.clearRecentsOnSystemOverviewReturn) {
                clearNonPinnedRecentsKeepingMedia()
            }
        }
        syncRecentsWithSystem(notifyToast = false, followUpForOemBuffer = true)
    }

    private fun clearNonPinnedRecentsKeepingMedia() {
        viewModelScope.launch {
            val currentApps = appRepository.allApps.value
            val pinned = uiState.value.pinnedRecentKeys
            val activeMediaPkg = uiState.value.mediaState.takeIf { it.hasActiveMedia }?.packageName.orEmpty()
            val now = System.currentTimeMillis()
            val dismissedUpdates = currentApps
                .filter { it.id !in pinned && it.packageName != activeMediaPkg }
                .associate { it.packageName to now }
            if (dismissedUpdates.isNotEmpty()) {
                _dismissedRecentsAtMs.value = _dismissedRecentsAtMs.value + dismissedUpdates
            }
            for (app in currentApps) {
                if (app.lastLaunchedAt > 0L && app.id !in pinned && app.packageName != activeMediaPkg) {
                    appRepository.dismissRecentApp(app.id, alsoUnpin = false)
                }
            }
        }
    }

    /**
     * Synchronizes Flow's Multi bar & Recents Deck with Android OS signals:
     * - Prunes pre-reboot ghost entries via boot timestamp (zero extra permissions)
     * - Detects force-stopped / OEM-frozen apps via FLAG_STOPPED (zero extra permissions)
     * - Detects apps opened outside Flow & direct return from OEM/itelOS System Recents via UsageEvents
     * - Runs an optional 650ms follow-up pass to catch Transsion/itelOS UsageStatsManager buffer flush.
     */
    fun syncRecentsWithSystem(notifyToast: Boolean = false, followUpForOemBuffer: Boolean = false) {
        recentsSyncJob?.cancel()
        recentsSyncJob = viewModelScope.launch {
            val snap = runRecentsSyncPass(notifyToast = notifyToast)
            // Only schedule 650ms OEM buffer follow-up if Usage Access is actually enabled (avoids idle wakeups!)
            if (followUpForOemBuffer && snap.hasUsageAccess) {
                delay(650L)
                runRecentsSyncPass(notifyToast = false)
            }
        }
    }

    private suspend fun runRecentsSyncPass(notifyToast: Boolean): SystemRecentSnapshot {
        val currentApps = appRepository.allApps.value
        val pinned = uiState.value.pinnedRecentKeys
        val settings = settingsRepository.getCurrent()
        val activeMediaPkg = uiState.value.mediaState.takeIf { it.hasActiveMedia }?.packageName.orEmpty()
        val candidates = currentApps
            .filter { it.lastLaunchedAt > 0L || it.id in pinned }
            .map { it.packageName }
            .toSet()

        val snap = wellbeingRepository.querySystemRecentSnapshot(candidates)
        _systemRecentSnapshot.value = snap

        // Prune non-pinned apps from Flow DB if launched before last boot or force-stopped by OS/OEM
        for (app in currentApps) {
            if (app.lastLaunchedAt <= 0L || app.id in pinned) continue
            val isPreBoot = snap.bootTimeMs > 0L && app.lastLaunchedAt < snap.bootTimeMs
            val isStopped = app.packageName in snap.stoppedPackages
            val destroyedAfterLaunch = (snap.closedPackagesAtMs[app.packageName] ?: 0L) > app.lastLaunchedAt
            if (isPreBoot || isStopped || destroyedAfterLaunch) {
                appRepository.dismissRecentApp(app.id, alsoUnpin = false)
            }
        }

        // Optional itelOS / OEM sync: when user returns directly from System Recents Overview
        // (e.g. after tapping Clear All in itelOS Recents), clear non-pinned history while keeping active media.
        if (settings.clearRecentsOnSystemOverviewReturn &&
            snap.returnedDirectlyFromSystemRecents &&
            snap.systemRecentsTimestampMs > lastHandledSystemRecentsTs
        ) {
            lastHandledSystemRecentsTs = snap.systemRecentsTimestampMs
            val dismissStamp = snap.systemRecentsTimestampMs
            val dismissedUpdates = currentApps
                .filter { it.id !in pinned && it.packageName != activeMediaPkg }
                .filter { it.lastLaunchedAt > 0L || it.packageName in snap.activePackagesLastUsedMs }
                .associate { it.packageName to dismissStamp }
            if (dismissedUpdates.isNotEmpty()) {
                _dismissedRecentsAtMs.value = _dismissedRecentsAtMs.value + dismissedUpdates
            }
            for (app in currentApps) {
                if (app.lastLaunchedAt > 0L && app.id !in pinned && app.packageName != activeMediaPkg) {
                    appRepository.dismissRecentApp(app.id, alsoUnpin = false)
                }
            }
        }

        if (notifyToast) {
            val msg = if (snap.hasUsageAccess) {
                "Đã đồng bộ trạng thái app từ Android"
            } else {
                "Đã kiểm tra app đã buộc dừng (bật Usage Access để đồng bộ đầy đủ)"
            }
            _effects.tryEmit(LauncherEffect.Toast(msg))
        }
        return snap
    }

    fun navigateTo(dest: LauncherDestination) {
        _destination.value = dest
        if (dest == LauncherDestination.RECENTS) {
            syncRecentsWithSystem(notifyToast = false)
        }
        if (dest != LauncherDestination.SEARCH) {
            _searchQuery.value = ""
        }
        _showQuickPanel.value = false
        _openFolderId.value = null
    }

    fun openRecentsPreferred() {
        if (uiState.value.settings.preferSystemRecents) {
            openSystemRecents()
        } else {
            navigateTo(LauncherDestination.RECENTS)
        }
    }

    fun openFlowRecentsHistory() {
        _showSystemRecentsGuide.value = false
        navigateTo(LauncherDestination.RECENTS)
    }

    fun dismissSystemRecentsGuide() {
        _showSystemRecentsGuide.value = false
    }

    fun returnHome() {
        _selectedAppForMenu.value = null
        _openFolderId.value = null
        _showQuickPanel.value = false
        _showWidgetPicker.value = false
        _pendingDistractingApp.value = null
        _searchQuery.value = ""
        if (uiState.value.settings.onboardingCompleted) {
            _destination.value = LauncherDestination.HOME
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        if (uiState.value.settings.autoOpenSingleResult && query.trim().length >= 2) {
            // Strictly use Focus & Hidden filtered visibleApps (never auto-open hidden or blocked apps!)
            val matches = searchAppsUseCase(uiState.value.visibleApps, query, includeHidden = false)
            if (matches.size == 1) {
                launchApp(matches.first(), fromSearch = true)
            }
        }
    }

    fun launchApp(
        app: AppItem,
        fromSearch: Boolean = false,
        bypassFocusConfirm: Boolean = false,
        fromVault: Boolean = false
    ): Boolean {
        val s = uiState.value.settings
        val focusActive = s.focusModeEnabled ||
            s.focusProfile == FocusProfileMode.STUDY ||
            s.focusProfile == FocusProfileMode.WORK ||
            s.focusProfile == FocusProfileMode.SLEEP
        if (!fromVault && focusActive && app.isDistracting && !bypassFocusConfirm) {
            _pendingDistractingApp.value = app
            return false
        }
        _pendingDistractingApp.value = null

        if (fromSearch && _searchQuery.value.isNotBlank() && s.enableSearchHistory && !app.isHidden) {
            val q = _searchQuery.value.trim()
            viewModelScope.launch {
                searchHistoryDao.upsert(SearchHistoryEntity(q, System.currentTimeMillis()))
            }
        }
        if (!app.isHidden && s.showUsageReminders && wellbeingRepository.hasUsageStatsPermission()) {
            val usage = _todayUsage.value.firstOrNull { it.packageName == app.packageName }
            if (usage != null && usage.isOverGoal) {
                _effects.tryEmit(
                    LauncherEffect.Toast("${app.displayLabel}: ${usage.totalMinutesToday}m / ${usage.dailyGoalMinutes}m")
                )
            }
        }
        return when (val res = appRepository.launchApp(app)) {
            LaunchResult.Success -> {
                externalAppLaunched = true
                launchedFromVault = fromVault
                _selectedAppForMenu.value = null
                _openFolderId.value = null
                if (fromVault) {
                    returnHome()
                }
                true
            }
            is LaunchResult.Failure -> {
                _effects.tryEmit(LauncherEffect.Toast(res.reason))
                false
            }
        }
    }

    fun dismissDistractingConfirm() {
        _pendingDistractingApp.value = null
    }

    fun togglePinRecent(app: AppItem) {
        val pinned = app.id in uiState.value.pinnedRecentKeys
        viewModelScope.launch { appRepository.togglePinRecent(app.id, pinned) }
    }

    fun openAppMenu(app: AppItem) {
        _selectedAppForMenu.value = app
        _selectedAppShortcuts.value = emptyList()
        viewModelScope.launch {
            _selectedAppShortcuts.value = appRepository.getAppShortcuts(app)
        }
    }

    fun dismissAppMenu() {
        _selectedAppForMenu.value = null
        _selectedAppShortcuts.value = emptyList()
    }

    fun launchShortcut(shortcut: AppShortcutItem) {
        appRepository.launchShortcut(shortcut)
        dismissAppMenu()
    }

    fun openAppInfo(app: AppItem) {
        val ok = appRepository.openAppInfo(app)
        if (!ok) {
            _effects.tryEmit(LauncherEffect.Toast("Cannot open Android App Info for ${app.displayLabel}"))
        }
        dismissAppMenu()
    }

    fun requestUninstall(app: AppItem) {
        appRepository.requestUninstall(app)
        dismissAppMenu()
    }

    fun toggleFavorite(app: AppItem) {
        viewModelScope.launch { appRepository.toggleFavorite(app) }
    }

    fun reorderFavorites(orderedKeys: List<String>) {
        viewModelScope.launch { appRepository.reorderFavorites(orderedKeys) }
    }

    fun renameApp(app: AppItem, newName: String?) {
        viewModelScope.launch { appRepository.renameApp(app.id, newName) }
    }

    fun setAppHidden(app: AppItem, hidden: Boolean) {
        viewModelScope.launch { appRepository.setAppHidden(app.id, hidden) }
        dismissAppMenu()
    }

    fun setAppDistracting(app: AppItem, distracting: Boolean) {
        viewModelScope.launch { appRepository.setAppDistracting(app.id, distracting) }
    }

    fun dismissRecentApp(app: AppItem, alsoUnpin: Boolean = true) {
        _dismissedRecentsAtMs.value = _dismissedRecentsAtMs.value + (app.packageName to System.currentTimeMillis())
        viewModelScope.launch {
            appRepository.dismissRecentApp(app.id, alsoUnpin = alsoUnpin)
        }
        if (!historyDismissNoteShownThisSession) {
            historyDismissNoteShownThisSession = true
            _effects.tryEmit(
                LauncherEffect.Toast("Đã xóa khỏi lịch sử Flow (để tắt hẳn khỏi máy hãy dùng Đa nhiệm hệ thống hoặc nút ⏻)")
            )
        }
    }

    fun clearAllRecents(includePinned: Boolean = false) {
        val now = System.currentTimeMillis()
        val pinned = uiState.value.pinnedRecentKeys
        val dismissedUpdates = uiState.value.recentApps
            .filter { includePinned || it.id !in pinned }
            .associate { it.packageName to now }
        _dismissedRecentsAtMs.value = _dismissedRecentsAtMs.value + dismissedUpdates
        val hadPinned = pinned.isNotEmpty()
        viewModelScope.launch {
            appRepository.clearAllRecentApps(includePinned = includePinned)
            val msg = if (!includePinned && hadPinned) {
                "Removed history (pinned apps kept)"
            } else {
                "Cleared Flow recent history"
            }
            _effects.tryEmit(LauncherEffect.Toast(msg))
        }
    }

    fun openSystemRecents() {
        when (FlowAccessibilityService.openRecentsResult()) {
            SystemActionResult.SUCCESS -> {
                _showSystemRecentsGuide.value = false
                openedSystemRecents = true
            }
            SystemActionResult.SERVICE_NOT_CONNECTED -> {
                _showSystemRecentsGuide.value = true
            }
            SystemActionResult.ACTION_REJECTED -> {
                _effects.tryEmit(
                    LauncherEffect.Toast("Máy đang chặn mở Đa nhiệm qua Accessibility — hãy vuốt từ cạnh dưới màn hình để đóng app thật.")
                )
            }
        }
    }

    fun createFolder(name: String, initialAppKey: String? = null) {
        viewModelScope.launch {
            val id = appRepository.createFolder(name)
            if (initialAppKey != null) {
                appRepository.addAppToFolder(id, initialAppKey)
            }
        }
    }

    fun addAppToFolder(folderId: Long, appKey: String) {
        viewModelScope.launch { appRepository.addAppToFolder(folderId, appKey) }
    }

    fun removeAppFromFolder(folderId: Long, appKey: String) {
        viewModelScope.launch { appRepository.removeAppFromFolder(folderId, appKey) }
    }

    fun deleteFolder(folderId: Long) {
        viewModelScope.launch {
            appRepository.deleteFolder(folderId)
            if (_openFolderId.value == folderId) _openFolderId.value = null
        }
    }

    fun openFolder(folderId: Long?) {
        _openFolderId.value = folderId
    }

    fun toggleQuickPanel(show: Boolean = !_showQuickPanel.value) {
        _showQuickPanel.value = show
    }

    fun setShowWidgetPicker(show: Boolean) {
        _showWidgetPicker.value = show
    }

    fun clearSearchHistory() {
        viewModelScope.launch { searchHistoryDao.clearAll() }
    }

    // Notifications & Media
    fun hasNotificationAccess(): Boolean = notificationRepository.hasNotificationAccess()
    fun openNotification(n: LauncherNotification) = notificationRepository.openNotification(n)
    fun dismissNotification(n: LauncherNotification) = notificationRepository.dismissNotification(n)
    fun replyNotification(n: LauncherNotification, text: String) {
        val ok = notificationRepository.sendDirectReply(n, text)
        if (!ok) _effects.tryEmit(LauncherEffect.Toast("Reply failed"))
    }

    fun mediaPlayPause() = notificationRepository.mediaPlayPause()
    fun mediaNext() = notificationRepository.mediaNext()
    fun mediaPrevious() = notificationRepository.mediaPrevious()

    // Gestures
    fun executeGesture(action: GestureAction) {
        when (action) {
            GestureAction.NONE -> Unit
            GestureAction.OPEN_RECENTS -> openRecentsPreferred()
            GestureAction.OPEN_FLOW_RECENTS -> navigateTo(LauncherDestination.RECENTS)
            GestureAction.OPEN_SYSTEM_RECENTS -> openSystemRecents()
            GestureAction.OPEN_SEARCH -> navigateTo(LauncherDestination.SEARCH)
            GestureAction.OPEN_APP_LIST -> navigateTo(LauncherDestination.APP_LIST)
            GestureAction.OPEN_QUICK_PANEL -> toggleQuickPanel(true)
            GestureAction.OPEN_SETTINGS -> navigateTo(LauncherDestination.SETTINGS)
            GestureAction.EXPAND_NOTIFICATIONS -> {
                if (!FlowAccessibilityService.expandNotifications()) {
                    _effects.tryEmit(LauncherEffect.ExpandStatusBar)
                }
            }
            GestureAction.LOCK_SCREEN -> {
                if (!FlowAccessibilityService.lockScreen()) {
                    _effects.tryEmit(LauncherEffect.OpenAccessibilitySettings)
                }
            }
            GestureAction.TOGGLE_FOCUS_MODE -> {
                updateSettings { it.copy(focusModeEnabled = !it.focusModeEnabled) }
            }
        }
    }

    // Settings
    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch { settingsRepository.update(transform) }
    }

    fun setLanguage(option: AppLanguageOption) {
        updateSettings { it.copy(language = option) }
        LocaleHelper.applyLanguage(option)
    }

    fun completeOnboarding() {
        updateSettings { it.copy(onboardingCompleted = true) }
        _destination.value = LauncherDestination.HOME
    }

    fun resetSettingsToDefaults() {
        viewModelScope.launch {
            settingsRepository.resetToDefaults()
            _effects.tryEmit(LauncherEffect.Toast("Settings reset to defaults"))
        }
    }

    // Widgets (P0-8: SavedStateHandle preserves pending widgetId & stackId across Activity recreation/process death)
    fun getPendingWidgetId(): Int = savedStateHandle[KEY_PENDING_WIDGET_ID] ?: AppWidgetManager.INVALID_APPWIDGET_ID
    fun getPendingWidgetStackId(): Int = savedStateHandle[KEY_PENDING_STACK_ID] ?: 0

    fun clearPendingWidget() {
        savedStateHandle[KEY_PENDING_WIDGET_ID] = AppWidgetManager.INVALID_APPWIDGET_ID
        savedStateHandle[KEY_PENDING_STACK_ID] = 0
    }

    fun onWidgetProviderSelected(info: AppWidgetProviderInfo, stackId: Int = 0) {
        _showWidgetPicker.value = false
        val id = widgetHostManager.allocateWidgetId()
        savedStateHandle[KEY_PENDING_WIDGET_ID] = id
        savedStateHandle[KEY_PENDING_STACK_ID] = stackId
        if (widgetHostManager.tryBindWidget(id, info)) {
            onWidgetBound(id, info, stackId)
        } else {
            _effects.tryEmit(LauncherEffect.BindWidget(id, info))
        }
    }

    fun onWidgetBound(appWidgetId: Int, info: AppWidgetProviderInfo?, stackId: Int = getPendingWidgetStackId()) {
        if (info?.configure != null) {
            savedStateHandle[KEY_PENDING_WIDGET_ID] = appWidgetId
            savedStateHandle[KEY_PENDING_STACK_ID] = stackId
            _effects.tryEmit(LauncherEffect.ConfigureWidget(appWidgetId, info))
        } else {
            clearPendingWidget()
            viewModelScope.launch { widgetHostManager.saveWidgetSlot(appWidgetId, stackId) }
        }
    }

    fun onWidgetConfigured(appWidgetId: Int, stackId: Int = getPendingWidgetStackId()) {
        clearPendingWidget()
        viewModelScope.launch { widgetHostManager.saveWidgetSlot(appWidgetId, stackId) }
    }

    fun onWidgetAddCancelled(appWidgetId: Int) {
        clearPendingWidget()
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            widgetHostManager.deleteWidgetId(appWidgetId)
        }
    }

    fun resizeWidget(appWidgetId: Int, heightDp: Int) {
        viewModelScope.launch { widgetHostManager.resizeWidgetSlot(appWidgetId, heightDp) }
    }

    fun removeWidget(appWidgetId: Int) {
        viewModelScope.launch { widgetHostManager.removeWidgetSlot(appWidgetId) }
    }

    // Weather city search with 300ms debounce & cancellation of stale requests (P1-1)
    fun searchWeatherCity(query: String) {
        citySearchJob?.cancel()
        citySearchJob = viewModelScope.launch {
            delay(300L)
            _cityResults.value = builtInWidgetsRepository.searchCity(query)
        }
    }

    fun selectWeatherCity(city: GeocodingResult) {
        _cityResults.value = emptyList()
        val display = listOfNotNull(city.name, city.country).joinToString(", ")
        updateSettings {
            it.copy(
                weatherCity = display,
                weatherLat = city.latitude,
                weatherLon = city.longitude,
                showWeatherWidget = true
            )
        }
        viewModelScope.launch {
            builtInWidgetsRepository.refreshWeather(display, city.latitude, city.longitude, force = true)
        }
    }

    // Wellbeing
    fun hasUsagePermission(): Boolean = wellbeingRepository.hasUsageStatsPermission()
    fun hasCalendarPermission(): Boolean = builtInWidgetsRepository.hasCalendarPermission()
    fun isAccessibilityEnabled(): Boolean = FlowAccessibilityService.isEnabled()

    fun setDailyUsageGoal(packageName: String, minutes: Int) {
        viewModelScope.launch {
            wellbeingRepository.setDailyGoal(packageName, minutes)
            _todayUsage.value = wellbeingRepository.loadTodayUsage(appRepository.allApps.value)
        }
    }

    // Backup & Restore
    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val res = backupRestoreManager.exportToUri(uri)
            if (res.isSuccess) {
                _effects.tryEmit(LauncherEffect.Toast("Backup exported successfully"))
            } else {
                _effects.tryEmit(LauncherEffect.Toast("Export failed: ${res.exceptionOrNull()?.message}"))
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val previewRes = backupRestoreManager.previewFromUri(uri)
            if (previewRes.isSuccess) {
                _pendingBackupPreview.value = previewRes.getOrNull()
            } else {
                _effects.tryEmit(
                    LauncherEffect.Toast("Invalid backup: ${previewRes.exceptionOrNull()?.message}")
                )
            }
        }
    }

    fun dismissBackupPreview() {
        _pendingBackupPreview.value = null
    }

    fun confirmRestoreBackup(mode: RestoreMode) {
        val preview = _pendingBackupPreview.value ?: return
        _pendingBackupPreview.value = null
        val installedKeys = uiState.value.allApps.map { it.id }.toSet()
        viewModelScope.launch {
            when (val res = backupRestoreManager.importFromJson(preview.rawJson, mode, installedKeys)) {
                is RestoreResult.Success -> {
                    _effects.tryEmit(
                        LauncherEffect.Toast(
                            "Restored ${res.favoritesCount} favorites & ${res.foldersCount} folders. Re-add widgets or grant permissions if needed."
                        )
                    )
                }
                is RestoreResult.Failure -> {
                    _effects.tryEmit(LauncherEffect.Toast("Restore failed: ${res.reason}"))
                }
            }
        }
    }

    fun cycleFocusProfile() {
        val modes = FocusProfileMode.entries
        val current = uiState.value.settings.focusProfile
        val next = modes[(modes.indexOf(current) + 1) % modes.size]
        updateSettings { it.copy(focusProfile = next) }
    }

    fun saveFocusProfileConfig(mode: FocusProfileMode, config: FocusProfileConfig) {
        updateSettings { current ->
            val merged = (defaultFocusProfiles() + current.focusProfiles).toMutableMap()
            merged[mode] = config
            current.copy(focusProfiles = merged)
        }
        _effects.tryEmit(LauncherEffect.Toast("Focus profile saved"))
    }

    suspend fun searchAppShortcuts(query: String, candidates: List<AppItem>): List<AppShortcutItem> {
        val norm = VietnameseTextUtils.normalize(query).trim()
        if (norm.length < 2) return emptyList()
        val results = mutableListOf<AppShortcutItem>()
        for (app in candidates.take(6)) {
            val shortcuts = appRepository.getAppShortcuts(app)
            for (sc in shortcuts) {
                if (VietnameseTextUtils.normalize(sc.shortLabel).contains(norm) ||
                    VietnameseTextUtils.normalize(sc.longLabel).contains(norm)
                ) {
                    results += sc
                    if (results.size >= 5) return results
                }
            }
        }
        return results
    }

    fun exportThemeConfig(context: android.content.Context, uri: Uri, config: CustomThemeConfig) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val res = runCatching {
                val payload = ThemeStudioCodec.encode(config)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot open output stream")
            }
            if (res.isSuccess) {
                _effects.tryEmit(LauncherEffect.Toast("Theme exported"))
            } else {
                _effects.tryEmit(LauncherEffect.Toast("Theme export failed: ${res.exceptionOrNull()?.message}"))
            }
        }
    }

    fun importThemeConfig(context: android.content.Context, uri: Uri) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val res = runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                    val bytes = input.readBytes()
                    require(bytes.size <= 64 * 1024) { "Theme file exceeds 64 KB" }
                    String(bytes, Charsets.UTF_8)
                } ?: error("Cannot read theme file")
                ThemeStudioCodec.decode(raw).getOrThrow()
            }
            val parsed = res.getOrNull()
            if (parsed != null) {
                updateSettings {
                    it.copy(
                        useCustomTheme = true,
                        customTheme = parsed,
                        smartIconStyle = parsed.iconStyle,
                        iconShape = parsed.iconShape
                    )
                }
                _effects.tryEmit(LauncherEffect.Toast("Theme imported: ${parsed.name}"))
            } else {
                _effects.tryEmit(LauncherEffect.Toast("Invalid theme file: ${res.exceptionOrNull()?.message}"))
            }
        }
    }

    fun requestDefaultLauncher() = _effects.tryEmit(LauncherEffect.RequestDefaultLauncher)
    fun openNotificationAccess() = _effects.tryEmit(LauncherEffect.OpenNotificationAccessSettings)
    fun openUsageAccess() = _effects.tryEmit(LauncherEffect.OpenUsageAccessSettings)
    fun openAccessibilitySettings() = _effects.tryEmit(LauncherEffect.OpenAccessibilitySettings)
    fun requestCalendarPermission() = _effects.tryEmit(LauncherEffect.RequestCalendarPermission)

    /**
     * Decodes a user-selected image URI safely on IO, center-crops to a crisp 256x256 square,
     * and stores it in app-private storage so it persists cleanly across reboots without storage permissions.
     */
    fun saveUserAvatar(context: Context, sourceUri: Uri) {
        viewModelScope.launch {
            val savedPath = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val cr = context.contentResolver
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    cr.openInputStream(sourceUri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                    val rawW = bounds.outWidth
                    val rawH = bounds.outHeight
                    if (rawW <= 0 || rawH <= 0) return@runCatching null

                    var sample = 1
                    val target = 256
                    while (rawW / (sample * 2) >= target && rawH / (sample * 2) >= target) {
                        sample *= 2
                    }
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    val decoded = cr.openInputStream(sourceUri)?.use {
                        BitmapFactory.decodeStream(it, null, opts)
                    } ?: return@runCatching null

                    val side = min(decoded.width, decoded.height)
                    val x = (decoded.width - side) / 2
                    val y = (decoded.height - side) / 2
                    val cropped = Bitmap.createBitmap(decoded, x, y, side, side)
                    if (cropped != decoded) decoded.recycle()
                    val scaled = if (side != target) {
                        Bitmap.createScaledBitmap(cropped, target, target, true).also {
                            if (it != cropped) cropped.recycle()
                        }
                    } else cropped

                    val outFile = File(context.filesDir, "user_avatar.jpg")
                    FileOutputStream(outFile).use { fos ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                    }
                    scaled.recycle()
                    outFile.absolutePath
                }.getOrNull()
            }
            if (savedPath != null) {
                updateSettings {
                    it.copy(
                        userAvatarPath = savedPath,
                        userAvatarUpdatedAt = System.currentTimeMillis()
                    )
                }
                _effects.tryEmit(LauncherEffect.Toast("Đã cập nhật ảnh đại diện"))
            } else {
                _effects.tryEmit(LauncherEffect.Toast("Không thể đọc ảnh đã chọn"))
            }
        }
    }

    fun clearUserAvatar(context: Context) {
        viewModelScope.launch {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { File(context.filesDir, "user_avatar.jpg").delete() }
            }
            updateSettings { it.copy(userAvatarPath = "", userAvatarUpdatedAt = 0L) }
            _effects.tryEmit(LauncherEffect.Toast("Đã đặt lại ảnh đại diện"))
        }
    }

    /**
     * Checks GitHub Releases for a newer signed Flow Launcher APK.
     * When silent=true (auto-check), only surfaces UI if a genuinely newer version is found.
     */
    fun checkForAppUpdate(silent: Boolean = false) {
        if (_updateState.value is AppUpdateState.Checking || _updateState.value is AppUpdateState.Downloading) return
        updateJob?.cancel()
        updateJob = viewModelScope.launch {
            if (!silent) {
                _updateState.value = AppUpdateState.Checking
            }
            val result = appUpdateRepository.checkForUpdate(BuildConfig.VERSION_NAME)
            settingsRepository.update { it.copy(lastUpdateCheckAtMs = System.currentTimeMillis()) }
            when (result) {
                is AppUpdateState.UpdateAvailable -> {
                    _updateState.value = result
                }
                is AppUpdateState.UpToDate -> {
                    if (!silent) {
                        _updateState.value = result
                        _effects.tryEmit(
                            LauncherEffect.Toast("Bạn đang dùng phiên bản mới nhất (v${BuildConfig.VERSION_NAME})")
                        )
                    }
                }
                is AppUpdateState.Error -> {
                    if (!silent) {
                        _updateState.value = result
                    }
                }
                else -> Unit
            }
        }
    }

    /**
     * Downloads the signed release APK, verifies its SHA-256 checksum & signing compatibility,
     * and launches Android's system package installer directly.
     */
    fun downloadAndInstallUpdate(info: AppUpdateInfo) {
        if (_updateState.value is AppUpdateState.Downloading) return
        updateJob?.cancel()
        updateJob = viewModelScope.launch {
            _updateState.value = AppUpdateState.Downloading(info, 0, 0L, info.assetSizeBytes)
            val result = appUpdateRepository.downloadAndVerifyUpdate(info) { pct, dl, total ->
                _updateState.value = AppUpdateState.Downloading(info, pct, dl, total)
            }
            _updateState.value = result
            if (result is AppUpdateState.ReadyToInstall && result.signatureMatchesCurrent) {
                installDownloadedApk(result.info, result.apkFilePath)
            }
        }
    }

    fun installDownloadedApk(info: AppUpdateInfo, apkFilePath: String) {
        if (!appUpdateRepository.canRequestPackageInstalls()) {
            _updateState.value = AppUpdateState.NeedsInstallPermission(info, apkFilePath)
            markAwaitingActivityResult(true)
            _effects.tryEmit(LauncherEffect.OpenUnknownSourcesSettings)
        } else {
            markAwaitingActivityResult(true)
            _effects.tryEmit(LauncherEffect.InstallUpdateApk(apkFilePath))
        }
    }

    fun refreshWeatherNow() {
        viewModelScope.launch {
            val s = settingsRepository.getCurrent()
            builtInWidgetsRepository.refreshWeather(s.weatherCity, s.weatherLat, s.weatherLon, force = true)
            _effects.tryEmit(LauncherEffect.Toast("Đang cập nhật thời tiết (${s.weatherCity})..."))
        }
    }

    fun dismissUpdateDialog() {
        val current = _updateState.value
        if (current is AppUpdateState.Downloading) {
            updateJob?.cancel()
        }
        _updateState.value = AppUpdateState.Idle
        viewModelScope.launch {
            appUpdateRepository.cleanupDownloadedUpdates(onlyOlderOrEqualToVersion = null)
        }
    }
}

private data class CoreBundle(
    val settings: LauncherSettings,
    val apps: List<AppItem>,
    val folders: List<FolderModel>,
    val notifications: List<LauncherNotification>,
    val widgets: List<WidgetSlotEntity>
)

private data class WidgetBundle(
    val battery: BatteryStatus,
    val calendar: List<CalendarEventItem>,
    val weather: WeatherData?,
    val media: MediaPlaybackState,
    val wpDark: Boolean
)

private data class OverlayBundle(
    val destination: LauncherDestination,
    val searchQuery: String,
    val menuApp: AppItem?,
    val shortcuts: List<AppShortcutItem>,
    val openFolderId: Long?
)

private data class ExtraBundle(
    val quickPanel: Boolean,
    val widgetPicker: Boolean,
    val isDefault: Boolean,
    val history: List<String>,
    val usage: List<AppUsageSummary>
)

private data class RecentsSyncBundle(
    val pendingDistracting: AppItem?,
    val pendingBackup: BackupPreview?,
    val systemRecentSnapshot: SystemRecentSnapshot,
    val dismissedRecentsAtMs: Map<String, Long>,
    val showSystemRecentsGuide: Boolean
)

private data class SmartBundle(
    val packs: List<IconPackInfo>,
    val cities: List<GeocodingResult>,
    val pinnedRecents: Set<String>,
    val habitKeys: List<String>,
    val pendingDistracting: AppItem?,
    val pendingBackup: BackupPreview?,
    val systemRecentSnapshot: SystemRecentSnapshot,
    val dismissedRecentsAtMs: Map<String, Long>,
    val showSystemRecentsGuide: Boolean
)
