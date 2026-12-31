package com.flow.launcher.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.flow.launcher.BuildConfig
import com.flow.launcher.R
import com.flow.launcher.core.common.VietnameseTextUtils
import com.flow.launcher.core.designsystem.FlowSpacing
import com.flow.launcher.core.designsystem.previewSpec
import com.flow.launcher.core.preferences.AppLanguageOption
import com.flow.launcher.core.preferences.AppSortOrder
import com.flow.launcher.core.preferences.ClockStyleOption
import com.flow.launcher.core.preferences.FlowThemePreset
import com.flow.launcher.core.preferences.FontFamilyOption
import com.flow.launcher.core.preferences.GestureAction
import com.flow.launcher.core.preferences.HandednessOption
import com.flow.launcher.core.preferences.HomeAlignmentOption
import com.flow.launcher.core.preferences.IconShapeOption
import com.flow.launcher.core.preferences.LauncherSettings
import com.flow.launcher.feature.home.LauncherUiState
import com.flow.launcher.feature.home.LauncherViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = state.settings
    var searchQuery by remember { mutableStateOf("") }
    var cityInput by remember { mutableStateOf(s.weatherCity) }

    fun matches(vararg keywords: String): Boolean {
        if (searchQuery.isBlank()) return true
        val q = VietnameseTextUtils.normalize(searchQuery)
        return keywords.any { VietnameseTextUtils.normalize(it).contains(q) }
    }

    val accentSwatches = listOf(
        0xFF64B5F6L, // Sky Blue
        0xFF7FD1AEL, // Mint Forest
        0xFFFFB74DL, // Warm Amber
        0xFFF06292L, // Rose
        0xFFB39DDBL, // Lavender
        0xFFFFFFFFL  // Monochrome White
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FlowSpacing.sm, vertical = FlowSpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(FlowSpacing.touchTargetMin)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            Text(stringResource(R.string.settings), style = MaterialTheme.typography.titleLarge)
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(stringResource(R.string.settings_search_hint)) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.xs)
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = FlowSpacing.lg, vertical = FlowSpacing.md),
            verticalArrangement = Arrangement.spacedBy(FlowSpacing.md)
        ) {
            // 1. APPEARANCE
            if (matches("Appearance", "Giao diện", "Theme", "Icon", "Font", "Color", "AMOLED")) {
                item(key = "sec_appearance") {
                    SectionHeader(stringResource(R.string.cat_appearance))
                    // Live Theme Preview Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(vertical = FlowSpacing.xs)
                    ) {
                        Column(modifier = Modifier.padding(FlowSpacing.lg)) {
                            Text("09:41", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Theme Preview · ${s.themePreset.name.replace('_', ' ')}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(FlowSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(FlowSpacing.sm)
                    ) {
                        FlowThemePreset.entries.forEach { preset ->
                            val spec = preset.previewSpec()
                            val selected = s.themePreset == preset
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(spec.bg)
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) spec.accent else spec.surface,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { viewModel.updateSettings { it.copy(themePreset = preset) } }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(spec.accent)
                                )
                                Text(
                                    text = spec.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = spec.text
                                )
                            }
                        }
                    }

                    SettingSwitch("Material You / Dynamic Color", s.useDynamicColor) { v ->
                        viewModel.updateSettings { it.copy(useDynamicColor = v) }
                    }

                    Text("Accent Color", style = MaterialTheme.typography.bodyMedium)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(FlowSpacing.md),
                        modifier = Modifier.padding(vertical = FlowSpacing.xs)
                    ) {
                        accentSwatches.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (s.accentColorHex == hex) 3.dp else 1.dp,
                                        color = if (s.accentColorHex == hex) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                                    .clickable { viewModel.updateSettings { it.copy(accentColorHex = hex) } }
                            )
                        }
                    }

                    SettingSlider("Icon Size (${s.iconSizeDp}dp)", s.iconSizeDp.toFloat(), 28f..56f) { v ->
                        viewModel.updateSettings { it.copy(iconSizeDp = v.toInt()) }
                    }
                    SettingSlider("Font Scale (${String.format("%.2f", s.fontScale)}x)", s.fontScale, 0.85f..1.3f) { v ->
                        viewModel.updateSettings { it.copy(fontScale = v) }
                    }
                    SettingSlider("App Spacing (${s.appSpacingDp}dp)", s.appSpacingDp.toFloat(), 4f..24f) { v ->
                        viewModel.updateSettings { it.copy(appSpacingDp = v.toInt()) }
                    }
                    SettingSlider("Wallpaper Contrast Scrim (${(s.wallpaperScrimAlpha * 100).toInt()}%)", s.wallpaperScrimAlpha, 0f..0.7f) { v ->
                        viewModel.updateSettings { it.copy(wallpaperScrimAlpha = v) }
                    }

                    Text("Icon Shape", style = MaterialTheme.typography.bodyMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(FlowSpacing.sm)) {
                        IconShapeOption.entries.forEach { shape ->
                            FilterChip(
                                selected = s.iconShape == shape,
                                onClick = { viewModel.updateSettings { it.copy(iconShape = shape) } },
                                label = { Text(shape.name.replace('_', ' ')) }
                            )
                        }
                    }

                    Text("Font Family", style = MaterialTheme.typography.bodyMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(FlowSpacing.sm)) {
                        FontFamilyOption.entries.forEach { f ->
                            FilterChip(
                                selected = s.fontFamily == f,
                                onClick = { viewModel.updateSettings { it.copy(fontFamily = f) } },
                                label = { Text(f.name) }
                            )
                        }
                    }

                    SettingSwitch("Show App Icons (Off = Text-Only Mode)", s.showAppIcons) { v ->
                        viewModel.updateSettings { it.copy(showAppIcons = v) }
                    }
                    SettingSwitch("Ultra-Minimal Home Mode", s.ultraMinimalMode) { v ->
                        viewModel.updateSettings { it.copy(ultraMinimalMode = v) }
                    }
                    SettingSwitch("Haptic Feedback", s.hapticFeedback) { v ->
                        viewModel.updateSettings { it.copy(hapticFeedback = v) }
                    }

                    // Third-party Icon Packs
                    if (state.installedIconPacks.isNotEmpty()) {
                        Text("Icon Pack", style = MaterialTheme.typography.bodyMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(FlowSpacing.sm)) {
                            FilterChip(
                                selected = s.iconPackPackage.isEmpty(),
                                onClick = { viewModel.updateSettings { it.copy(iconPackPackage = "") } },
                                label = { Text("System") }
                            )
                            state.installedIconPacks.forEach { pack ->
                                FilterChip(
                                    selected = s.iconPackPackage == pack.packageName,
                                    onClick = { viewModel.updateSettings { it.copy(iconPackPackage = pack.packageName) } },
                                    label = { Text(pack.label) }
                                )
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }

            // 2. HOME SCREEN
            if (matches("Home Screen", "Màn hình chính", "Clock", "Weather", "Calendar", "Battery", "Music")) {
                item(key = "sec_home") {
                    SectionHeader(stringResource(R.string.cat_home_screen))
                    Text("Home Alignment", style = MaterialTheme.typography.bodyMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(FlowSpacing.sm)) {
                        HomeAlignmentOption.entries.forEach { align ->
                            FilterChip(
                                selected = s.homeAlignment == align,
                                onClick = { viewModel.updateSettings { it.copy(homeAlignment = align) } },
                                label = { Text(align.name.replace('_', ' ')) }
                            )
                        }
                    }
                    SettingSwitch("Show Clock", s.showClock) { v -> viewModel.updateSettings { it.copy(showClock = v) } }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(FlowSpacing.sm)) {
                        ClockStyleOption.entries.forEach { cs ->
                            FilterChip(
                                selected = s.clockStyle == cs,
                                onClick = { viewModel.updateSettings { it.copy(clockStyle = cs) } },
                                label = { Text(cs.name.replace('_', ' ')) }
                            )
                        }
                    }
                    SettingSwitch("24-Hour Clock", s.use24HourClock) { v -> viewModel.updateSettings { it.copy(use24HourClock = v) } }
                    SettingSwitch("Show Date", s.showDate) { v -> viewModel.updateSettings { it.copy(showDate = v) } }
                    SettingSwitch("Show Battery", s.showBatteryWidget) { v -> viewModel.updateSettings { it.copy(showBatteryWidget = v) } }
                    SettingSwitch("Show Music Controls", s.showMusicWidget) { v -> viewModel.updateSettings { it.copy(showMusicWidget = v) } }
                    SettingSwitch("Show Search & Quick Bar", s.showSearchButton) { v -> viewModel.updateSettings { it.copy(showSearchButton = v) } }
                    SettingSwitch("Show Recent Apps", s.showRecentApps) { v -> viewModel.updateSettings { it.copy(showRecentApps = v) } }
                    SettingSwitch("Show Calendar Events", s.showCalendarWidget) { v ->
                        if (v && !viewModel.hasCalendarPermission()) {
                            viewModel.requestCalendarPermission()
                        }
                        viewModel.updateSettings { it.copy(showCalendarWidget = v) }
                    }
                    SettingSwitch("Show Weather (Open-Meteo)", s.showWeatherWidget) { v ->
                        viewModel.updateSettings { it.copy(showWeatherWidget = v) }
                    }
                    if (s.showWeatherWidget) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = cityInput,
                                onValueChange = { cityInput = it },
                                label = { Text("City") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(FlowSpacing.sm))
                            Button(onClick = { viewModel.searchWeatherCity(cityInput) }) {
                                Text("Find")
                            }
                        }
                        state.citySearchResults.forEach { res ->
                            TextButton(onClick = {
                                cityInput = res.name
                                viewModel.selectWeatherCity(res)
                            }) {
                                Text("${res.name}${res.country?.let { ", $it" }.orEmpty()}")
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }

            // 3. FAVORITES & 4. APPLICATIONS
            if (matches("Favorites", "Yêu thích", "Applications", "Ứng dụng", "Hidden")) {
                item(key = "sec_favorites_apps") {
                    SectionHeader(stringResource(R.string.cat_favorites))
                    SettingSwitch("Show Favorite Labels", s.showFavoriteLabels) { v ->
                        viewModel.updateSettings { it.copy(showFavoriteLabels = v) }
                    }
                    SettingSlider("Max Favorites on Home (${s.maxFavoritesOnHome})", s.maxFavoritesOnHome.toFloat(), 4f..16f) { v ->
                        viewModel.updateSettings { it.copy(maxFavoritesOnHome = v.toInt()) }
                    }
                    state.favoriteApps.forEachIndexed { idx, app ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(app.displayLabel, modifier = Modifier.weight(1f))
                            IconButton(
                                enabled = idx > 0,
                                onClick = {
                                    val keys = state.favoriteApps.map { it.id }.toMutableList()
                                    val tmp = keys[idx - 1]
                                    keys[idx - 1] = keys[idx]
                                    keys[idx] = tmp
                                    viewModel.reorderFavorites(keys)
                                }
                            ) { Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up") }
                            IconButton(
                                enabled = idx < state.favoriteApps.lastIndex,
                                onClick = {
                                    val keys = state.favoriteApps.map { it.id }.toMutableList()
                                    val tmp = keys[idx + 1]
                                    keys[idx + 1] = keys[idx]
                                    keys[idx] = tmp
                                    viewModel.reorderFavorites(keys)
                                }
                            ) { Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down") }
                        }
                    }

                    val hiddenApps = state.allApps.filter { it.isHidden }
                    if (hiddenApps.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(FlowSpacing.sm))
                        Text("Hidden Apps (${hiddenApps.size})", style = MaterialTheme.typography.titleMedium)
                        hiddenApps.forEach { app ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(app.displayLabel)
                                TextButton(onClick = { viewModel.setAppHidden(app, false) }) {
                                    Text(stringResource(R.string.menu_unhide_app))
                                }
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }

            // 5. ALPHABET NAVIGATION & 6. SEARCH
            if (matches("Alphabet", "Bảng chữ cái", "Search", "Tìm kiếm", "Handedness")) {
                item(key = "sec_alpha_search") {
                    SectionHeader(stringResource(R.string.cat_alphabet))
                    SettingSwitch("Show Alphabet Scrollbar", s.showAlphabetScrollbar) { v ->
                        viewModel.updateSettings { it.copy(showAlphabetScrollbar = v) }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(FlowSpacing.sm)) {
                        HandednessOption.entries.forEach { h ->
                            FilterChip(
                                selected = s.handedness == h,
                                onClick = { viewModel.updateSettings { it.copy(handedness = h) } },
                                label = { Text(if (h == HandednessOption.RIGHT) "Right-Handed" else "Left-Handed") }
                            )
                        }
                        AppSortOrder.entries.forEach { order ->
                            FilterChip(
                                selected = s.appSortOrder == order,
                                onClick = { viewModel.updateSettings { it.copy(appSortOrder = order) } },
                                label = { Text("Sort: ${order.name}") }
                            )
                        }
                    }
                    SettingSlider("Scrubber Sensitivity (${String.format("%.1f", s.alphabetSensitivity)}x)", s.alphabetSensitivity, 0.7f..1.5f) { v ->
                        viewModel.updateSettings { it.copy(alphabetSensitivity = v) }
                    }
                    SettingSwitch("Save Local Search History", s.enableSearchHistory) { v ->
                        viewModel.updateSettings { it.copy(enableSearchHistory = v) }
                    }
                    SettingSwitch("Auto-Open Single Search Result", s.autoOpenSingleResult) { v ->
                        viewModel.updateSettings { it.copy(autoOpenSingleResult = v) }
                    }
                    HorizontalDivider()
                }
            }

            // 7. GESTURES
            if (matches("Gestures", "Cử chỉ", "Swipe", "Double tap", "Lock screen")) {
                item(key = "sec_gestures") {
                    SectionHeader(stringResource(R.string.cat_gestures))
                    GestureSelector("Swipe Up", s.swipeUpAction) { a -> viewModel.updateSettings { it.copy(swipeUpAction = a) } }
                    GestureSelector("Swipe Down", s.swipeDownAction) { a -> viewModel.updateSettings { it.copy(swipeDownAction = a) } }
                    GestureSelector("Swipe Left", s.swipeLeftAction) { a -> viewModel.updateSettings { it.copy(swipeLeftAction = a) } }
                    GestureSelector("Swipe Right", s.swipeRightAction) { a -> viewModel.updateSettings { it.copy(swipeRightAction = a) } }
                    GestureSelector("Double Tap", s.doubleTapAction) { a -> viewModel.updateSettings { it.copy(doubleTapAction = a) } }
                    GestureSelector("Long Press Home", s.longPressHomeAction) { a -> viewModel.updateSettings { it.copy(longPressHomeAction = a) } }
                    OutlinedButton(onClick = { viewModel.openAccessibilitySettings() }) {
                        Text(
                            if (viewModel.isAccessibilityEnabled()) "Lock Screen Accessibility: Enabled"
                            else "Enable Accessibility for Lock Screen Gesture"
                        )
                    }
                    HorizontalDivider()
                }
            }

            // 8. WIDGETS
            if (matches("Widgets", "Tiện ích")) {
                item(key = "sec_widgets") {
                    SectionHeader(stringResource(R.string.cat_widgets))
                    Button(onClick = { viewModel.setShowWidgetPicker(true) }) {
                        Text(stringResource(R.string.add_widget))
                    }
                    state.widgetSlots.forEach { slot ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Widget #${slot.appWidgetId} (${slot.heightDp}dp)")
                            Row {
                                TextButton(onClick = { viewModel.resizeWidget(slot.appWidgetId, slot.heightDp - 32) }) { Text("-") }
                                TextButton(onClick = { viewModel.resizeWidget(slot.appWidgetId, slot.heightDp + 32) }) { Text("+") }
                                TextButton(onClick = { viewModel.removeWidget(slot.appWidgetId) }) { Text(stringResource(R.string.delete)) }
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }

            // 9. NOTIFICATIONS
            if (matches("Notifications", "Thông báo")) {
                item(key = "sec_notifications") {
                    SectionHeader(stringResource(R.string.cat_notifications))
                    OutlinedButton(onClick = { viewModel.openNotificationAccess() }) {
                        Text(
                            if (viewModel.hasNotificationAccess()) "Notification Access: Granted"
                            else "Grant Notification Access"
                        )
                    }
                    SettingSwitch("Show Notification Badges", s.showNotificationBadges) { v ->
                        viewModel.updateSettings { it.copy(showNotificationBadges = v) }
                    }
                    SettingSwitch("Show Inline Previews", s.showNotificationPreviews) { v ->
                        viewModel.updateSettings { it.copy(showNotificationPreviews = v) }
                    }
                    SettingSwitch("Hide Sensitive Notification Content", s.hideSensitiveNotificationContent) { v ->
                        viewModel.updateSettings { it.copy(hideSensitiveNotificationContent = v) }
                    }
                    HorizontalDivider()
                }
            }

            // 10. DIGITAL WELLBEING & 11. PRIVACY
            if (matches("Digital Wellbeing", "Sức khỏe số", "Focus", "Usage", "Privacy", "Quyền riêng tư")) {
                item(key = "sec_wellbeing") {
                    SectionHeader(stringResource(R.string.cat_wellbeing))
                    SettingSwitch("Focus Mode (Hide Distracting Apps)", s.focusModeEnabled) { v ->
                        viewModel.updateSettings { it.copy(focusModeEnabled = v) }
                    }
                    SettingSwitch("Daily Usage Goal Reminders", s.showUsageReminders) { v ->
                        viewModel.updateSettings { it.copy(showUsageReminders = v) }
                    }
                    OutlinedButton(onClick = { viewModel.openUsageAccess() }) {
                        Text(
                            if (viewModel.hasUsagePermission()) "Usage Access: Granted"
                            else "Grant Usage Access for Screen Time"
                        )
                    }
                    state.todayUsage.take(8).forEach { u ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(u.label, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = "${u.totalMinutesToday}m today" + (u.dailyGoalMinutes?.let { " · Goal: ${it}m" }.orEmpty()),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (u.isOverGoal) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = {
                                val nextGoal = when (u.dailyGoalMinutes) {
                                    null -> 30
                                    30 -> 60
                                    60 -> 120
                                    else -> 0
                                }
                                viewModel.setDailyUsageGoal(u.packageName, nextGoal)
                            }) {
                                Text(if (u.dailyGoalMinutes == null) "Set Goal" else "Cycle Goal")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(FlowSpacing.sm))
                    SectionHeader(stringResource(R.string.cat_privacy))
                    Text(
                        text = "Flow Launcher is 100% ad-free, tracker-free, and offline-first. Notification contents are never logged or transmitted.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = { viewModel.clearSearchHistory() }) {
                        Text("Clear Search History")
                    }
                    HorizontalDivider()
                }
            }

            // 12. LANGUAGE, 13. BACKUP & RESTORE, 14. ADVANCED, 15. ABOUT
            if (matches("Language", "Ngôn ngữ", "Backup", "Restore", "Sao lưu", "Advanced", "About", "Default")) {
                item(key = "sec_system") {
                    SectionHeader(stringResource(R.string.cat_language))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(FlowSpacing.sm)) {
                        AppLanguageOption.entries.forEach { lang ->
                            FilterChip(
                                selected = s.language == lang,
                                onClick = { viewModel.setLanguage(lang) },
                                label = {
                                    Text(
                                        when (lang) {
                                            AppLanguageOption.SYSTEM -> "System"
                                            AppLanguageOption.VIETNAMESE -> "Tiếng Việt"
                                            AppLanguageOption.ENGLISH -> "English"
                                        }
                                    )
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(FlowSpacing.md))
                    SectionHeader(stringResource(R.string.cat_backup))
                    Row(horizontalArrangement = Arrangement.spacedBy(FlowSpacing.sm)) {
                        Button(onClick = onExportBackup) { Text("Export JSON") }
                        OutlinedButton(onClick = onImportBackup) { Text("Import JSON") }
                        TextButton(onClick = { viewModel.resetSettingsToDefaults() }) { Text(stringResource(R.string.reset)) }
                    }

                    Spacer(modifier = Modifier.height(FlowSpacing.md))
                    SectionHeader(stringResource(R.string.cat_advanced))
                    Row(horizontalArrangement = Arrangement.spacedBy(FlowSpacing.sm)) {
                        OutlinedButton(onClick = { viewModel.requestDefaultLauncher() }) {
                            Text(if (state.isDefaultLauncher) "Default Launcher ✓" else stringResource(R.string.set_default_launcher))
                        }
                        TextButton(onClick = { viewModel.iconCache.clear(); viewModel.refreshEnvironmentState() }) {
                            Text("Clear Icon Cache")
                        }
                    }

                    Spacer(modifier = Modifier.height(FlowSpacing.md))
                    SectionHeader(stringResource(R.string.cat_about))
                    Text(
                        text = "Flow Launcher v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\nMinimalist one-handed Android Launcher.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(vertical = FlowSpacing.xs)
    )
}

@Composable
private fun SettingSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = FlowSpacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onValueChange, valueRange = range)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GestureSelector(
    label: String,
    current: GestureAction,
    onSelect: (GestureAction) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text("$label: ${current.name.replace('_', ' ')}", style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GestureAction.entries.forEach { action ->
                FilterChip(
                    selected = current == action,
                    onClick = { onSelect(action) },
                    label = { Text(action.name.replace('_', ' '), style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}
