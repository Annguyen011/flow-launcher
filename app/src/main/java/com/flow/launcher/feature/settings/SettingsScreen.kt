package com.flow.launcher.feature.settings

import android.app.WallpaperManager
import android.graphics.BitmapFactory
import android.widget.Toast
import java.util.Locale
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
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DeviceThermostat
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.PhotoSizeSelectLarge
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwipeDown
import androidx.compose.material.icons.outlined.SwipeLeft
import androidx.compose.material.icons.outlined.SwipeRight
import androidx.compose.material.icons.outlined.SwipeUp
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.Wifi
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import com.flow.launcher.data.update.AppUpdateState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.flow.launcher.R
import com.flow.launcher.core.designsystem.CURATED_THEMES
import com.flow.launcher.core.designsystem.FlowSpacing
import com.flow.launcher.core.designsystem.ThemePreviewCard
import com.flow.launcher.core.designsystem.previewSpec
import com.flow.launcher.core.designsystem.wallpaperResId
import com.flow.launcher.core.platform.OemCompatibilityHelper
import com.flow.launcher.core.preferences.AppLanguageOption
import com.flow.launcher.core.preferences.AppSortOrder
import com.flow.launcher.core.preferences.AppViewLayoutOption
import com.flow.launcher.core.preferences.ClockStyleOption
import com.flow.launcher.core.preferences.CustomThemeConfig
import com.flow.launcher.core.preferences.FocusProfileMode
import com.flow.launcher.core.preferences.FontFamilyOption
import com.flow.launcher.core.preferences.GestureAction
import com.flow.launcher.core.preferences.HandednessOption
import com.flow.launcher.core.preferences.HomeAlignmentOption
import com.flow.launcher.core.preferences.IconShapeOption
import com.flow.launcher.core.preferences.SmartIconStyle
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
 * Visual, icon-guided Settings inspired by iOS & Lucian.lab:
 * - Every single row has a clear tinted icon badge for instant visual scanning.
 * - Visual theme preview cards & mini layout mode cards.
 * - Clean grouped cards + minimalist bottom-sheet pickers (zero chip clutter).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onExportThemeFile: (CustomThemeConfig) -> Unit = {},
    onImportThemeFile: () -> Unit = {},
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
    var showThemeStudio by remember { mutableStateOf(false) }
    var showFocusProfileEditor by remember { mutableStateOf(false) }
    var showStealthVault by remember { mutableStateOf(false) }
    var secretVersionTapCount by remember { mutableIntStateOf(0) }
    var lastSecretTapMs by remember { mutableLongStateOf(0L) }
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
        SettingsPage.APPEARANCE -> t("Giao diện", "Appearance")
        SettingsPage.HOME_WIDGETS -> t("Màn hình chính", "Home Screen")
        SettingsPage.APPS_NAV -> t("Ứng dụng & Hiển thị", "Apps & Display")
        SettingsPage.GESTURES -> t("Cử chỉ", "Gestures")
        SettingsPage.NOTIFICATIONS_WELLBEING -> t("Thông báo & Tập trung", "Notifications & Focus")
        SettingsPage.SYSTEM_BACKUP -> t("Sao lưu & Hệ thống", "Backup & System")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Minimal top bar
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

                    // Group 1: Visual & Layout (color-coded icon badges)
                    item(key = "hub_group_1") {
                        SettingsCardGroup(modifier = Modifier.padding(horizontal = FlowSpacing.lg)) {
                            HubNavRow(
                                icon = Icons.Outlined.Palette,
                                badgeColor = Color(0xFF60A5FA),
                                title = t("Giao diện", "Appearance"),
                                value = s.themePreset.previewSpec().name,
                                onClick = { currentPage = SettingsPage.APPEARANCE }
                            )
                            HairlineDivider()
                            HubNavRow(
                                icon = Icons.Outlined.Home,
                                badgeColor = Color(0xFF34D399),
                                title = t("Màn hình chính & HUD", "Home & System HUD"),
                                value = s.clockStyle.prettyName(),
                                onClick = { currentPage = SettingsPage.HOME_WIDGETS }
                            )
                            HairlineDivider()
                            HubNavRow(
                                icon = Icons.Outlined.Apps,
                                badgeColor = Color(0xFFA78BFA),
                                title = t("Ứng dụng & Kiểu xem", "Apps & Layout"),
                                value = s.appViewLayout.prettyName(isVi),
                                onClick = { currentPage = SettingsPage.APPS_NAV }
                            )
                        }
                    }

                    // Group 2: Behavior & System
                    item(key = "hub_group_2") {
                        SettingsCardGroup(modifier = Modifier.padding(horizontal = FlowSpacing.lg)) {
                            HubNavRow(
                                icon = Icons.Outlined.TouchApp,
                                badgeColor = Color(0xFFFBBF24),
                                title = t("Cử chỉ", "Gestures"),
                                value = s.swipeUpAction.prettyName(isVi),
                                onClick = { currentPage = SettingsPage.GESTURES }
                            )
                            HairlineDivider()
                            HubNavRow(
                                icon = Icons.Outlined.Notifications,
                                badgeColor = Color(0xFFF472B6),
                                title = t("Thông báo & Tập trung", "Notifications & Focus"),
                                value = if (s.focusModeEnabled) t("Đang tập trung", "Focus On") else t("Bình thường", "Normal"),
                                onClick = { currentPage = SettingsPage.NOTIFICATIONS_WELLBEING }
                            )
                            HairlineDivider()
                            HubNavRow(
                                icon = Icons.Outlined.Language,
                                badgeColor = Color(0xFF38BDF8),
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
                                badgeColor = Color(0xFF94A3B8),
                                title = t("Sao lưu & Hệ thống", "Backup & System"),
                                value = if (state.isDefaultLauncher) t("Mặc định ✓", "Default ✓") else t("Thiết lập", "Setup"),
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
                    // Visual Theme Carousel right inside Appearance Settings!
                    item {
                        SectionLabel(t("CHỌN GIAO DIỆN (THEME)", "CURATED THEMES"))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(FlowSpacing.md)
                        ) {
                            items(CURATED_THEMES, key = { "appear_${it.name}" }) { preset ->
                                ThemePreviewCard(
                                    preset = preset,
                                    iconShape = s.iconShape,
                                    selected = !s.useCustomTheme && s.themePreset == preset,
                                    onClick = {
                                        viewModel.updateSettings {
                                            it.copy(
                                                themePreset = preset,
                                                useCustomTheme = false,
                                                useDynamicColor = false
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // Visual 4-Card Smart Icon Style Picker
                    item {
                        SectionLabel(t("PHONG CÁCH ICON (SMART ENGINE)", "SMART ICON STYLE"))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(FlowSpacing.sm)
                        ) {
                            SmartIconStyle.entries.forEach { style ->
                                val selected = s.useThemeIcons && s.smartIconStyle == style
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                            else MaterialTheme.colorScheme.surface
                                        )
                                        .border(
                                            width = if (selected) 1.6.dp else 0.8.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable {
                                            viewModel.updateSettings {
                                                it.copy(useThemeIcons = true, smartIconStyle = style)
                                            }
                                        }
                                        .padding(vertical = 12.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(
                                                when (style) {
                                                    SmartIconStyle.GLASS -> MaterialTheme.colorScheme.surfaceVariant
                                                    SmartIconStyle.MONOCHROME -> Color.Transparent
                                                    SmartIconStyle.OUTLINE -> Color.Transparent
                                                    SmartIconStyle.MATERIAL_YOU -> MaterialTheme.colorScheme.primary
                                                }
                                            )
                                            .border(
                                                width = if (style == SmartIconStyle.OUTLINE) 1.8.dp else if (style == SmartIconStyle.GLASS) 1.dp else 0.dp,
                                                color = if (style == SmartIconStyle.OUTLINE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                shape = RoundedCornerShape(9.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = null,
                                            tint = if (style == SmartIconStyle.MATERIAL_YOU) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = style.prettyName(),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    item {
                        SectionLabel(t("THEME STUDIO (TẠO & CHIA SẺ)", "THEME STUDIO"))
                        SettingsCardGroup {
                            ActionRow(
                                icon = Icons.Outlined.Palette,
                                title = t("Mở Theme Studio", "Open Theme Studio"),
                                value = if (s.useCustomTheme) s.customTheme.name else t("Tạo / Xuất / Chia sẻ", "Create / Share")
                            ) {
                                showThemeStudio = true
                            }
                            if (s.useCustomTheme) {
                                HairlineDivider()
                                ToggleRow(
                                    icon = Icons.Outlined.AutoAwesome,
                                    label = t("Đang dùng Theme tự tạo", "Using Custom Theme"),
                                    checked = s.useCustomTheme
                                ) { v -> viewModel.updateSettings { it.copy(useCustomTheme = v) } }
                            }
                        }
                    }

                    item {
                        SectionLabel(t("HÌNH NỀN & BIỂU TƯỢNG", "WALLPAPER & ICONS"))
                        SettingsCardGroup {
                            ToggleRow(Icons.Outlined.Wallpaper, t("Dùng hình nền của Theme", "Use Theme Wallpaper"), s.useThemeWallpaper) { v ->
                                viewModel.updateSettings { it.copy(useThemeWallpaper = v) }
                            }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.TextFields, t("Hiện chữ dưới icon màn hình chính", "Show Home App Labels"), s.showFavoriteLabels) { v ->
                                viewModel.updateSettings { it.copy(showFavoriteLabels = v) }
                            }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.AutoAwesome, t("Biểu tượng Custom theo Theme", "Custom Theme Icons"), s.useThemeIcons) { v ->
                                viewModel.updateSettings { it.copy(useThemeIcons = v) }
                            }
                            if (s.useThemeIcons) {
                                HairlineDivider()
                                PickerRow(Icons.Outlined.Palette, t("Phong cách Icon (Smart Engine)", "Smart Icon Style"), s.smartIconStyle.prettyName()) {
                                    activePicker = PickerSheetState(
                                        title = t("Phong cách Icon", "Smart Icon Style"),
                                        selectedLabel = s.smartIconStyle.prettyName(),
                                        options = SmartIconStyle.entries.map { opt ->
                                            opt.prettyName() to { viewModel.updateSettings { it.copy(smartIconStyle = opt) } }
                                        }
                                    )
                                }
                            }
                            HairlineDivider()
                            ActionRow(Icons.Outlined.Image, t("Đặt làm hình nền hệ thống", "Set as System Wallpaper"), t("Áp dụng", "Apply")) {
                                runCatching {
                                    val bmp = BitmapFactory.decodeResource(context.resources, s.themePreset.wallpaperResId())
                                    if (bmp != null) {
                                        WallpaperManager.getInstance(context).setBitmap(bmp)
                                        bmp.recycle()
                                        Toast.makeText(context, t("Đã cập nhật hình nền", "Wallpaper applied"), Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                            HairlineDivider()
                            PickerRow(Icons.Outlined.Category, t("Hình dáng biểu tượng", "Icon Shape"), s.iconShape.prettyName()) {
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
                                    .firstOrNull { it.packageName == s.iconPackPackage }?.label ?: t("Tích hợp", "Built-in")
                                PickerRow(Icons.Outlined.Apps, "Icon Pack", currentPack) {
                                    activePicker = PickerSheetState(
                                        title = "Icon Pack",
                                        selectedLabel = currentPack,
                                        options = listOf(t("Tích hợp", "Built-in") to {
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
                        SectionLabel(t("MÀU SẮC & CHỮ", "STYLE & TYPOGRAPHY"))
                        SettingsCardGroup {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = FlowSpacing.lg, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RowIconBadge(Icons.Outlined.ColorLens)
                                Spacer(modifier = Modifier.width(FlowSpacing.md))
                                Text(t("Màu nhấn", "Accent"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    accentSwatches.forEach { hex ->
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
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
                            PickerRow(Icons.Outlined.TextFields, t("Kiểu chữ", "Font Family"), s.fontFamily.prettyName()) {
                                activePicker = PickerSheetState(
                                    title = t("Kiểu chữ", "Font Family"),
                                    selectedLabel = s.fontFamily.prettyName(),
                                    options = FontFamilyOption.entries.map { opt ->
                                        opt.prettyName() to { viewModel.updateSettings { it.copy(fontFamily = opt) } }
                                    }
                                )
                            }
                            HairlineDivider()
                            SliderRow(Icons.Outlined.PhotoSizeSelectLarge, t("Cỡ biểu tượng", "Icon Size"), "${s.iconSizeDp}dp", s.iconSizeDp.toFloat(), 28f..52f) { v ->
                                viewModel.updateSettings { it.copy(iconSizeDp = v.toInt()) }
                            }
                            HairlineDivider()
                            SliderRow(Icons.Outlined.FormatSize, t("Cỡ chữ", "Font Scale"), "${String.format(Locale.US, "%.1f", s.fontScale)}x", s.fontScale, 0.85f..1.25f) { v ->
                                viewModel.updateSettings { it.copy(fontScale = v) }
                            }
                            HairlineDivider()
                            SliderRow(Icons.Outlined.Contrast, t("Làm tối nền", "Wallpaper Dim"), "${(s.wallpaperScrimAlpha * 100).toInt()}%", s.wallpaperScrimAlpha, 0.1f..0.7f) { v ->
                                viewModel.updateSettings { it.copy(wallpaperScrimAlpha = v) }
                            }
                        }
                    }

                    item {
                        SectionLabel(t("TỐI GIẢN", "MINIMALISM"))
                        SettingsCardGroup {
                            ToggleRow(Icons.Outlined.Visibility, t("Hiện biểu tượng app", "Show App Icons"), s.showAppIcons) { v ->
                                viewModel.updateSettings { it.copy(showAppIcons = v) }
                            }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.VisibilityOff, t("Chế độ siêu tối giản", "Ultra-Minimal Home"), s.ultraMinimalMode) { v ->
                                viewModel.updateSettings { it.copy(ultraMinimalMode = v) }
                            }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.Vibration, t("Phản hồi rung", "Haptic Feedback"), s.hapticFeedback) { v ->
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
                        SectionLabel(t("BỐ CỤC & ĐỒNG HỒ", "LAYOUT & CLOCK"))
                        SettingsCardGroup {
                            PickerRow(Icons.Outlined.ViewAgenda, t("Vị trí màn hình chính", "Alignment"), s.homeAlignment.prettyName()) {
                                activePicker = PickerSheetState(
                                    title = t("Vị trí màn hình chính", "Home Alignment"),
                                    selectedLabel = s.homeAlignment.prettyName(),
                                    options = HomeAlignmentOption.entries.map { opt ->
                                        opt.prettyName() to { viewModel.updateSettings { it.copy(homeAlignment = opt) } }
                                    }
                                )
                            }
                            HairlineDivider()
                            PickerRow(Icons.Outlined.Schedule, t("Kiểu đồng hồ", "Clock Style"), s.clockStyle.prettyName()) {
                                activePicker = PickerSheetState(
                                    title = t("Kiểu đồng hồ", "Clock Style"),
                                    selectedLabel = s.clockStyle.prettyName(),
                                    options = ClockStyleOption.entries.map { opt ->
                                        opt.prettyName() to { viewModel.updateSettings { it.copy(clockStyle = opt) } }
                                    }
                                )
                            }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.Schedule, t("Hiển thị đồng hồ", "Show Clock"), s.showClock) { v -> viewModel.updateSettings { it.copy(showClock = v) } }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.Timer, t("Định dạng 24 giờ", "24-Hour Format"), s.use24HourClock) { v -> viewModel.updateSettings { it.copy(use24HourClock = v) } }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.CalendarToday, t("Hiển thị ngày tháng", "Show Date"), s.showDate) { v -> viewModel.updateSettings { it.copy(showDate = v) } }
                        }
                    }

                    item {
                        SectionLabel(t("THÔNG SỐ HỆ THỐNG (HUD)", "SYSTEM MONITOR HUD"))
                        SettingsCardGroup {
                            ToggleRow(Icons.Outlined.Memory, t("Hiển thị thanh thông số", "Show System Stats Bar"), s.showSystemStatsBar) { v ->
                                viewModel.updateSettings { it.copy(showSystemStatsBar = v) }
                            }
                            if (s.showSystemStatsBar) {
                                HairlineDivider()
                                ToggleRow(Icons.Outlined.Memory, t("Bộ nhớ RAM", "RAM Usage"), s.showRamStat) { v ->
                                    viewModel.updateSettings { it.copy(showRamStat = v) }
                                }
                                HairlineDivider()
                                ToggleRow(Icons.Outlined.Storage, t("Bộ nhớ trong (ROM)", "Storage Space"), s.showStorageStat) { v ->
                                    viewModel.updateSettings { it.copy(showStorageStat = v) }
                                }
                                HairlineDivider()
                                ToggleRow(Icons.Outlined.DeviceThermostat, t("Nhiệt độ pin", "Battery Temperature"), s.showBatteryTempStat) { v ->
                                    viewModel.updateSettings { it.copy(showBatteryTempStat = v) }
                                }
                                HairlineDivider()
                                ToggleRow(Icons.Outlined.Wifi, t("Trạng thái mạng (Wi-Fi / 4G)", "Network Status"), s.showNetworkStat) { v ->
                                    viewModel.updateSettings { it.copy(showNetworkStat = v) }
                                }
                            }
                        }
                    }

                    item {
                        SectionLabel(t("TIỆN ÍCH TÍCH HỢP", "BUILT-IN WIDGETS"))
                        SettingsCardGroup {
                            ToggleRow(Icons.Outlined.BatteryStd, t("Trạng thái pin", "Battery Status"), s.showBatteryWidget) { v -> viewModel.updateSettings { it.copy(showBatteryWidget = v) } }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.MusicNote, t("Điều khiển nhạc", "Music Controls"), s.showMusicWidget) { v -> viewModel.updateSettings { it.copy(showMusicWidget = v) } }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.CalendarToday, t("Lịch sự kiện", "Calendar Events"), s.showCalendarWidget) { v ->
                                if (v && !viewModel.hasCalendarPermission()) viewModel.requestCalendarPermission()
                                viewModel.updateSettings { it.copy(showCalendarWidget = v) }
                            }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.WbCloudy, t("Thời tiết", "Weather"), s.showWeatherWidget) { v -> viewModel.updateSettings { it.copy(showWeatherWidget = v) } }
                            if (s.showWeatherWidget) {
                                HairlineDivider()
                                ActionRow(Icons.Outlined.LocationCity, t("Thành phố", "Weather City"), s.weatherCity) { showCityDialog = !showCityDialog }
                            }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.Search, t("Thanh tìm kiếm dưới", "Bottom Quick Bar"), s.showSearchButton) { v -> viewModel.updateSettings { it.copy(showSearchButton = v) } }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.AutoAwesome, t("Chữ ký bản quyền trên Home", "Home Copyright Signature"), s.showHomeSignature) { v -> viewModel.updateSettings { it.copy(showHomeSignature = v) } }
                        }

                        if (s.showWeatherWidget && showCityDialog) {
                            Spacer(modifier = Modifier.height(FlowSpacing.sm))
                            SettingsCardGroup {
                                Column(modifier = Modifier.padding(FlowSpacing.md)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = cityInput,
                                            onValueChange = { cityInput = it },
                                            placeholder = { Text(t("Nhập tên thành phố", "Enter city name")) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = { viewModel.searchWeatherCity(cityInput) }) {
                                            Text(t("Tìm", "Find"))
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
                        SectionLabel(t("WIDGET ANDROID", "ANDROID WIDGETS"))
                        SettingsCardGroup {
                            ActionRow(Icons.Outlined.Widgets, stringResource(R.string.add_widget), "+") {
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
                                        TextButton(onClick = { viewModel.removeWidget(slot.appWidgetId) }) { Text(t("Xóa", "Remove")) }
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
                    // Visual mini cards for 4 App List Styles (List, Flowchart, Diagram, Grid)
                    item {
                        SectionLabel(t("CHỌN KIỂU HIỂN THỊ DANH SÁCH", "APP LIST LAYOUT STYLE"))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(FlowSpacing.sm)
                        ) {
                            LayoutModeVisualCard(
                                icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                                label = t("Danh sách", "List"),
                                selected = s.appViewLayout == AppViewLayoutOption.LIST,
                                onClick = { viewModel.updateSettings { it.copy(appViewLayout = AppViewLayoutOption.LIST) } },
                                modifier = Modifier.weight(1f)
                            )
                            LayoutModeVisualCard(
                                icon = Icons.Outlined.AccountTree,
                                label = "Flowchart",
                                selected = s.appViewLayout == AppViewLayoutOption.FLOWCHART,
                                onClick = { viewModel.updateSettings { it.copy(appViewLayout = AppViewLayoutOption.FLOWCHART) } },
                                modifier = Modifier.weight(1f)
                            )
                            LayoutModeVisualCard(
                                icon = Icons.Outlined.Hub,
                                label = "Diagram",
                                selected = s.appViewLayout == AppViewLayoutOption.DIAGRAM,
                                onClick = { viewModel.updateSettings { it.copy(appViewLayout = AppViewLayoutOption.DIAGRAM) } },
                                modifier = Modifier.weight(1f)
                            )
                            LayoutModeVisualCard(
                                icon = Icons.Outlined.GridView,
                                label = t("Lưới", "Grid"),
                                selected = s.appViewLayout == AppViewLayoutOption.GRID,
                                onClick = { viewModel.updateSettings { it.copy(appViewLayout = AppViewLayoutOption.GRID) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        SectionLabel(t("ĐIỀU HƯỚNG & TÌM KIẾM", "NAVIGATION & SEARCH"))
                        SettingsCardGroup {
                            ToggleRow(Icons.Outlined.SortByAlpha, t("Thanh trượt A–Z", "A–Z Scrollbar Slider"), s.showAlphabetScrollbar) { v ->
                                viewModel.updateSettings { it.copy(showAlphabetScrollbar = v) }
                            }
                            HairlineDivider()
                            PickerRow(Icons.Outlined.PanTool, t("Tay thuận", "Preferred Hand"), s.handedness.prettyName()) {
                                activePicker = PickerSheetState(
                                    title = t("Tay thuận", "Preferred Hand"),
                                    selectedLabel = s.handedness.prettyName(),
                                    options = HandednessOption.entries.map { opt ->
                                        opt.prettyName() to { viewModel.updateSettings { it.copy(handedness = opt) } }
                                    }
                                )
                            }
                            HairlineDivider()
                            PickerRow(Icons.Outlined.SortByAlpha, t("Sắp xếp ứng dụng", "App Sort Order"), s.appSortOrder.prettyName()) {
                                activePicker = PickerSheetState(
                                    title = t("Sắp xếp ứng dụng", "App Sort Order"),
                                    selectedLabel = s.appSortOrder.prettyName(),
                                    options = AppSortOrder.entries.map { opt ->
                                        opt.prettyName() to { viewModel.updateSettings { it.copy(appSortOrder = opt) } }
                                    }
                                )
                            }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.TextFields, t("Hiện tên app yêu thích", "Show Favorite Labels"), s.showFavoriteLabels) { v ->
                                viewModel.updateSettings { it.copy(showFavoriteLabels = v) }
                            }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.History, t("Lưu lịch sử tìm kiếm", "Save Search History"), s.enableSearchHistory) { v ->
                                viewModel.updateSettings { it.copy(enableSearchHistory = v) }
                            }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.Search, t("Tự mở nếu chỉ 1 kết quả", "Auto-Open Single Match"), s.autoOpenSingleResult) { v ->
                                viewModel.updateSettings { it.copy(autoOpenSingleResult = v) }
                            }
                        }
                    }

                    if (state.favoriteApps.isNotEmpty()) {
                        item {
                            SectionLabel(t("THỨ TỰ YÊU THÍCH", "FAVORITES ORDER"))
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
                }
            }

            SettingsPage.GESTURES -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(FlowSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(FlowSpacing.lg)
                ) {
                    item {
                        SectionLabel(t("ĐA NHIỆM & ĐIỀU HƯỚNG", "RECENTS & NAVIGATION"))
                        SettingsCardGroup {
                            ToggleRow(
                                icon = Icons.Outlined.Layers,
                                label = t("Ưu tiên Đa nhiệm hệ thống Android", "Prefer Android System Recents"),
                                checked = s.preferSystemRecents
                            ) { v -> viewModel.updateSettings { it.copy(preferSystemRecents = v) } }
                            HairlineDivider()
                            ToggleRow(
                                icon = Icons.Outlined.Apps,
                                label = t("Giữ Danh sách app khi thoát ứng dụng", "Stay on App List after exiting app"),
                                checked = s.returnToPreviousScreenAfterApp
                            ) { v -> viewModel.updateSettings { it.copy(returnToPreviousScreenAfterApp = v) } }
                            HairlineDivider()
                            ActionRow(
                                icon = Icons.Outlined.RestartAlt,
                                title = t("Làm mới danh sách ứng dụng", "Refresh App List"),
                                value = t("Cập nhật", "Refresh")
                            ) { viewModel.refreshAppList() }
                        }
                    }

                    item {
                        SectionLabel(t("CỬ CHỈ MÀN HÌNH CHÍNH", "HOME GESTURES"))
                        SettingsCardGroup {
                            GesturePickerRow(Icons.Outlined.SwipeUp, t("Vuốt lên", "Swipe Up"), s.swipeUpAction, isVi) {
                                activePicker = gesturePicker(t("Vuốt lên", "Swipe Up"), s.swipeUpAction, isVi) { a ->
                                    viewModel.updateSettings { it.copy(swipeUpAction = a) }
                                }
                            }
                            HairlineDivider()
                            GesturePickerRow(Icons.Outlined.SwipeDown, t("Vuốt xuống", "Swipe Down"), s.swipeDownAction, isVi) {
                                activePicker = gesturePicker(t("Vuốt xuống", "Swipe Down"), s.swipeDownAction, isVi) { a ->
                                    viewModel.updateSettings { it.copy(swipeDownAction = a) }
                                }
                            }
                            HairlineDivider()
                            GesturePickerRow(Icons.Outlined.SwipeLeft, t("Vuốt trái", "Swipe Left"), s.swipeLeftAction, isVi) {
                                activePicker = gesturePicker(t("Vuốt trái", "Swipe Left"), s.swipeLeftAction, isVi) { a ->
                                    viewModel.updateSettings { it.copy(swipeLeftAction = a) }
                                }
                            }
                            HairlineDivider()
                            GesturePickerRow(Icons.Outlined.SwipeRight, t("Vuốt phải", "Swipe Right"), s.swipeRightAction, isVi) {
                                activePicker = gesturePicker(t("Vuốt phải", "Swipe Right"), s.swipeRightAction, isVi) { a ->
                                    viewModel.updateSettings { it.copy(swipeRightAction = a) }
                                }
                            }
                            HairlineDivider()
                            GesturePickerRow(Icons.Outlined.TouchApp, t("Chạm 2 lần", "Double Tap"), s.doubleTapAction, isVi) {
                                activePicker = gesturePicker(t("Chạm 2 lần", "Double Tap"), s.doubleTapAction, isVi) { a ->
                                    viewModel.updateSettings { it.copy(doubleTapAction = a) }
                                }
                            }
                            HairlineDivider()
                            GesturePickerRow(Icons.Outlined.TouchApp, t("Nhấn giữ màn hình", "Long Press Home"), s.longPressHomeAction, isVi) {
                                activePicker = gesturePicker(t("Nhấn giữ màn hình", "Long Press Home"), s.longPressHomeAction, isVi) { a ->
                                    viewModel.updateSettings { it.copy(longPressHomeAction = a) }
                                }
                            }
                        }
                    }

                    item {
                        SectionLabel(t("DỊCH VỤ TÙY CHỌN", "OPTIONAL SERVICE"))
                        SettingsCardGroup {
                            ActionRow(
                                icon = Icons.Outlined.AccessibilityNew,
                                title = t("Trợ năng khóa màn hình & Đa nhiệm", "Lock Screen & Recents Accessibility"),
                                value = if (viewModel.isAccessibilityEnabled()) t("Đã bật", "Enabled") else t("Tắt", "Off")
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
                        SectionLabel(t("THÔNG BÁO", "NOTIFICATIONS"))
                        SettingsCardGroup {
                            ActionRow(
                                icon = Icons.Outlined.NotificationsActive,
                                title = t("Quyền truy cập thông báo", "Notification Access"),
                                value = if (viewModel.hasNotificationAccess()) t("Đã cấp", "Granted") else t("Cấp quyền", "Grant")
                            ) { viewModel.openNotificationAccess() }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.Notifications, t("Chấm số chưa đọc", "Unread Badges"), s.showNotificationBadges) { v ->
                                viewModel.updateSettings { it.copy(showNotificationBadges = v) }
                            }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.ViewAgenda, t("Thanh thông báo nổi trên cùng", "Top Notification Bar"), s.showNotificationPreviews) { v ->
                                viewModel.updateSettings { it.copy(showNotificationPreviews = v) }
                            }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.Security, t("Ẩn nội dung nhạy cảm", "Hide Sensitive Content"), s.hideSensitiveNotificationContent) { v ->
                                viewModel.updateSettings { it.copy(hideSensitiveNotificationContent = v) }
                            }
                        }
                    }

                    item {
                        SectionLabel(t("SỨC KHỎE SỐ", "DIGITAL WELLBEING"))
                        SettingsCardGroup {
                            ToggleRow(Icons.Outlined.DoNotDisturbOn, t("Chế độ tập trung", "Focus Mode"), s.focusModeEnabled) { v ->
                                viewModel.updateSettings { it.copy(focusModeEnabled = v) }
                            }
                            HairlineDivider()
                            PickerRow(Icons.Outlined.AutoAwesome, t("Hồ sơ tập trung (Học/Làm/Ngủ)", "Focus Profile"), s.focusProfile.prettyName(isVi)) {
                                activePicker = PickerSheetState(
                                    title = t("Chọn chế độ tập trung", "Choose Focus Profile"),
                                    selectedLabel = s.focusProfile.prettyName(isVi),
                                    options = FocusProfileMode.entries.map { opt ->
                                        opt.prettyName(isVi) to { viewModel.updateSettings { it.copy(focusProfile = opt) } }
                                    }
                                )
                            }
                            HairlineDivider()
                            ActionRow(
                                icon = Icons.Outlined.Widgets,
                                title = t("Tùy chỉnh từng chế độ (App, Widget, Theme)", "Customize Profiles (Apps, Widgets, Theme)"),
                                value = t("Chỉnh sửa", "Edit")
                            ) {
                                showFocusProfileEditor = true
                            }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.Schedule, t("Đề xuất thông minh theo giờ", "Smart Time Suggestions"), s.smartTimeSuggestions) { v ->
                                viewModel.updateSettings { it.copy(smartTimeSuggestions = v) }
                            }
                            HairlineDivider()
                            ToggleRow(Icons.Outlined.Timer, t("Nhắc nhở giới hạn thời gian", "Daily Goal Reminders"), s.showUsageReminders) { v ->
                                viewModel.updateSettings { it.copy(showUsageReminders = v) }
                            }
                            HairlineDivider()
                            ActionRow(
                                icon = Icons.Outlined.History,
                                title = t("Quyền thống kê sử dụng", "Usage Access"),
                                value = if (viewModel.hasUsagePermission()) t("Đã cấp", "Granted") else t("Cấp quyền", "Grant")
                            ) { viewModel.openUsageAccess() }
                        }
                    }

                    if (state.todayUsage.isNotEmpty()) {
                        item {
                            SectionLabel(t("THỜI GIAN DÙNG HÔM NAY", "TODAY'S SCREEN TIME"))
                            SettingsCardGroup {
                                state.todayUsage.take(6).forEachIndexed { idx, u ->
                                    if (idx > 0) HairlineDivider()
                                    ActionRow(
                                        icon = Icons.Outlined.Timer,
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
                            PickerRow(Icons.Outlined.Language, t("Ngôn ngữ", "Language"), s.language.prettyName(isVi)) {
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
                                icon = Icons.Outlined.Home,
                                title = t("Launcher mặc định", "Default Home App"),
                                value = if (state.isDefaultLauncher) t("Đang bật", "Active") else t("Thiết lập", "Set Default")
                            ) { viewModel.requestDefaultLauncher() }
                            HairlineDivider()
                            ActionRow(Icons.Outlined.CleaningServices, t("Dọn bộ nhớ đệm icon", "Clear Icon Cache"), t("Dọn", "Clean")) {
                                viewModel.iconCache.clear()
                                viewModel.refreshEnvironmentState()
                                Toast.makeText(context, t("Đã dọn bộ nhớ đệm", "Cache cleared"), Toast.LENGTH_SHORT).show()
                            }
                        }
                    }

                    item {
                        val diag = remember { OemCompatibilityHelper.collectDiagnostics(context) }
                        SectionLabel(t("TƯƠNG THÍCH & TỐI ƯU THIẾT BỊ", "DEVICE & OEM OPTIMIZER"))
                        SettingsCardGroup {
                            ActionRow(
                                icon = Icons.Outlined.Bolt,
                                title = "${diag.manufacturer} ${diag.model}",
                                value = "Android ${diag.androidVersion} · ${diag.refreshRateHz}Hz · ${diag.totalRamMb / 1024}GB"
                            ) {}
                            HairlineDivider()
                            ActionRow(
                                icon = Icons.Outlined.BatteryChargingFull,
                                title = t("Chống tắt nền (OPPO / itel / Xiaomi)", "Background Stability (Battery)"),
                                value = if (diag.isIgnoringBatteryOptimizations) t("Đã tối ưu", "Optimized") else t("Thiết lập", "Configure")
                            ) {
                                OemCompatibilityHelper.openBatteryOptimizationSettings(context)
                            }
                            HairlineDivider()
                            Text(
                                text = OemCompatibilityHelper.oemOptimizationTip(diag.oemFamily, isVi),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = FlowSpacing.lg, vertical = 10.dp)
                            )
                        }
                    }

                    item {
                        val updateState by viewModel.updateState.collectAsStateWithLifecycle()
                        val updateStatusLabel = when (val u = updateState) {
                            is AppUpdateState.Checking -> t("Đang kiểm tra...", "Checking...")
                            is AppUpdateState.UpdateAvailable -> t("Có bản mới v${u.info.versionName}!", "v${u.info.versionName} available!")
                            is AppUpdateState.Downloading -> "${u.progressPercent}%"
                            is AppUpdateState.UpToDate -> t("Mới nhất (v${BuildConfig.VERSION_NAME})", "Up to date (v${BuildConfig.VERSION_NAME})")
                            else -> "v${BuildConfig.VERSION_NAME}"
                        }
                        SectionLabel(t("CẬP NHẬT PHIÊN BẢN", "APP UPDATES"))
                        SettingsCardGroup {
                            ActionRow(
                                icon = Icons.Outlined.SystemUpdate,
                                title = t("Kiểm tra & Cập nhật tự động", "Check & Auto-Update"),
                                value = updateStatusLabel
                            ) {
                                viewModel.checkForAppUpdate(silent = false)
                            }
                            HairlineDivider()
                            ToggleRow(
                                icon = Icons.Outlined.Bolt,
                                label = t("Tự động kiểm tra bản mới (24h)", "Auto-check for updates (24h)"),
                                checked = s.autoCheckUpdates
                            ) { checked ->
                                viewModel.updateSettings { it.copy(autoCheckUpdates = checked) }
                            }
                        }
                    }

                    item {
                        SectionLabel(t("SAO LƯU & KHÔI PHỤC", "BACKUP & RESTORE"))
                        SettingsCardGroup {
                            ActionRow(Icons.Outlined.CloudUpload, t("Xuất cấu hình", "Export Configuration"), "JSON") { onExportBackup() }
                            HairlineDivider()
                            ActionRow(Icons.Outlined.CloudDownload, t("Nhập cấu hình", "Import Configuration"), "JSON") { onImportBackup() }
                            HairlineDivider()
                            ActionRow(Icons.Outlined.RestartAlt, t("Đặt lại mặc định", "Reset Settings"), t("Đặt lại", "Reset")) { viewModel.resetSettingsToDefaults() }
                        }
                    }

                    item {
                        // Secret Stealth Vault entry: 7 rapid taps on the innocent version footer (no ripple/hint!)
                        Column(
                            modifier = Modifier.padding(horizontal = FlowSpacing.sm, vertical = FlowSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Flow Launcher v${BuildConfig.VERSION_NAME} · Offline-first · Zero ads & trackers",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null
                                ) {
                                    val now = System.currentTimeMillis()
                                    if (now - lastSecretTapMs > 1_800L) {
                                        secretVersionTapCount = 1
                                    } else {
                                        secretVersionTapCount++
                                    }
                                    lastSecretTapMs = now
                                    if (secretVersionTapCount >= 7) {
                                        secretVersionTapCount = 0
                                        showStealthVault = true
                                    }
                                }
                            )
                            Text(
                                text = "© Annguyen011 · github.com/Annguyen011/flow-launcher",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f),
                                modifier = Modifier.clickable {
                                    runCatching {
                                        context.startActivity(
                                            android.content.Intent(
                                                android.content.Intent.ACTION_VIEW,
                                                android.net.Uri.parse("https://github.com/Annguyen011/flow-launcher")
                                            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showThemeStudio) {
        ThemeStudioDialog(
            initialConfig = s.customTheme,
            isVi = isVi,
            onApply = { custom ->
                viewModel.updateSettings {
                    it.copy(
                        useCustomTheme = true,
                        customTheme = custom,
                        smartIconStyle = custom.iconStyle,
                        iconShape = custom.iconShape
                    )
                }
            },
            onExportThemeFile = { custom ->
                viewModel.updateSettings { it.copy(customTheme = custom) }
                onExportThemeFile(custom)
            },
            onImportThemeFile = onImportThemeFile,
            onDismiss = { showThemeStudio = false }
        )
    }

    if (showFocusProfileEditor) {
        FocusProfileEditorDialog(
            initialProfiles = s.focusProfiles,
            allApps = state.allApps.filter { !it.isHidden },
            isVi = isVi,
            onSave = { mode, cfg -> viewModel.saveFocusProfileConfig(mode, cfg) },
            onDismiss = { showFocusProfileEditor = false }
        )
    }

    if (showStealthVault) {
        StealthVaultDialog(
            storedPinHash = s.hiddenVaultPinHash,
            autoDismissSystemNotifs = s.autoDismissHiddenSystemNotifications,
            allApps = state.allApps,
            isVi = isVi,
            onSavePinHash = { hash ->
                viewModel.updateSettings { it.copy(hiddenVaultPinHash = hash) }
            },
            onToggleAutoDismissSystemNotifs = { enabled ->
                viewModel.updateSettings { it.copy(autoDismissHiddenSystemNotifications = enabled) }
            },
            onLaunchHiddenApp = { app -> viewModel.launchApp(app, fromVault = true) },
            onOpenHiddenAppSettings = { app -> viewModel.openAppInfo(app) },
            onOpenSystemRecents = viewModel::openSystemRecents,
            onToggleHideApp = { app, hidden -> viewModel.setAppHidden(app, hidden) },
            onDismiss = { showStealthVault = false }
        )
    }

    // Minimalist bottom sheet picker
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

@Composable
private fun LayoutModeVisualCard(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface)
            .border(
                width = if (selected) 1.6.dp else 0.75.dp,
                color = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RowIconBadge(
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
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
        modifier = Modifier.padding(start = 58.dp, end = FlowSpacing.lg),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    )
}

@Composable
private fun HubNavRow(
    icon: ImageVector,
    badgeColor: Color,
    title: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = FlowSpacing.lg, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RowIconBadge(icon = icon, tint = badgeColor)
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
private fun PickerRow(icon: ImageVector, title: String, value: String, onClick: () -> Unit) {
    ActionRow(icon = icon, title = title, value = value, showChevron = true, onClick = onClick)
}

@Composable
private fun GesturePickerRow(icon: ImageVector, title: String, action: GestureAction, isVi: Boolean, onClick: () -> Unit) {
    PickerRow(icon = icon, title = title, value = action.prettyName(isVi), onClick = onClick)
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    value: String,
    showChevron: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = FlowSpacing.lg, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RowIconBadge(icon)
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
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = FlowSpacing.lg, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RowIconBadge(icon)
        Spacer(modifier = Modifier.width(FlowSpacing.md))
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
    icon: ImageVector,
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
            verticalAlignment = Alignment.CenterVertically
        ) {
            RowIconBadge(icon)
            Spacer(modifier = Modifier.width(FlowSpacing.md))
            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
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

private fun SmartIconStyle.prettyName(): String = when (this) {
    SmartIconStyle.GLASS -> "Glass"
    SmartIconStyle.MONOCHROME -> "Monochrome"
    SmartIconStyle.OUTLINE -> "Outline"
    SmartIconStyle.MATERIAL_YOU -> "Material You"
}

private fun FocusProfileMode.prettyName(isVi: Boolean = false): String = when (this) {
    FocusProfileMode.OFF -> if (isVi) "Tắt" else "Off"
    FocusProfileMode.STUDY -> if (isVi) "Học tập (Nordic)" else "Study (Nordic)"
    FocusProfileMode.WORK -> if (isVi) "Làm việc (Lucian)" else "Work (Lucian)"
    FocusProfileMode.LEISURE -> if (isVi) "Giải trí" else "Leisure"
    FocusProfileMode.SLEEP -> if (isVi) "Ngủ (AMOLED)" else "Sleep (AMOLED)"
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
    AppViewLayoutOption.LIST -> if (isVi) "Danh sách" else "List"
    AppViewLayoutOption.FLOWCHART -> "Flowchart"
    AppViewLayoutOption.DIAGRAM -> "Diagram"
    AppViewLayoutOption.GRID -> if (isVi) "Lưới" else "Grid"
}

private fun AppLanguageOption.prettyName(isVi: Boolean = false): String = when (this) {
    AppLanguageOption.SYSTEM -> if (isVi) "Theo hệ thống" else "System"
    AppLanguageOption.VIETNAMESE -> "Tiếng Việt"
    AppLanguageOption.ENGLISH -> "English"
}

private fun GestureAction.prettyName(isVi: Boolean = false): String = when (this) {
    GestureAction.NONE -> if (isVi) "Không" else "None"
    GestureAction.OPEN_RECENTS -> if (isVi) "Đa nhiệm (Theo mặc định)" else "Recents (Default)"
    GestureAction.OPEN_FLOW_RECENTS -> if (isVi) "Lịch sử Flow" else "Flow Recent History"
    GestureAction.OPEN_SYSTEM_RECENTS -> if (isVi) "Đa nhiệm hệ thống Android" else "Android System Recents"
    GestureAction.OPEN_SEARCH -> if (isVi) "Tìm kiếm" else "Search"
    GestureAction.OPEN_APP_LIST -> if (isVi) "Tất cả ứng dụng" else "All Apps"
    GestureAction.OPEN_QUICK_PANEL -> if (isVi) "Bảng truy cập nhanh" else "Quick Panel"
    GestureAction.OPEN_SETTINGS -> if (isVi) "Cài đặt" else "Settings"
    GestureAction.EXPAND_NOTIFICATIONS -> if (isVi) "Mở thanh thông báo" else "Notifications"
    GestureAction.LOCK_SCREEN -> if (isVi) "Khóa màn hình" else "Lock Screen"
    GestureAction.TOGGLE_FOCUS_MODE -> if (isVi) "Chế độ tập trung" else "Focus Mode"
}
