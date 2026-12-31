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
data class LauncherSettings(
    // Appearance
    val themePreset: FlowThemePreset = FlowThemePreset.LUCIAN_LAB,
    val useDynamicColor: Boolean = false,
    val accentColorHex: Long = 0xFFD9E6F2,
    val iconSizeDp: Int = 36,
    val iconShape: IconShapeOption = IconShapeOption.SQUIRCLE,
    val fontFamily: FontFamilyOption = FontFamilyOption.SANS,
    val fontScale: Float = 1.0f,
    val appSpacingDp: Int = 8,
    val animationSpeed: Float = 1.0f,
    val hapticFeedback: Boolean = true,
    val iconPackPackage: String = "",
    val showAppIcons: Boolean = true,
    val showFavoriteLabels: Boolean = true,
    val ultraMinimalMode: Boolean = false,
    val useThemeWallpaper: Boolean = true,
    val useThemeIcons: Boolean = true,
    val wallpaperScrimAlpha: Float = 0.22f,

    // Home Screen
    val homeAlignment: HomeAlignmentOption = HomeAlignmentOption.BOTTOM_ONE_HANDED,
    val showClock: Boolean = true,
    val clockStyle: ClockStyleOption = ClockStyleOption.DIGITAL_MINIMAL,
    val use24HourClock: Boolean = true,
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
    val maxFavoritesOnHome: Int = 8,
    val showRecentApps: Boolean = false,
    val showSuggestedApps: Boolean = true,

    // Alphabet Navigation
    val handedness: HandednessOption = HandednessOption.RIGHT,
    val alphabetSensitivity: Float = 1.0f,
    val appSortOrder: AppSortOrder = AppSortOrder.ALPHABETICAL,
    val appViewLayout: AppViewLayoutOption = AppViewLayoutOption.LIST,
    val showAlphabetScrollbar: Boolean = true,

    // Search
    val enableSearchHistory: Boolean = true,
    val autoOpenSingleResult: Boolean = false,

    // Gestures
    val swipeUpAction: GestureAction = GestureAction.OPEN_RECENTS,
    val swipeDownAction: GestureAction = GestureAction.EXPAND_NOTIFICATIONS,
    val swipeLeftAction: GestureAction = GestureAction.OPEN_QUICK_PANEL,
    val swipeRightAction: GestureAction = GestureAction.OPEN_APP_LIST,
    val doubleTapAction: GestureAction = GestureAction.LOCK_SCREEN,
    val longPressHomeAction: GestureAction = GestureAction.OPEN_SETTINGS,

    // Notifications
    val showNotificationBadges: Boolean = true,
    val showNotificationPreviews: Boolean = true,
    val hideSensitiveNotificationContent: Boolean = false,
    val notificationAllowedPackages: Set<String> = emptySet(), // empty = all allowed

    // Digital Wellbeing
    val focusModeEnabled: Boolean = false,
    val showUsageReminders: Boolean = true,

    // Language & Onboarding
    val language: AppLanguageOption = AppLanguageOption.SYSTEM,
    val onboardingCompleted: Boolean = false
)
