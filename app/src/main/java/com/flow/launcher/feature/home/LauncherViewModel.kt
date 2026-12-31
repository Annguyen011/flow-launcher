package com.flow.launcher.feature.home

import android.appwidget.AppWidgetProviderInfo
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flow.launcher.core.database.SearchHistoryDao
import com.flow.launcher.core.database.SearchHistoryEntity
import com.flow.launcher.core.database.WidgetSlotEntity
import com.flow.launcher.core.platform.AppIconCache
import com.flow.launcher.core.platform.DefaultLauncherHelper
import com.flow.launcher.core.platform.FlowAccessibilityService
import com.flow.launcher.core.platform.IconPackInfo
import com.flow.launcher.core.platform.LocaleHelper
import com.flow.launcher.core.platform.WallpaperContrastHelper
import com.flow.launcher.core.preferences.AppLanguageOption
import com.flow.launcher.core.preferences.AppSortOrder
import com.flow.launcher.core.preferences.GestureAction
import com.flow.launcher.core.preferences.LauncherSettings
import com.flow.launcher.core.preferences.SettingsRepository
import com.flow.launcher.data.apps.AppRepository
import com.flow.launcher.data.notifications.NotificationRepository
import com.flow.launcher.data.settings.BackupRestoreManager
import com.flow.launcher.data.settings.RestoreResult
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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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
    val citySearchResults: List<GeocodingResult> = emptyList()
)

@HiltViewModel
class LauncherViewModel @Inject constructor(
    private val appRepository: AppRepository,
    private val settingsRepository: SettingsRepository,
    private val notificationRepository: NotificationRepository,
    val widgetHostManager: WidgetHostManager,
    private val builtInWidgetsRepository: BuiltInWidgetsRepository,
    private val wellbeingRepository: WellbeingRepository,
    private val backupRestoreManager: BackupRestoreManager,
    private val searchHistoryDao: SearchHistoryDao,
    private val searchAppsUseCase: SearchAppsUseCase,
    val iconCache: AppIconCache,
    val defaultLauncherHelper: DefaultLauncherHelper,
    private val wallpaperContrastHelper: WallpaperContrastHelper
) : ViewModel() {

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

    val uiState: StateFlow<LauncherUiState> = combine(
        coreDataFlow,
        widgetDataFlow,
        uiOverlayFlow,
        extraUiFlow,
        combine(_iconPacks, _cityResults) { packs, cities -> packs to cities }
    ) { core, widgets, overlay, extra, (packs, cities) ->
        val settings = core.settings
        val effectiveDest = if (!settings.onboardingCompleted) {
            LauncherDestination.ONBOARDING
        } else {
            overlay.destination
        }

        val visibleApps = core.apps
            .filter { !it.isHidden && (!settings.focusModeEnabled || !it.isDistracting) }
            .let { list ->
                when (settings.appSortOrder) {
                    AppSortOrder.ALPHABETICAL -> list.sortedBy { it.displayLabel.lowercase() }
                    AppSortOrder.FREQUENCY -> list.sortedWith(
                        compareByDescending<AppItem> { it.launchCount }
                            .thenBy { it.displayLabel.lowercase() }
                    )
                }
            }

        val favorites = core.apps
            .filter { it.isFavorite && !it.isHidden && (!settings.focusModeEnabled || !it.isDistracting) }
            .sortedBy { it.favoriteOrder }
            .take(settings.maxFavoritesOnHome)

        val favIds = favorites.map { it.id }.toSet()
        val suggested = visibleApps
            .filter { it.id !in favIds && it.launchCount > 0 }
            .sortedByDescending { it.launchCount }
            .take(4)

        val recent = visibleApps
            .filter { it.lastLaunchedAt > 0L }
            .sortedByDescending { it.lastLaunchedAt }
            .take(4)

        val filteredNotifs = core.notifications
            .filter { n ->
                settings.notificationAllowedPackages.isEmpty() ||
                    n.packageName in settings.notificationAllowedPackages
            }
            .groupBy { it.packageName }

        val searchResults = if (overlay.destination == LauncherDestination.SEARCH) {
            searchAppsUseCase(core.apps, overlay.searchQuery, includeHidden = false)
        } else emptyList()

        val openFolder = overlay.openFolderId?.let { fid -> core.folders.firstOrNull { it.id == fid } }

        LauncherUiState(
            settings = settings,
            destination = effectiveDest,
            allApps = core.apps,
            visibleApps = visibleApps,
            favoriteApps = favorites,
            suggestedApps = suggested,
            recentApps = recent,
            folders = core.folders,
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
            installedIconPacks = packs,
            todayUsage = extra.usage,
            citySearchResults = cities
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LauncherUiState())

    init {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { s ->
                iconCache.setIconShape(s.iconShape)
                iconCache.setThemeStyle(s.themePreset, s.useThemeIcons)
                iconCache.setIconPack(s.iconPackPackage)
                if (s.showWeatherWidget) {
                    builtInWidgetsRepository.refreshWeather(s.weatherCity, s.weatherLat, s.weatherLon)
                }
                if (s.showCalendarWidget) {
                    builtInWidgetsRepository.refreshCalendarEvents()
                }
            }
        }
        refreshEnvironmentState()
    }

    private var iconPacksLoaded = false

    fun refreshEnvironmentState() {
        _isDefaultLauncher.value = defaultLauncherHelper.isDefaultLauncher()
        wallpaperContrastHelper.refresh()
        viewModelScope.launch {
            if (!iconPacksLoaded) {
                iconPacksLoaded = true
                _iconPacks.value = iconCache.loadInstalledIconPacks()
            }
            val s = settingsRepository.getCurrent()
            if (s.showCalendarWidget) builtInWidgetsRepository.refreshCalendarEvents()
            if (s.showWeatherWidget) {
                builtInWidgetsRepository.refreshWeather(s.weatherCity, s.weatherLat, s.weatherLon)
            }
            if (wellbeingRepository.hasUsageStatsPermission() && _destination.value == LauncherDestination.SETTINGS) {
                _todayUsage.value = wellbeingRepository.loadTodayUsage(appRepository.allApps.value)
            }
        }
    }

    fun navigateTo(dest: LauncherDestination) {
        _destination.value = dest
        if (dest != LauncherDestination.SEARCH) {
            _searchQuery.value = ""
        }
        _showQuickPanel.value = false
        _openFolderId.value = null
    }

    fun returnHome() {
        _selectedAppForMenu.value = null
        _openFolderId.value = null
        _showQuickPanel.value = false
        _showWidgetPicker.value = false
        _searchQuery.value = ""
        if (uiState.value.settings.onboardingCompleted) {
            _destination.value = LauncherDestination.HOME
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        if (uiState.value.settings.autoOpenSingleResult && query.trim().length >= 2) {
            val matches = searchAppsUseCase(uiState.value.allApps, query)
            if (matches.size == 1) {
                launchApp(matches.first(), fromSearch = true)
            }
        }
    }

    fun launchApp(app: AppItem, fromSearch: Boolean = false) {
        if (fromSearch && _searchQuery.value.isNotBlank() && uiState.value.settings.enableSearchHistory) {
            val q = _searchQuery.value.trim()
            viewModelScope.launch {
                searchHistoryDao.upsert(SearchHistoryEntity(q, System.currentTimeMillis()))
            }
        }
        // Wellbeing reminder if user exceeded daily goal
        if (uiState.value.settings.showUsageReminders) {
            val usage = _todayUsage.value.firstOrNull { it.packageName == app.packageName }
            if (usage != null && usage.isOverGoal) {
                _effects.tryEmit(
                    LauncherEffect.Toast("${app.displayLabel}: ${usage.totalMinutesToday}m / ${usage.dailyGoalMinutes}m")
                )
            }
        }
        appRepository.launchApp(app)
        _selectedAppForMenu.value = null
        _openFolderId.value = null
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
        appRepository.openAppInfo(app)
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

    fun dismissRecentApp(app: AppItem) {
        viewModelScope.launch { appRepository.dismissRecentApp(app.id) }
    }

    fun clearAllRecents() {
        viewModelScope.launch {
            appRepository.clearAllRecentApps()
            _effects.tryEmit(LauncherEffect.Toast("Cleared recent apps list"))
        }
    }

    fun openSystemRecents() {
        if (!FlowAccessibilityService.openRecents()) {
            _effects.tryEmit(LauncherEffect.OpenAccessibilitySettings)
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
            GestureAction.OPEN_RECENTS -> navigateTo(LauncherDestination.RECENTS)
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

    // Widgets
    fun onWidgetProviderSelected(info: AppWidgetProviderInfo, stackId: Int = 0) {
        _showWidgetPicker.value = false
        val id = widgetHostManager.allocateWidgetId()
        if (widgetHostManager.tryBindWidget(id, info)) {
            onWidgetBound(id, info, stackId)
        } else {
            _effects.tryEmit(LauncherEffect.BindWidget(id, info))
        }
    }

    fun onWidgetBound(appWidgetId: Int, info: AppWidgetProviderInfo?, stackId: Int = 0) {
        if (info?.configure != null) {
            _effects.tryEmit(LauncherEffect.ConfigureWidget(appWidgetId, info))
        } else {
            viewModelScope.launch { widgetHostManager.saveWidgetSlot(appWidgetId, stackId) }
        }
    }

    fun onWidgetConfigured(appWidgetId: Int, stackId: Int = 0) {
        viewModelScope.launch { widgetHostManager.saveWidgetSlot(appWidgetId, stackId) }
    }

    fun onWidgetAddCancelled(appWidgetId: Int) {
        widgetHostManager.deleteWidgetId(appWidgetId)
    }

    fun resizeWidget(appWidgetId: Int, heightDp: Int) {
        viewModelScope.launch { widgetHostManager.resizeWidgetSlot(appWidgetId, heightDp) }
    }

    fun removeWidget(appWidgetId: Int) {
        viewModelScope.launch { widgetHostManager.removeWidgetSlot(appWidgetId) }
    }

    // Weather city search
    fun searchWeatherCity(query: String) {
        viewModelScope.launch {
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
            when (val res = backupRestoreManager.importFromUri(uri)) {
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

    fun requestDefaultLauncher() = _effects.tryEmit(LauncherEffect.RequestDefaultLauncher)
    fun openNotificationAccess() = _effects.tryEmit(LauncherEffect.OpenNotificationAccessSettings)
    fun openUsageAccess() = _effects.tryEmit(LauncherEffect.OpenUsageAccessSettings)
    fun openAccessibilitySettings() = _effects.tryEmit(LauncherEffect.OpenAccessibilitySettings)
    fun requestCalendarPermission() = _effects.tryEmit(LauncherEffect.RequestCalendarPermission)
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
