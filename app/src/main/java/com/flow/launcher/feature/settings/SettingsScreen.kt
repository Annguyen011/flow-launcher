package com.flow.launcher.feature.settings

import android.app.WallpaperManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.flow.launcher.BuildConfig
import com.flow.launcher.R
import com.flow.launcher.core.designsystem.CURATED_THEMES
import com.flow.launcher.core.designsystem.FlowSpacing
import com.flow.launcher.core.designsystem.ThemePreviewCard
import com.flow.launcher.core.designsystem.previewSpec
import com.flow.launcher.core.designsystem.wallpaperResId
import com.flow.launcher.core.preferences.AppLanguageOption
import com.flow.launcher.core.preferences.AppSortOrder
import com.flow.launcher.core.preferences.AppViewLayoutOption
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

private data class PickerSheetState(
    val title: String,
    val options: List<Pair<String, () -> Unit>>,
    val selectedLabel: String
)

/**
 * Clean, zero-clutter Settings inspired by iOS & Lucian.lab:
 * - No cluttered chip clouds.
 * - Grouped rounded cards with thin hairline dividers.
 * - Single-line value rows that open minimalist bottom-sheet pickers on tap.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val isVi = when (s.language) {
        AppLanguageOption.VIETNAMESE -> true
        AppLanguageOption.ENGLISH -> false
        AppLanguageOption.SYSTEM -> config.locales[0]?.language?.equals("vi", ignoreCase = true) == true
    }
    fun t(vi: String, en: String): String = if (isVi) vi else en

    var currentPage by remember { mutableStateOf(SettingsPage.HUB) }
    var activePicker by remember { mutableStateOf<PickerSheetState?>(null) }
    var showCityDialog by remember { mutableStateOf(false) }
    var cityInput by remember { mutableStateOf(s.weatherCity) }

    val accentSwatches = listOf(
        0xFF90CAF9L,
        0xFF6EE7B7L,
        0xFF9D7CD8L,
        0xFFFFB74DL,
        0xFFF48FB1L,
        0xFFFFFFFFL
    )

    val pageTitle = when (currentPage) {
        SettingsPage.HUB -> stringResource(R.string.settings)
        SettingsPage.APPEARANCE -> stringResource(R.string.cat_appearance)
        SettingsPage.HOME_WIDGETS -> stringResource(R.string.cat_home_screen)
        SettingsPage.APPS_NAV -> stringResource(R.string.cat_applications)
        SettingsPage.GESTURES -> stringResource(R.string.cat_gestures)
        SettingsPage.NOTIFICATIONS_WELLBEING -> stringResource(R.string.cat_notifications)
        SettingsPage.SYSTEM_BACKUP -> stringResource(R.string.cat_advanced)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Minimal top navigation bar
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
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        when (currentPage) {
            SettingsPage.HUB -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = FlowSpacing.xxl, top = FlowSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(FlowSpacing.xl)
                ) {
                    // Curated 5-theme visual carousel
                    item(key = "hub_themes") {
                        Column(verticalArrangement = Arrangement.spacedBy(FlowSpacing.sm)) {
                            Text(
                                text = "THEME · ${s.themePreset.previewSpec().name.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = FlowSpacing.xl)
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
                        }
                    }

                    // Group 1: Visual & Layout
                    item(key = "hub_group_1") {
                        SettingsCardGroup(modifier = Modifier.padding(horizontal = FlowSpacing.lg)) {
                            HubNavRow(
                                icon = Icons.Outlined.Palette,
                                title = stringResource(R.string.cat_appearance),
                                value = s.themePreset.previewSpec().name,
                                onClick = { currentPage = SettingsPage.APPEARANCE }
                            )
                            HairlineDivider()
                            HubNavRow(
                                icon = Icons.Outlined.Home,
                                title = stringResource(R.string.cat_home_screen),
                                value = s.clockStyle.prettyName(),
                                onClick = { currentPage = SettingsPage.HOME_WIDGETS }
                            )
                            HairlineDivider()
                            HubNavRow(
                                icon = Icons.Outlined.Apps,
                                title = stringResource(R.string.cat_applications),
                                value = "${state.allApps.size} apps",
                                onClick = { currentPage = SettingsPage.APPS_NAV }
                            )
                        }
                    }

                    // Group 2: Behavior & System
                    item(key = "hub_group_2") {
                        SettingsCardGroup(modifier = Modifier.padding(horizontal = FlowSpacing.lg)) {
                            HubNavRow(
                                icon = Icons.Outlined.TouchApp,
                                title = t("Cử chỉ", "Gestures"),
                                value = s.swipeUpAction.prettyName(isVi),
                                onClick = { currentPage = SettingsPage.GESTURES }
                            )
                            HairlineDivider()
                            HubNavRow(
                                icon = Icons.Outlined.Notifications,
                                title = t("Thông báo & Tập trung", "Notifications & Focus"),
                                value = if (s.focusModeEnabled) t("Đang tập trung", "Focus On") else t("Bình thường", "Normal"),
                                onClick = { currentPage = SettingsPage.NOTIFICATIONS_WELLBEING }
                            )
                            HairlineDivider()
                            HubNavRow(
                                icon = Icons.Outlined.Language,
                                title = t("Ngôn ngữ", "Language"),
                                value = s.language.prettyName(isVi),
                                onClick = {
                                    activePicker = PickerSheetState(
                                        title = t("Chọn ngôn ngữ", "Choose Language"),
                                        selectedLabel = s.language.prettyName(isVi),
                                        options = AppLanguageOption.entries.map { opt ->
                                            opt.prettyName(isVi) to { viewModel.setLanguage(opt) }
                                        }
                                    )
                                }
                            )
                            HairlineDivider()
                            HubNavRow(
                                icon = Icons.Outlined.Settings,
                                title = t("Sao lưu & Hệ thống", "Backup & System"),
                                value = if (state.isDefaultLauncher) t("Mặc định ✓", "Default ✓") else t("Cài đặt", "Setup"),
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
                    verticalArrangement = Arrangement.spacedBy(FlowSpacing.lg)
                ) {
                    item {
                        SectionLabel(t("HÌNH NỀN & BIỂU TƯỢNG", "WALLPAPER & ICONS"))
                        SettingsCardGroup {
                            ToggleRow(t("Dùng hình nền của Theme", "Use Theme Wallpaper"), s.useThemeWallpaper) { v ->
                                viewModel.updateSettings { it.copy(useThemeWallpaper = v) }
                            }
                            HairlineDivider()
                            ToggleRow(t("Biểu tượng Custom theo Theme", "Custom Theme Icons"), s.useThemeIcons) { v ->
                                viewModel.updateSettings { it.copy(useThemeIcons = v) }
                            }
                            HairlineDivider()
                            ActionRow(t("Đặt làm hình nền hệ thống", "Set as System Wallpaper"), t("Áp dụng", "Apply")) {
                                runCatching {
                                    WallpaperManager.getInstance(context).setResource(s.themePreset.wallpaperResId())
                                    Toast.makeText(context, t("Đã cập nhật hình nền", "Wallpaper applied"), Toast.LENGTH_SHORT).show()
                                }
                            }
                            HairlineDivider()
                            PickerRow(t("Hình dáng biểu tượng", "Icon Shape"), s.iconShape.prettyName()) {
                                activePicker = PickerSheetState(
                                    title = t("Hình dáng biểu tượng", "Icon Shape"),
                                    selectedLabel = s.iconShape.prettyName(),
                                    options = IconShapeOption.entries.map { opt ->
                                        opt.prettyName() to { viewModel.updateSettings { it.copy(iconShape = opt) } }
                                    }
                                )
                            }
                            if (state.installedIconPacks.isNotEmpty()) {
                                HairlineDivider()
                                val currentPack = state.installedIconPacks
                                    .firstOrNull { it.packageName == s.iconPackPackage }?.label ?: "Built-in"
                                PickerRow("Icon Pack", currentPack) {
                                    activePicker = PickerSheetState(
                                        title = "Icon Pack",
                                        selectedLabel = currentPack,
                                        options = listOf("Built-in" to {
                                            viewModel.updateSettings { it.copy(iconPackPackage = "") }
                                        }) + state.installedIconPacks.map { pack ->
                                            pack.label to {
                                                viewModel.updateSettings { it.copy(iconPackPackage = pack.packageName) }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        SectionLabel("STYLE & TYPOGRAPHY")
                        SettingsCardGroup {
                            // Accent swatch row inside card
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = FlowSpacing.lg, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Accent", style = MaterialTheme.typography.bodyLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    accentSwatches.forEach { hex ->
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(Color(hex))
                                                .border(
                                                    width = if (s.accentColorHex == hex) 2.5.dp else 1.dp,
                                                    color = if (s.accentColorHex == hex) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                                    shape = CircleShape
                                                )
                                                .clickable { viewModel.updateSettings { it.copy(accentColorHex = hex) } }
                                        )
                                    }
                                }
                            }
                            HairlineDivider()
                            PickerRow("Font Family", s.fontFamily.prettyName()) {
                                activePicker = PickerSheetState(
                                    title = "Font Family",
                                    selectedLabel = s.fontFamily.prettyName(),
                                    options = FontFamilyOption.entries.map { opt ->
                                        opt.prettyName() to { viewModel.updateSettings { it.copy(fontFamily = opt) } }
                                    }
                                )
                            }
                            HairlineDivider()
                            SliderRow("Icon Size", "${s.iconSizeDp}dp", s.iconSizeDp.toFloat(), 28f..52f) { v ->
                                viewModel.updateSettings { it.copy(iconSizeDp = v.toInt()) }
                            }
                            HairlineDivider()
                            SliderRow("Font Scale", "${String.format("%.1f", s.fontScale)}x", s.fontScale, 0.85f..1.25f) { v ->
                                viewModel.updateSettings { it.copy(fontScale = v) }
                            }
                            HairlineDivider()
                            SliderRow("Wallpaper Dim", "${(s.wallpaperScrimAlpha * 100).toInt()}%", s.wallpaperScrimAlpha, 0.1f..0.7f) { v ->
                                viewModel.updateSettings { it.copy(wallpaperScrimAlpha = v) }
                            }
                        }
                    }

                    item {
                        SectionLabel("MINIMALISM")
                        SettingsCardGroup {
                            ToggleRow("Show App Icons", s.showAppIcons) { v ->
                                viewModel.updateSettings { it.copy(showAppIcons = v) }
                            }
                            HairlineDivider()
                            ToggleRow("Ultra-Minimal Home", s.ultraMinimalMode) { v ->
                                viewModel.updateSettings { it.copy(ultraMinimalMode = v) }
                            }
                            HairlineDivider()
                            ToggleRow("Haptic Feedback", s.hapticFeedback) { v ->
                                viewModel.updateSettings { it.copy(hapticFeedback = v) }
                            }
                        }
                    }
                }
            }

            SettingsPage.HOME_WIDGETS -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(FlowSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(FlowSpacing.lg)
                ) {
                    item {
                        SectionLabel("LAYOUT & CLOCK")
                        SettingsCardGroup {
                            PickerRow("Alignment", s.homeAlignment.prettyName()) {
                                activePicker = PickerSheetState(
                                    title = "Home Alignment",
                                    selectedLabel = s.homeAlignment.prettyName(),
                                    options = HomeAlignmentOption.entries.map { opt ->
                                        opt.prettyName() to { viewModel.updateSettings { it.copy(homeAlignment = opt) } }
                                    }
                                )
                            }
                            HairlineDivider()
                            PickerRow("Clock Style", s.clockStyle.prettyName()) {
                                activePicker = PickerSheetState(
                                    title = "Clock Style",
                                    selectedLabel = s.clockStyle.prettyName(),
                                    options = ClockStyleOption.entries.map { opt ->
                                        opt.prettyName() to { viewModel.updateSettings { it.copy(clockStyle = opt) } }
                                    }
                                )
                            }
                            HairlineDivider()
                            ToggleRow("Show Clock", s.showClock) { v -> viewModel.updateSettings { it.copy(showClock = v) } }
                            HairlineDivider()
                            ToggleRow("24-Hour Format", s.use24HourClock) { v -> viewModel.updateSettings { it.copy(use24HourClock = v) } }
                            HairlineDivider()
                            ToggleRow("Show Date", s.showDate) { v -> viewModel.updateSettings { it.copy(showDate = v) } }
                        }
                    }

                    item {
                        SectionLabel(t("THÔNG SỐ HỆ THỐNG (HUD)", "SYSTEM MONITOR HUD"))
                        SettingsCardGroup {
                            ToggleRow(t("Hiển thị thanh thông số", "Show System Stats Bar"), s.showSystemStatsBar) { v ->
                                viewModel.updateSettings { it.copy(showSystemStatsBar = v) }
                            }
                            if (s.showSystemStatsBar) {
                                HairlineDivider()
                                ToggleRow(t("Bộ nhớ RAM", "RAM Usage"), s.showRamStat) { v ->
                                    viewModel.updateSettings { it.copy(showRamStat = v) }
                                }
                                HairlineDivider()
                                ToggleRow(t("Bộ nhớ trong (ROM)", "Storage Space"), s.showStorageStat) { v ->
                                    viewModel.updateSettings { it.copy(showStorageStat = v) }
                                }
                                HairlineDivider()
                                ToggleRow(t("Nhiệt độ pin", "Battery Temperature"), s.showBatteryTempStat) { v ->
                                    viewModel.updateSettings { it.copy(showBatteryTempStat = v) }
                                }
                                HairlineDivider()
                                ToggleRow(t("Trạng thái mạng (Wi-Fi / 4G)", "Network Status"), s.showNetworkStat) { v ->
                                    viewModel.updateSettings { it.copy(showNetworkStat = v) }
                                }
                            }
                        }
                    }

                    item {
                        SectionLabel(t("TIỆN ÍCH TÍCH HỢP", "BUILT-IN WIDGETS"))
                        SettingsCardGroup {
                            ToggleRow("Battery Status", s.showBatteryWidget) { v -> viewModel.updateSettings { it.copy(showBatteryWidget = v) } }
                            HairlineDivider()
                            ToggleRow("Music Controls", s.showMusicWidget) { v -> viewModel.updateSettings { it.copy(showMusicWidget = v) } }
                            HairlineDivider()
                            ToggleRow("Calendar Events", s.showCalendarWidget) { v ->
                                if (v && !viewModel.hasCalendarPermission()) viewModel.requestCalendarPermission()
                                viewModel.updateSettings { it.copy(showCalendarWidget = v) }
                            }
                            HairlineDivider()
                            ToggleRow("Weather", s.showWeatherWidget) { v -> viewModel.updateSettings { it.copy(showWeatherWidget = v) } }
                            if (s.showWeatherWidget) {
                                HairlineDivider()
                                ActionRow("Weather City", s.weatherCity) { showCityDialog = !showCityDialog }
                            }
                            HairlineDivider()
                            ToggleRow("Bottom Quick Bar", s.showSearchButton) { v -> viewModel.updateSettings { it.copy(showSearchButton = v) } }
                        }

                        if (s.showWeatherWidget && showCityDialog) {
                            Spacer(modifier = Modifier.height(FlowSpacing.sm))
                            SettingsCardGroup {
                                Column(modifier = Modifier.padding(FlowSpacing.md)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = cityInput,
                                            onValueChange = { cityInput = it },
                                            placeholder = { Text("Enter city name") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = { viewModel.searchWeatherCity(cityInput) }) {
                                            Text("Find")
                                        }
                                    }
                                    state.citySearchResults.forEach { res ->
                                        TextButton(onClick = {
                                            cityInput = res.name
                                            viewModel.selectWeatherCity(res)
                                            showCityDialog = false
                                        }) {
                                            Text("${res.name}${res.country?.let { ", $it" }.orEmpty()}")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SectionLabel("ANDROID WIDGETS")
                        SettingsCardGroup {
                            ActionRow(stringResource(R.string.add_widget), "+") {
                                viewModel.setShowWidgetPicker(true)
                            }
                            state.widgetSlots.forEach { slot ->
                                HairlineDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = FlowSpacing.lg, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Widget #${slot.appWidgetId} (${slot.heightDp}dp)", style = MaterialTheme.typography.bodyMedium)
                                    Row {
                                        TextButton(onClick = { viewModel.resizeWidget(slot.appWidgetId, slot.heightDp - 32) }) { Text("-") }
                                        TextButton(onClick = { viewModel.resizeWidget(slot.appWidgetId, slot.heightDp + 32) }) { Text("+") }
                                        TextButton(onClick = { viewModel.removeWidget(slot.appWidgetId) }) { Text("Remove") }
                                    }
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
                    verticalArrangement = Arrangement.spacedBy(FlowSpacing.lg)
                ) {
                    item {
                        SectionLabel(t("ĐIỀU HƯỚNG & HIỂN THỊ", "NAVIGATION & DISPLAY"))
                        SettingsCardGroup {
                            PickerRow(t("Kiểu hiển thị danh sách", "App List Style"), s.appViewLayout.prettyName(isVi)) {
                                activePicker = PickerSheetState(
                                    title = t("Kiểu hiển thị danh sách", "App List Style"),
                                    selectedLabel = s.appViewLayout.prettyName(isVi),
                                    options = AppViewLayoutOption.entries.map { opt ->
                                        opt.prettyName(isVi) to { viewModel.updateSettings { it.copy(appViewLayout = opt) } }
                                    }
                                )
                            }
                            HairlineDivider()
                            ToggleRow(t("Thanh trượt A–Z", "A–Z Scrollbar Slider"), s.showAlphabetScrollbar) { v ->
                                viewModel.updateSettings { it.copy(showAlphabetScrollbar = v) }
                            }
                            HairlineDivider()
                            PickerRow("Preferred Hand", s.handedness.prettyName()) {
                                activePicker = PickerSheetState(
                                    title = "Preferred Hand",
                                    selectedLabel = s.handedness.prettyName(),
                                    options = HandednessOption.entries.map { opt ->
                                        opt.prettyName() to { viewModel.updateSettings { it.copy(handedness = opt) } }
                                    }
                                )
                            }
                            HairlineDivider()
                            PickerRow("App Sort Order", s.appSortOrder.prettyName()) {
                                activePicker = PickerSheetState(
                                    title = "App Sort Order",
                                    selectedLabel = s.appSortOrder.prettyName(),
                                    options = AppSortOrder.entries.map { opt ->
                                        opt.prettyName() to { viewModel.updateSettings { it.copy(appSortOrder = opt) } }
                                    }
                                )
                            }
                            HairlineDivider()
                            ToggleRow("Show Favorite Labels", s.showFavoriteLabels) { v ->
                                viewModel.updateSettings { it.copy(showFavoriteLabels = v) }
                            }
                            HairlineDivider()
                            ToggleRow("Save Search History", s.enableSearchHistory) { v ->
                                viewModel.updateSettings { it.copy(enableSearchHistory = v) }
                            }
                            HairlineDivider()
                            ToggleRow("Auto-Open Single Match", s.autoOpenSingleResult) { v ->
                                viewModel.updateSettings { it.copy(autoOpenSingleResult = v) }
                            }
                        }
                    }

                    if (state.favoriteApps.isNotEmpty()) {
                        item {
                            SectionLabel("FAVORITES ORDER")
                            SettingsCardGroup {
                                state.favoriteApps.forEachIndexed { idx, app ->
                                    if (idx > 0) HairlineDivider()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = FlowSpacing.lg, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(app.displayLabel, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                                        IconButton(
                                            enabled = idx > 0,
                                            onClick = {
                                                val keys = state.favoriteApps.map { it.id }.toMutableList()
                                                val tmp = keys[idx - 1]; keys[idx - 1] = keys[idx]; keys[idx] = tmp
                                                viewModel.reorderFavorites(keys)
                                            }
                                        ) { Icon(Icons.Outlined.ArrowUpward, contentDescription = "Up", modifier = Modifier.size(18.dp)) }
                                        IconButton(
                                            enabled = idx < state.favoriteApps.lastIndex,
                                            onClick = {
                                                val keys = state.favoriteApps.map { it.id }.toMutableList()
                                                val tmp = keys[idx + 1]; keys[idx + 1] = keys[idx]; keys[idx] = tmp
                                                viewModel.reorderFavorites(keys)
                                            }
                                        ) { Icon(Icons.Outlined.ArrowDownward, contentDescription = "Down", modifier = Modifier.size(18.dp)) }
                                    }
                                }
                            }
                        }
                    }

                    val hiddenApps = state.allApps.filter { it.isHidden }
                    if (hiddenApps.isNotEmpty()) {
                        item {
                            SectionLabel("HIDDEN APPS (${hiddenApps.size})")
                            SettingsCardGroup {
                                hiddenApps.forEachIndexed { idx, app ->
                                    if (idx > 0) HairlineDivider()
                                    ActionRow(app.displayLabel, "Show") {
                                        viewModel.setAppHidden(app, false)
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
                    verticalArrangement = Arrangement.spacedBy(FlowSpacing.lg)
                ) {
                    item {
                        SectionLabel(t("CỬ CHỈ MÀN HÌNH CHÍNH", "HOME GESTURES"))
                        SettingsCardGroup {
                            GesturePickerRow(t("Vuốt lên", "Swipe Up"), s.swipeUpAction, isVi) {
                                activePicker = gesturePicker(t("Vuốt lên", "Swipe Up"), s.swipeUpAction, isVi) { a ->
                                    viewModel.updateSettings { it.copy(swipeUpAction = a) }
                                }
                            }
                            HairlineDivider()
                            GesturePickerRow(t("Vuốt xuống", "Swipe Down"), s.swipeDownAction, isVi) {
                                activePicker = gesturePicker(t("Vuốt xuống", "Swipe Down"), s.swipeDownAction, isVi) { a ->
                                    viewModel.updateSettings { it.copy(swipeDownAction = a) }
                                }
                            }
                            HairlineDivider()
                            GesturePickerRow(t("Vuốt trái", "Swipe Left"), s.swipeLeftAction, isVi) {
                                activePicker = gesturePicker(t("Vuốt trái", "Swipe Left"), s.swipeLeftAction, isVi) { a ->
                                    viewModel.updateSettings { it.copy(swipeLeftAction = a) }
                                }
                            }
                            HairlineDivider()
                            GesturePickerRow(t("Vuốt phải", "Swipe Right"), s.swipeRightAction, isVi) {
                                activePicker = gesturePicker(t("Vuốt phải", "Swipe Right"), s.swipeRightAction, isVi) { a ->
                                    viewModel.updateSettings { it.copy(swipeRightAction = a) }
                                }
                            }
                            HairlineDivider()
                            GesturePickerRow(t("Chạm 2 lần", "Double Tap"), s.doubleTapAction, isVi) {
                                activePicker = gesturePicker(t("Chạm 2 lần", "Double Tap"), s.doubleTapAction, isVi) { a ->
                                    viewModel.updateSettings { it.copy(doubleTapAction = a) }
                                }
                            }
                            HairlineDivider()
                            GesturePickerRow(t("Nhấn giữ màn hình", "Long Press Home"), s.longPressHomeAction, isVi) {
                                activePicker = gesturePicker(t("Nhấn giữ màn hình", "Long Press Home"), s.longPressHomeAction, isVi) { a ->
                                    viewModel.updateSettings { it.copy(longPressHomeAction = a) }
                                }
                            }
                        }
                    }

                    item {
                        SectionLabel("OPTIONAL SERVICE")
                        SettingsCardGroup {
                            ActionRow(
                                title = "Lock Screen & Recents Accessibility",
                                value = if (viewModel.isAccessibilityEnabled()) "Enabled" else "Off"
                            ) {
                                viewModel.openAccessibilitySettings()
                            }
                        }
                    }
                }
            }

            SettingsPage.NOTIFICATIONS_WELLBEING -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(FlowSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(FlowSpacing.lg)
                ) {
                    item {
                        SectionLabel("NOTIFICATIONS")
                        SettingsCardGroup {
                            ActionRow(
                                title = "Notification Access",
                                value = if (viewModel.hasNotificationAccess()) "Granted" else "Grant"
                            ) { viewModel.openNotificationAccess() }
                            HairlineDivider()
                            ToggleRow("Unread Badges", s.showNotificationBadges) { v ->
                                viewModel.updateSettings { it.copy(showNotificationBadges = v) }
                            }
                            HairlineDivider()
                            ToggleRow("Inline Previews", s.showNotificationPreviews) { v ->
                                viewModel.updateSettings { it.copy(showNotificationPreviews = v) }
                            }
                            HairlineDivider()
                            ToggleRow("Hide Sensitive Content", s.hideSensitiveNotificationContent) { v ->
                                viewModel.updateSettings { it.copy(hideSensitiveNotificationContent = v) }
                            }
                        }
                    }

                    item {
                        SectionLabel("DIGITAL WELLBEING")
                        SettingsCardGroup {
                            ToggleRow("Focus Mode", s.focusModeEnabled) { v ->
                                viewModel.updateSettings { it.copy(focusModeEnabled = v) }
                            }
                            HairlineDivider()
                            ToggleRow("Daily Goal Reminders", s.showUsageReminders) { v ->
                                viewModel.updateSettings { it.copy(showUsageReminders = v) }
                            }
                            HairlineDivider()
                            ActionRow(
                                title = "Usage Access",
                                value = if (viewModel.hasUsagePermission()) "Granted" else "Grant"
                            ) { viewModel.openUsageAccess() }
                        }
                    }

                    if (state.todayUsage.isNotEmpty()) {
                        item {
                            SectionLabel("TODAY'S SCREEN TIME")
                            SettingsCardGroup {
                                state.todayUsage.take(6).forEachIndexed { idx, u ->
                                    if (idx > 0) HairlineDivider()
                                    ActionRow(
                                        title = u.label,
                                        value = "${u.totalMinutesToday}m" + (u.dailyGoalMinutes?.let { " / ${it}m" }.orEmpty())
                                    ) {
                                        val nextGoal = when (u.dailyGoalMinutes) { null -> 30; 30 -> 60; 60 -> 120; else -> 0 }
                                        viewModel.setDailyUsageGoal(u.packageName, nextGoal)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SettingsPage.SYSTEM_BACKUP -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(FlowSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(FlowSpacing.lg)
                ) {
                    item {
                        SectionLabel(t("CHUNG", "GENERAL"))
                        SettingsCardGroup {
                            PickerRow(t("Ngôn ngữ", "Language"), s.language.prettyName(isVi)) {
                                activePicker = PickerSheetState(
                                    title = t("Chọn ngôn ngữ", "Choose Language"),
                                    selectedLabel = s.language.prettyName(isVi),
                                    options = AppLanguageOption.entries.map { opt ->
                                        opt.prettyName(isVi) to { viewModel.setLanguage(opt) }
                                    }
                                )
                            }
                            HairlineDivider()
                            ActionRow(
                                title = t("Launcher mặc định", "Default Home App"),
                                value = if (state.isDefaultLauncher) t("Đang bật", "Active") else t("Thiết lập", "Set Default")
                            ) { viewModel.requestDefaultLauncher() }
                            HairlineDivider()
                            ActionRow(t("Dọn bộ nhớ đệm icon", "Clear Icon Cache"), t("Dọn", "Clean")) {
                                viewModel.iconCache.clear()
                                viewModel.refreshEnvironmentState()
                                Toast.makeText(context, t("Đã dọn bộ nhớ đệm", "Cache cleared"), Toast.LENGTH_SHORT).show()
                            }
                        }
                    }

                    item {
                        SectionLabel("BACKUP & RESTORE")
                        SettingsCardGroup {
                            ActionRow("Export Configuration", "JSON") { onExportBackup() }
                            HairlineDivider()
                            ActionRow("Import Configuration", "JSON") { onImportBackup() }
                            HairlineDivider()
                            ActionRow("Reset Settings", "Defaults") { viewModel.resetSettingsToDefaults() }
                        }
                    }

                    item {
                        Text(
                            text = "Flow Launcher v${BuildConfig.VERSION_NAME} · Offline-first · Zero ads & trackers",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = FlowSpacing.sm)
                        )
                    }
                }
            }
        }
    }

    // Minimalist bottom sheet picker (replaces all cluttered chip grids!)
    activePicker?.let { picker ->
        ModalBottomSheet(onDismissRequest = { activePicker = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = FlowSpacing.xl)
            ) {
                Text(
                    text = picker.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = FlowSpacing.xl, vertical = FlowSpacing.sm)
                )
                picker.options.forEach { (label, onSelect) ->
                    val isSelected = label == picker.selectedLabel
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelect()
                                activePicker = null
                            }
                            .padding(horizontal = FlowSpacing.xl, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun gesturePicker(
    title: String,
    current: GestureAction,
    isVi: Boolean,
    onSelect: (GestureAction) -> Unit
): PickerSheetState = PickerSheetState(
    title = title,
    selectedLabel = current.prettyName(isVi),
    options = GestureAction.entries.map { act -> act.prettyName(isVi) to { onSelect(act) } }
)

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = FlowSpacing.sm, bottom = 6.dp)
    )
}

@Composable
private fun SettingsCardGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
        content = content
    )
}

@Composable
private fun HairlineDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = FlowSpacing.lg),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    )
}

@Composable
private fun HubNavRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = FlowSpacing.lg, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(FlowSpacing.md))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun PickerRow(title: String, value: String, onClick: () -> Unit) {
    ActionRow(title = title, value = value, showChevron = true, onClick = onClick)
}

@Composable
private fun GesturePickerRow(title: String, action: GestureAction, isVi: Boolean, onClick: () -> Unit) {
    PickerRow(title = title, value = action.prettyName(isVi), onClick = onClick)
}

@Composable
private fun ActionRow(
    title: String,
    value: String,
    showChevron: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = FlowSpacing.lg, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1
        )
        if (showChevron) {
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = FlowSpacing.lg, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FlowSpacing.lg, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(valueText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}

private fun IconShapeOption.prettyName(): String = when (this) {
    IconShapeOption.SYSTEM -> "System"
    IconShapeOption.CIRCLE -> "Circle"
    IconShapeOption.SQUIRCLE -> "Squircle"
    IconShapeOption.ROUNDED_SQUARE -> "Rounded"
}

private fun FontFamilyOption.prettyName(): String = when (this) {
    FontFamilyOption.SANS -> "Sans"
    FontFamilyOption.SERIF -> "Serif"
    FontFamilyOption.MONOSPACE -> "Mono"
}

private fun HomeAlignmentOption.prettyName(): String = when (this) {
    HomeAlignmentOption.LEFT -> "Top"
    HomeAlignmentOption.CENTER -> "Center"
    HomeAlignmentOption.BOTTOM_ONE_HANDED -> "One-Handed"
}

private fun ClockStyleOption.prettyName(): String = when (this) {
    ClockStyleOption.DIGITAL_MINIMAL -> "Minimal"
    ClockStyleOption.DIGITAL_BOLD -> "Bold"
    ClockStyleOption.ANALOG -> "Analog"
}

private fun HandednessOption.prettyName(): String = when (this) {
    HandednessOption.RIGHT -> "Right"
    HandednessOption.LEFT -> "Left"
}

private fun AppSortOrder.prettyName(): String = when (this) {
    AppSortOrder.ALPHABETICAL -> "A – Z"
    AppSortOrder.FREQUENCY -> "Most Used"
}

private fun AppViewLayoutOption.prettyName(isVi: Boolean = false): String = when (this) {
    AppViewLayoutOption.LIST -> if (isVi) "Danh sách (Nhanh nhất)" else "List (Fastest)"
    AppViewLayoutOption.FLOWCHART -> if (isVi) "Sơ đồ luồng (Flowchart)" else "Flowchart"
    AppViewLayoutOption.DIAGRAM -> if (isVi) "Biểu đồ nhánh (Diagram)" else "Diagram / Mindmap"
    AppViewLayoutOption.GRID -> if (isVi) "Lưới 4 cột (Grid)" else "Compact Grid"
}

private fun AppLanguageOption.prettyName(isVi: Boolean = false): String = when (this) {
    AppLanguageOption.SYSTEM -> if (isVi) "Theo hệ thống" else "System"
    AppLanguageOption.VIETNAMESE -> "Tiếng Việt"
    AppLanguageOption.ENGLISH -> "English"
}

private fun GestureAction.prettyName(isVi: Boolean = false): String = when (this) {
    GestureAction.NONE -> if (isVi) "Không" else "None"
    GestureAction.OPEN_RECENTS -> if (isVi) "Ứng dụng gần đây" else "Recent Apps"
    GestureAction.OPEN_SEARCH -> if (isVi) "Tìm kiếm" else "Search"
    GestureAction.OPEN_APP_LIST -> if (isVi) "Tất cả ứng dụng" else "All Apps"
    GestureAction.OPEN_QUICK_PANEL -> if (isVi) "Bảng truy cập nhanh" else "Quick Panel"
    GestureAction.OPEN_SETTINGS -> if (isVi) "Cài đặt" else "Settings"
    GestureAction.EXPAND_NOTIFICATIONS -> if (isVi) "Mở thanh thông báo" else "Notifications"
    GestureAction.LOCK_SCREEN -> if (isVi) "Khóa màn hình" else "Lock Screen"
    GestureAction.TOGGLE_FOCUS_MODE -> if (isVi) "Chế độ tập trung" else "Focus Mode"
}
