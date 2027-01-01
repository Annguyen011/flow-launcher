package com.flow.launcher.core.preferences

import kotlinx.serialization.Serializable

@Serializable
enum class FlowThemePreset {
    LUCIAN_LAB,
    PURE_BLACK,
    SNOW_WHITE,
    GRAPHITE,
    NORDIC,
    TOKYO_NIGHT,
    FOREST,
    OCEAN,
    SUNSET_AMBER,
    ROSE_VELVET,
    CYBER_MINT,
    PAPER_SEPIA,
    MATERIAL_YOU
}

@Serializable
enum class SmartIconStyle {
    GLASS,
    MONOCHROME,
    OUTLINE,
    MATERIAL_YOU
}

@Serializable
enum class FocusProfileMode {
    OFF,
    STUDY,
    WORK,
    LEISURE,
    SLEEP
}

@Serializable
enum class IconShapeOption {
    SYSTEM,
    CIRCLE,
    SQUIRCLE,
    ROUNDED_SQUARE
}

@Serializable
enum class FontFamilyOption {
    SANS,
    SERIF,
    MONOSPACE
}

@Serializable
enum class HomeAlignmentOption {
    LEFT,
    CENTER,
    BOTTOM_ONE_HANDED
}

@Serializable
enum class HandednessOption {
    RIGHT,
    LEFT
}

@Serializable
enum class AppSortOrder {
    ALPHABETICAL,
    FREQUENCY
}

@Serializable
enum class AppViewLayoutOption {
    LIST,
    FLOWCHART,
    DIAGRAM,
    GRID
}

@Serializable
enum class ClockStyleOption {
    DIGITAL_MINIMAL,
    DIGITAL_BOLD,
    ANALOG
}

@Serializable
enum class GestureAction {
    NONE,
    OPEN_RECENTS,
    OPEN_FLOW_RECENTS,
    OPEN_SYSTEM_RECENTS,
    OPEN_SEARCH,
    OPEN_APP_LIST,
    OPEN_QUICK_PANEL,
    OPEN_SETTINGS,
    EXPAND_NOTIFICATIONS,
    LOCK_SCREEN,
    TOGGLE_FOCUS_MODE
}

@Serializable
enum class AppLanguageOption {
    SYSTEM,
    VIETNAMESE,
    ENGLISH
}

@Serializable
data class FocusProfileConfig(
    val themePreset: FlowThemePreset = FlowThemePreset.LUCIAN_LAB,
    val appKeys: Set<String> = emptySet(),
    val showClock: Boolean = true,
    val showCalendarWidget: Boolean = false,
    val showWeatherWidget: Boolean = false,
    val showMusicWidget: Boolean = false,
    val showBatteryWidget: Boolean = true
)

@Serializable
data class CustomThemeConfig(
    val schemaVersion: Int = 1,
    val name: String = "My Flow Theme",
    val backgroundHex: Long = 0xFF0A0C10,
    val surfaceHex: Long = 0xFF141821,
    val accentHex: Long = 0xFF90CAF9,
    val textHex: Long = 0xFFF8FAFC,
    val isLight: Boolean = false,
    val iconStyle: SmartIconStyle = SmartIconStyle.GLASS,
    val iconShape: IconShapeOption = IconShapeOption.SQUIRCLE
) {
    fun sanitized(): CustomThemeConfig = copy(
        name = name.trim().take(48).ifBlank { "My Flow Theme" }
    )
}

fun defaultFocusProfiles(): Map<FocusProfileMode, FocusProfileConfig> = mapOf(
    FocusProfileMode.STUDY to FocusProfileConfig(
        themePreset = FlowThemePreset.NORDIC,
        showClock = true,
        showCalendarWidget = true,
        showWeatherWidget = false,
        showMusicWidget = false,
        showBatteryWidget = true
    ),
    FocusProfileMode.WORK to FocusProfileConfig(
        themePreset = FlowThemePreset.LUCIAN_LAB,
        showClock = true,
        showCalendarWidget = true,
        showWeatherWidget = true,
        showMusicWidget = false,
        showBatteryWidget = true
    ),
    FocusProfileMode.LEISURE to FocusProfileConfig(
        themePreset = FlowThemePreset.TOKYO_NIGHT,
        showClock = true,
        showCalendarWidget = false,
        showWeatherWidget = true,
        showMusicWidget = true,
        showBatteryWidget = true
    ),
    FocusProfileMode.SLEEP to FocusProfileConfig(
        themePreset = FlowThemePreset.PURE_BLACK,
        showClock = true,
        showCalendarWidget = false,
        showWeatherWidget = false,
        showMusicWidget = false,
        showBatteryWidget = true
    )
)

@Serializable
data class LauncherSettings(
    // Appearance & Theme Studio
    val themePreset: FlowThemePreset = FlowThemePreset.LUCIAN_LAB,
    val useCustomTheme: Boolean = false,
    val customTheme: CustomThemeConfig = CustomThemeConfig(),
    val useDynamicColor: Boolean = false,
    val accentColorHex: Long = 0xFF90CAF9,
    val iconSizeDp: Int = 36,
    val iconShape: IconShapeOption = IconShapeOption.SQUIRCLE,
    val smartIconStyle: SmartIconStyle = SmartIconStyle.GLASS,
    val fontFamily: FontFamilyOption = FontFamilyOption.SANS,
    val fontScale: Float = 1.0f,
    val appSpacingDp: Int = 8,
    val animationSpeed: Float = 1.0f,
    val reduceMotion: Boolean = false,
    val hapticFeedback: Boolean = true,
    val iconPackPackage: String = "",
    val showAppIcons: Boolean = true,
    val showFavoriteLabels: Boolean = true,
    val ultraMinimalMode: Boolean = false,
    val useThemeWallpaper: Boolean = true,
    val useThemeIcons: Boolean = true,
    val wallpaperScrimAlpha: Float = 0.22f,

    // Home Screen & Smart Home
    val homeAlignment: HomeAlignmentOption = HomeAlignmentOption.BOTTOM_ONE_HANDED,
    val homeCardOrder: List<String> = DEFAULT_HOME_CARD_ORDER,
    val userAvatarPath: String = "",
    val userAvatarUpdatedAt: Long = 0L,
    val showClock: Boolean = true,
    val clockStyle: ClockStyleOption = ClockStyleOption.DIGITAL_MINIMAL,
    val use24HourClock: Boolean = true,
    val showClockSeconds: Boolean = false,
    val showDate: Boolean = true,
    val showCalendarWidget: Boolean = false,
    val showWeatherWidget: Boolean = false,
    val weatherCity: String = "Ho Chi Minh City",
    val weatherLat: Double = 10.8231,
    val weatherLon: Double = 106.6297,
    val showBatteryWidget: Boolean = true,
    val showSystemStatsBar: Boolean = true,
    val showRamStat: Boolean = true,
    val showStorageStat: Boolean = true,
    val showBatteryTempStat: Boolean = true,
    val showNetworkStat: Boolean = true,
    val showMusicWidget: Boolean = true,
    val showSearchButton: Boolean = true,
    val showHomeSignature: Boolean = true,
    val maxFavoritesOnHome: Int = 8,
    val showRecentApps: Boolean = false,
    val showSuggestedApps: Boolean = true,
    val smartTimeSuggestions: Boolean = true,

    // Alphabet Navigation & Layout
    val handedness: HandednessOption = HandednessOption.RIGHT,
    val alphabetSensitivity: Float = 1.0f,
    val appSortOrder: AppSortOrder = AppSortOrder.ALPHABETICAL,
    val appViewLayout: AppViewLayoutOption = AppViewLayoutOption.LIST,
    val showAlphabetScrollbar: Boolean = true,

    // Search
    val enableSearchHistory: Boolean = true,
    val autoOpenSingleResult: Boolean = false,
    val enableContactsSearch: Boolean = false,

    // Gestures
    val swipeUpAction: GestureAction = GestureAction.OPEN_RECENTS,
    val swipeDownAction: GestureAction = GestureAction.EXPAND_NOTIFICATIONS,
    val swipeLeftAction: GestureAction = GestureAction.OPEN_QUICK_PANEL,
    val swipeRightAction: GestureAction = GestureAction.OPEN_APP_LIST,
    val doubleTapAction: GestureAction = GestureAction.LOCK_SCREEN,
    val longPressHomeAction: GestureAction = GestureAction.OPEN_SETTINGS,

    // Notifications (Privacy-first: sensitive content hidden by default!)
    val showNotificationBadges: Boolean = true,
    val showNotificationPreviews: Boolean = true,
    val hideSensitiveNotificationContent: Boolean = true,
    val notificationAllowedPackages: Set<String> = emptySet(),

    // Digital Wellbeing & Focus Profiles
    val focusModeEnabled: Boolean = false,
    val focusProfile: FocusProfileMode = FocusProfileMode.OFF,
    val focusProfiles: Map<FocusProfileMode, FocusProfileConfig> = defaultFocusProfiles(),
    val showUsageReminders: Boolean = true,

    // Stealth Hidden Vault (salted SHA-256 hash only; NEVER exported in JSON backups)
    val hiddenVaultPinHash: String = "",
    val autoDismissHiddenSystemNotifications: Boolean = false,

    // Recents & Navigation behavior (v1.2.2+: prefer real Android System Recents by default)
    val preferSystemRecents: Boolean = true,
    val clearRecentsOnSystemOverviewReturn: Boolean = true,
    val recentsPolicyMigratedV2: Boolean = false,
    val returnToPreviousScreenAfterApp: Boolean = false,

    // In-App Self-Update (GitHub Releases)
    val autoCheckUpdates: Boolean = true,
    val lastUpdateCheckAtMs: Long = 0L,

    // Language & Onboarding
    val language: AppLanguageOption = AppLanguageOption.SYSTEM,
    val onboardingCompleted: Boolean = false
) {
    /**
     * Returns the effective settings taking the active Focus Profile's theme & widget overrides into account.
     */
    fun effectiveForActiveProfile(): LauncherSettings {
        if (focusProfile == FocusProfileMode.OFF) return this
        val cfg = focusProfiles[focusProfile] ?: defaultFocusProfiles()[focusProfile] ?: return this
        return copy(
            themePreset = cfg.themePreset,
            useCustomTheme = false,
            showClock = cfg.showClock,
            showCalendarWidget = cfg.showCalendarWidget,
            showWeatherWidget = cfg.showWeatherWidget,
            showMusicWidget = cfg.showMusicWidget,
            showBatteryWidget = cfg.showBatteryWidget
        )
    }

    /**
     * Returns a clean, complete ordered list of Home Screen card IDs.
     */
    fun normalizedHomeCardOrder(): List<String> {
        val valid = homeCardOrder.filter { it in DEFAULT_HOME_CARD_ORDER }.distinct()
        return valid + DEFAULT_HOME_CARD_ORDER.filterNot { it in valid }
    }

    /**
     * Clamps all numeric & coordinate fields to safe bounds (used during Backup Restore validation).
     */
    fun sanitized(): LauncherSettings = copy(
        customTheme = customTheme.sanitized(),
        homeCardOrder = normalizedHomeCardOrder(),
        iconSizeDp = iconSizeDp.coerceIn(24, 60),
        fontScale = fontScale.coerceIn(0.8f, 1.4f),
        appSpacingDp = appSpacingDp.coerceIn(2, 28),
        animationSpeed = animationSpeed.coerceIn(0.25f, 2.0f),
        wallpaperScrimAlpha = wallpaperScrimAlpha.coerceIn(0f, 0.85f),
        maxFavoritesOnHome = maxFavoritesOnHome.coerceIn(1, 20),
        alphabetSensitivity = alphabetSensitivity.coerceIn(0.5f, 2.0f),
        weatherCity = weatherCity.trim().take(80).ifBlank { "Ho Chi Minh City" },
        weatherLat = weatherLat.takeIf { it.isFinite() }?.coerceIn(-90.0, 90.0) ?: 10.8231,
        weatherLon = weatherLon.takeIf { it.isFinite() }?.coerceIn(-180.0, 180.0) ?: 106.6297,
        iconPackPackage = iconPackPackage.trim().take(128)
    )

    companion object {
        const val CARD_CLOCK = "CLOCK"
        const val CARD_SMART = "SMART"
        const val CARD_WIDGETS = "WIDGETS"
        const val CARD_FOLDERS = "FOLDERS"
        const val CARD_FAVORITES = "FAVORITES"
        const val CARD_RECENTS = "RECENTS"

        val DEFAULT_HOME_CARD_ORDER = listOf(
            CARD_CLOCK,
            CARD_SMART,
            CARD_WIDGETS,
            CARD_FOLDERS,
            CARD_FAVORITES,
            CARD_RECENTS
        )
    }
}
