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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.flow.launcher.BuildConfig
import com.flow.launcher.R
import android.app.WallpaperManager
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import com.flow.launcher.core.designsystem.CURATED_THEMES
import com.flow.launcher.core.designsystem.FlowSpacing
import com.flow.launcher.core.designsystem.ThemePreviewCard
import com.flow.launcher.core.designsystem.previewSpec
import com.flow.launcher.core.designsystem.wallpaperResId
import com.flow.launcher.core.preferences.AppLanguageOption
import com.flow.launcher.core.preferences.AppSortOrder
import com.flow.launcher.core.preferences.ClockStyleOption
import com.flow.launcher.core.preferences.FontFamilyOption
import com.flow.launcher.core.preferences.GestureAction
import com.flow.launcher.core.preferences.HandednessOption
import com.flow.launcher.core.preferences.HomeAlignmentOption
import com.flow.launcher.core.preferences.IconShapeOption
import com.flow.launcher.feature.home.LauncherUiState
import com.flow.launcher.feature.home.LauncherViewModel

private enum class SettingsPage {
    HUB,
    APPEARANCE,
    HOME_WIDGETS,
    APPS_NAV,
    GESTURES,
    NOTIFICATIONS_WELLBEING,
    SYSTEM_BACKUP
}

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
    var currentPage by remember { mutableStateOf(SettingsPage.HUB) }
    var cityInput by remember { mutableStateOf(s.weatherCity) }

    val accentSwatches = listOf(
        0xFF90CAF9L, // Lucian Ice
        0xFF6EE7B7L, // Emerald
        0xFF9D7CD8L, // Tokyo Violet
        0xFFFFB74DL, // Warm Amber
        0xFFF48FB1L, // Rose
        0xFFFFFFFFL  // Monochrome
    )

    val pageTitle = when (currentPage) {
        SettingsPage.HUB -> stringResource(R.string.settings)
        SettingsPage.APPEARANCE -> stringResource(R.string.cat_appearance)
        SettingsPage.HOME_WIDGETS -> stringResource(R.string.cat_home_screen)
        SettingsPage.APPS_NAV -> stringResource(R.string.cat_applications)
        SettingsPage.GESTURES -> stringResource(R.string.cat_gestures)
        SettingsPage.NOTIFICATIONS_WELLBEING -> stringResource(R.string.cat_notifications)
        SettingsPage.SYSTEM_BACKUP -> stringResource(R.string.cat_backup)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Minimalist Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FlowSpacing.sm, vertical = FlowSpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (currentPage == SettingsPage.HUB) onBack()
                    else currentPage = SettingsPage.HUB
                },
                modifier = Modifier.size(FlowSpacing.touchTargetMin)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = pageTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        when (currentPage) {
            SettingsPage.HUB -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = FlowSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(FlowSpacing.sm)
                ) {
                    // Quick Visual Theme Carousel right at the top of Settings!
                    item(key = "quick_themes") {
                        Text(
                            text = "Themes · ${s.themePreset.previewSpec().name}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.xs)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = FlowSpacing.lg),
                            horizontalArrangement = Arrangement.spacedBy(FlowSpacing.md)
                        ) {
                            items(CURATED_THEMES, key = { it.name }) { preset ->
                                ThemePreviewCard(
                                    preset = preset,
                                    iconShape = s.iconShape,
                                    selected = s.themePreset == preset,
                                    onClick = { viewModel.updateSettings { it.copy(themePreset = preset) } }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(FlowSpacing.md))
                    }

                    // 6 clean, decluttered category rows
                    item(key = "hub_rows") {
                        Column(
                            modifier = Modifier.padding(horizontal = FlowSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(FlowSpacing.sm)
                        ) {
                            SettingsHubRow(
                                icon = Icons.Outlined.Palette,
                                title = stringResource(R.string.cat_appearance),
                                subtitle = "Accent, icon shape, font, text-only mode",
                                onClick = { currentPage = SettingsPage.APPEARANCE }
                            )
                            SettingsHubRow(
                                icon = Icons.Outlined.Home,
                                title = "${stringResource(R.string.cat_home_screen)} & ${stringResource(R.string.cat_widgets)}",
                                subtitle = "Clock, weather, calendar, battery, widgets",
                                onClick = { currentPage = SettingsPage.HOME_WIDGETS }
                            )
                            SettingsHubRow(
                                icon = Icons.Outlined.Apps,
                                title = "${stringResource(R.string.cat_applications)} & A–Z",
                                subtitle = "Favorites, handedness, search, hidden apps",
                                onClick = { currentPage = SettingsPage.APPS_NAV }
                            )
                            SettingsHubRow(
                                icon = Icons.Outlined.TouchApp,
                                title = stringResource(R.string.cat_gestures),
                                subtitle = "Swipes, double tap lock screen",
                                onClick = { currentPage = SettingsPage.GESTURES }
                            )
                            SettingsHubRow(
                                icon = Icons.Outlined.Notifications,
                                title = "${stringResource(R.string.cat_notifications)} & Wellbeing",
                                subtitle = "Badges, direct reply, focus mode, screen time",
                                onClick = { currentPage = SettingsPage.NOTIFICATIONS_WELLBEING }
                            )
                            SettingsHubRow(
                                icon = Icons.Outlined.Settings,
                                title = "${stringResource(R.string.cat_language)}, ${stringResource(R.string.cat_backup)} & About",
                                subtitle = "Tiếng Việt / English, JSON backup, default launcher",
                                onClick = { currentPage = SettingsPage.SYSTEM_BACKUP }
                            )
                        }
                    }
                }
            }

            SettingsPage.APPEARANCE -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(FlowSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(FlowSpacing.md)
                ) {
                    item {
                        val ctx = LocalContext.current
                        Text("Theme & Wallpaper", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(FlowSpacing.sm))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(FlowSpacing.md)) {
                            items(CURATED_THEMES, key = { it.name }) { preset ->
                                ThemePreviewCard(
                                    preset = preset,
                                    iconShape = s.iconShape,
                                    selected = s.themePreset == preset,
                                    onClick = { viewModel.updateSettings { it.copy(themePreset = preset) } }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(FlowSpacing.sm))
                        SettingSwitch("Use Theme Wallpaper on Home", s.useThemeWallpaper) { v ->
                            viewModel.updateSettings { it.copy(useThemeWallpaper = v) }
                        }
                        SettingSwitch("Custom Theme Icons", s.useThemeIcons) { v ->
                            viewModel.updateSettings { it.copy(useThemeIcons = v) }
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    WallpaperManager.getInstance(ctx).setResource(s.themePreset.wallpaperResId())
                                    Toast.makeText(ctx, "System wallpaper updated", Toast.LENGTH_SHORT).show()
                                }.onFailure {
                                    Toast.makeText(ctx, "Could not set system wallpaper", Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Text("Set as Android System Wallpaper")
                        }
                    }
                    item {
                        Text("Accent Color", style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(FlowSpacing.xs))
                        Row(horizontalArrangement = Arrangement.spacedBy(FlowSpacing.md)) {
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
                    }
                    item {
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
                    }
                    item {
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
                    }
                    item {
                        SettingSlider("Icon Size (${s.iconSizeDp}dp)", s.iconSizeDp.toFloat(), 28f..52f) { v ->
                            viewModel.updateSettings { it.copy(iconSizeDp = v.toInt()) }
                        }
                        SettingSlider("Font Scale (${String.format("%.2f", s.fontScale)}x)", s.fontScale, 0.85f..1.25f) { v ->
                            viewModel.updateSettings { it.copy(fontScale = v) }
                        }
                        SettingSlider("Wallpaper Dim (${(s.wallpaperScrimAlpha * 100).toInt()}%)", s.wallpaperScrimAlpha, 0.1f..0.7f) { v ->
                            viewModel.updateSettings { it.copy(wallpaperScrimAlpha = v) }
                        }
                    }
                    item {
                        SettingSwitch("Show App Icons (Off = Text-Only)", s.showAppIcons) { v ->
                            viewModel.updateSettings { it.copy(showAppIcons = v) }
                        }
                        SettingSwitch("Ultra-Minimal Mode", s.ultraMinimalMode) { v ->
                            viewModel.updateSettings { it.copy(ultraMinimalMode = v) }
                        }
                        SettingSwitch("Material You (Android 12+)", s.useDynamicColor) { v ->
                            viewModel.updateSettings { it.copy(useDynamicColor = v) }
                        }
                        SettingSwitch("Haptic Feedback", s.hapticFeedback) { v ->
                            viewModel.updateSettings { it.copy(hapticFeedback = v) }
                        }
                    }
                    if (state.installedIconPacks.isNotEmpty()) {
                        item {
                            Text("Third-Party Icon Pack", style = MaterialTheme.typography.bodyMedium)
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
                    }
                }
            }

            SettingsPage.HOME_WIDGETS -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(FlowSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(FlowSpacing.md)
                ) {
                    item {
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
                        Spacer(modifier = Modifier.height(FlowSpacing.sm))
                        Text("Clock Style", style = MaterialTheme.typography.bodyMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(FlowSpacing.sm)) {
                            ClockStyleOption.entries.forEach { cs ->
                                FilterChip(
                                    selected = s.clockStyle == cs,
                                    onClick = { viewModel.updateSettings { it.copy(clockStyle = cs) } },
                                    label = { Text(cs.name.replace('_', ' ')) }
                                )
                            }
                        }
                    }
                    item {
                        SettingSwitch("Show Clock", s.showClock) { v -> viewModel.updateSettings { it.copy(showClock = v) } }
                        SettingSwitch("24-Hour Clock", s.use24HourClock) { v -> viewModel.updateSettings { it.copy(use24HourClock = v) } }
                        SettingSwitch("Show Date", s.showDate) { v -> viewModel.updateSettings { it.copy(showDate = v) } }
                        SettingSwitch("Show Battery", s.showBatteryWidget) { v -> viewModel.updateSettings { it.copy(showBatteryWidget = v) } }
                        SettingSwitch("Show Music Controls", s.showMusicWidget) { v -> viewModel.updateSettings { it.copy(showMusicWidget = v) } }
                        SettingSwitch("Show Search & Quick Bar", s.showSearchButton) { v -> viewModel.updateSettings { it.copy(showSearchButton = v) } }
                        SettingSwitch("Show Calendar Events", s.showCalendarWidget) { v ->
                            if (v && !viewModel.hasCalendarPermission()) viewModel.requestCalendarPermission()
                            viewModel.updateSettings { it.copy(showCalendarWidget = v) }
                        }
                        SettingSwitch("Show Weather (Open-Meteo)", s.showWeatherWidget) { v ->
                            viewModel.updateSettings { it.copy(showWeatherWidget = v) }
                        }
                        if (s.showWeatherWidget) {
                            Spacer(modifier = Modifier.height(FlowSpacing.xs))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = cityInput,
                                    onValueChange = { cityInput = it },
                                    label = { Text("City") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(FlowSpacing.sm))
                                Button(onClick = { viewModel.searchWeatherCity(cityInput) }) { Text("Find") }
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
                    }
                    item {
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(FlowSpacing.sm))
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
                    }
                }
            }

            SettingsPage.APPS_NAV -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(FlowSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(FlowSpacing.md)
                ) {
                    item {
                        SettingSwitch("Show A–Z Scrollbar Slider", s.showAlphabetScrollbar) { v ->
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
                        SettingSwitch("Show Favorite Labels", s.showFavoriteLabels) { v ->
                            viewModel.updateSettings { it.copy(showFavoriteLabels = v) }
                        }
                        SettingSwitch("Save Local Search History", s.enableSearchHistory) { v ->
                            viewModel.updateSettings { it.copy(enableSearchHistory = v) }
                        }
                        SettingSwitch("Auto-Open Single Search Match", s.autoOpenSingleResult) { v ->
                            viewModel.updateSettings { it.copy(autoOpenSingleResult = v) }
                        }
                    }
                    if (state.favoriteApps.isNotEmpty()) {
                        item {
                            HorizontalDivider()
                            Spacer(modifier = Modifier.height(FlowSpacing.sm))
                            Text("Reorder Favorites", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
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
                                            val tmp = keys[idx - 1]; keys[idx - 1] = keys[idx]; keys[idx] = tmp
                                            viewModel.reorderFavorites(keys)
                                        }
                                    ) { Icon(Icons.Outlined.ArrowUpward, contentDescription = "Up") }
                                    IconButton(
                                        enabled = idx < state.favoriteApps.lastIndex,
                                        onClick = {
                                            val keys = state.favoriteApps.map { it.id }.toMutableList()
                                            val tmp = keys[idx + 1]; keys[idx + 1] = keys[idx]; keys[idx] = tmp
                                            viewModel.reorderFavorites(keys)
                                        }
                                    ) { Icon(Icons.Outlined.ArrowDownward, contentDescription = "Down") }
                                }
                            }
                        }
                    }
                    val hiddenApps = state.allApps.filter { it.isHidden }
                    if (hiddenApps.isNotEmpty()) {
                        item {
                            HorizontalDivider()
                            Spacer(modifier = Modifier.height(FlowSpacing.sm))
                            Text("Hidden Apps (${hiddenApps.size})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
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
                    }
                }
            }

            SettingsPage.GESTURES -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(FlowSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(FlowSpacing.md)
                ) {
                    item {
                        GestureSelector("Swipe Up", s.swipeUpAction) { a -> viewModel.updateSettings { it.copy(swipeUpAction = a) } }
                        GestureSelector("Swipe Down", s.swipeDownAction) { a -> viewModel.updateSettings { it.copy(swipeDownAction = a) } }
                        GestureSelector("Swipe Left", s.swipeLeftAction) { a -> viewModel.updateSettings { it.copy(swipeLeftAction = a) } }
                        GestureSelector("Swipe Right", s.swipeRightAction) { a -> viewModel.updateSettings { it.copy(swipeRightAction = a) } }
                        GestureSelector("Double Tap", s.doubleTapAction) { a -> viewModel.updateSettings { it.copy(doubleTapAction = a) } }
                        GestureSelector("Long Press Home", s.longPressHomeAction) { a -> viewModel.updateSettings { it.copy(longPressHomeAction = a) } }
                        Spacer(modifier = Modifier.height(FlowSpacing.sm))
                        OutlinedButton(onClick = { viewModel.openAccessibilitySettings() }) {
                            Text(
                                if (viewModel.isAccessibilityEnabled()) "Lock Screen Accessibility: Enabled"
                                else "Enable Accessibility for Lock Screen"
                            )
                        }
                    }
                }
            }

            SettingsPage.NOTIFICATIONS_WELLBEING -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(FlowSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(FlowSpacing.md)
                ) {
                    item {
                        OutlinedButton(onClick = { viewModel.openNotificationAccess() }) {
                            Text(
                                if (viewModel.hasNotificationAccess()) "Notification Access: Granted"
                                else "Grant Notification Access"
                            )
                        }
                        SettingSwitch("Notification Badges", s.showNotificationBadges) { v ->
                            viewModel.updateSettings { it.copy(showNotificationBadges = v) }
                        }
                        SettingSwitch("Inline Notification Previews", s.showNotificationPreviews) { v ->
                            viewModel.updateSettings { it.copy(showNotificationPreviews = v) }
                        }
                        SettingSwitch("Hide Sensitive Content", s.hideSensitiveNotificationContent) { v ->
                            viewModel.updateSettings { it.copy(hideSensitiveNotificationContent = v) }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = FlowSpacing.sm))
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
                        state.todayUsage.take(6).forEach { u ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.label, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        text = "${u.totalMinutesToday}m today" + (u.dailyGoalMinutes?.let { " · Goal ${it}m" }.orEmpty()),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (u.isOverGoal) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = {
                                    val nextGoal = when (u.dailyGoalMinutes) { null -> 30; 30 -> 60; 60 -> 120; else -> 0 }
                                    viewModel.setDailyUsageGoal(u.packageName, nextGoal)
                                }) { Text(if (u.dailyGoalMinutes == null) "Set Goal" else "Cycle") }
                            }
                        }
                    }
                }
            }

            SettingsPage.SYSTEM_BACKUP -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(FlowSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(FlowSpacing.md)
                ) {
                    item {
                        Text(stringResource(R.string.cat_language), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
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
                        HorizontalDivider(modifier = Modifier.padding(vertical = FlowSpacing.sm))
                        Text(stringResource(R.string.cat_backup), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(FlowSpacing.xs))
                        Row(horizontalArrangement = Arrangement.spacedBy(FlowSpacing.sm)) {
                            Button(onClick = onExportBackup) { Text("Export JSON") }
                            OutlinedButton(onClick = onImportBackup) { Text("Import JSON") }
                            TextButton(onClick = { viewModel.resetSettingsToDefaults() }) { Text(stringResource(R.string.reset)) }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = FlowSpacing.sm))
                        Row(horizontalArrangement = Arrangement.spacedBy(FlowSpacing.sm)) {
                            OutlinedButton(onClick = { viewModel.requestDefaultLauncher() }) {
                                Text(if (state.isDefaultLauncher) "Default Launcher ✓" else stringResource(R.string.set_default_launcher))
                            }
                            TextButton(onClick = { viewModel.iconCache.clear(); viewModel.refreshEnvironmentState() }) {
                                Text("Clear Cache")
                            }
                        }
                        Spacer(modifier = Modifier.height(FlowSpacing.md))
                        Text(
                            text = "Flow Launcher v${BuildConfig.VERSION_NAME}\n100% offline-first · zero ads · zero trackers.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsHubRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = FlowSpacing.lg, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(FlowSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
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
