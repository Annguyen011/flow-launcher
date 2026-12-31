package com.flow.launcher.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import com.flow.launcher.core.common.UniversalSearchProviders
import com.flow.launcher.core.preferences.FocusProfileMode
import com.flow.launcher.core.preferences.defaultFocusProfiles
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.flow.launcher.R
import com.flow.launcher.core.designsystem.FlowSpacing
import com.flow.launcher.core.designsystem.LocalFlowColors
import com.flow.launcher.core.designsystem.ThemeWallpaperArtwork
import com.flow.launcher.core.platform.AppIconCache
import com.flow.launcher.core.preferences.HandednessOption
import com.flow.launcher.core.preferences.HomeAlignmentOption
import com.flow.launcher.data.widgets.WidgetHostManager
import com.flow.launcher.domain.model.AppItem
import com.flow.launcher.domain.model.FolderModel
import com.flow.launcher.domain.model.LauncherNotification
import com.flow.launcher.feature.home.components.AppRowItem
import com.flow.launcher.feature.notifications.TopNotificationPill
import com.flow.launcher.feature.widgets.AppWidgetStackView
import com.flow.launcher.feature.widgets.FlowClockHeader
import kotlin.math.abs

@Composable
fun HomeScreen(
    state: LauncherUiState,
    iconCache: AppIconCache,
    widgetHostManager: WidgetHostManager,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    onFolderClick: (FolderModel) -> Unit,
    onOpenAppListAtLetter: (Char?) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenQuickPanel: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrev: () -> Unit,
    onGestureSwipeUp: () -> Unit,
    onGestureSwipeDown: () -> Unit,
    onGestureSwipeLeft: () -> Unit,
    onGestureSwipeRight: () -> Unit,
    onGestureDoubleTap: () -> Unit,
    onGestureLongPress: () -> Unit,
    onToggleFocusMode: () -> Unit,
    onCycleFocusProfile: () -> Unit = {},
    onOpenNotificationCenter: () -> Unit = {},
    onDismissNotification: (LauncherNotification) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val settings = state.settings
    val effectiveSettings = remember(settings) { settings.effectiveForActiveProfile() }
    val flowColors = LocalFlowColors.current
    val isVi = LocalConfiguration.current.locales[0]?.language == "vi"
    val activeProfileCfg = settings.focusProfiles[settings.focusProfile]
        ?: defaultFocusProfiles()[settings.focusProfile]
    val smartSet = remember(state.visibleApps, state.suggestedApps, settings.focusProfile, activeProfileCfg) {
        UniversalSearchProviders.buildSmartHomeSuggestions(
            visibleApps = state.visibleApps,
            learnedHabitKeys = state.suggestedApps.map { it.id },
            focusProfile = settings.focusProfile,
            profileAppKeys = activeProfileCfg?.appKeys.orEmpty()
        )
    }

    var dragDx by remember { mutableFloatStateOf(0f) }
    var dragDy by remember { mutableFloatStateOf(0f) }

    val scrimGradient = remember(flowColors.wallpaperScrim) {
        val base = flowColors.wallpaperScrim
        Brush.verticalGradient(
            0.0f to base.copy(alpha = (base.alpha * 1.15f).coerceAtMost(0.75f)),
            0.42f to base.copy(alpha = (base.alpha * 0.45f).coerceAtLeast(0.05f)),
            1.0f to base.copy(alpha = (base.alpha * 1.45f).coerceAtMost(0.82f))
        )
    }

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        if (effectiveSettings.useThemeWallpaper && !effectiveSettings.useCustomTheme) {
            ThemeWallpaperArtwork(
                preset = effectiveSettings.themePreset,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimGradient)
                .pointerInput(settings) {
                    detectTapGestures(
                        onDoubleTap = { onGestureDoubleTap() },
                        onLongPress = { onGestureLongPress() }
                    )
                }
                .pointerInput(settings) {
                    detectDragGestures(
                        onDragStart = {
                            dragDx = 0f
                            dragDy = 0f
                        },
                        onDrag = { _, dragAmount ->
                            dragDx += dragAmount.x
                            dragDy += dragAmount.y
                        },
                        onDragEnd = {
                            val threshold = 110f
                            if (abs(dragDy) > abs(dragDx) && abs(dragDy) > threshold) {
                                if (dragDy < 0) onGestureSwipeUp() else onGestureSwipeDown()
                            } else if (abs(dragDx) > abs(dragDy) && abs(dragDx) > threshold) {
                                if (dragDx < 0) onGestureSwipeLeft() else onGestureSwipeRight()
                            }
                        }
                    )
                }
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
        val scrubberOnRight = settings.handedness == HandednessOption.RIGHT
        val contentPaddingEnd = if (settings.showAlphabetScrollbar && scrubberOnRight) 36.dp else 0.dp
        val contentPaddingStart = if (settings.showAlphabetScrollbar && !scrubberOnRight) 36.dp else 0.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = contentPaddingStart, end = contentPaddingEnd)
        ) {
            // Sleek Lucian.lab top notification pill (appears only when unread notifications exist)
            if (settings.showNotificationPreviews && !settings.ultraMinimalMode) {
                TopNotificationPill(
                    notificationsByPackage = state.notificationsByPackage,
                    hideSensitive = settings.hideSensitiveNotificationContent,
                    onOpenCenter = onOpenNotificationCenter,
                    onDismissTop = onDismissNotification
                )
            }

            // Focus Profile Quick Switcher pill or Default Launcher subtle prompt
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeProfile = settings.focusProfile
                if (activeProfile != FocusProfileMode.OFF || settings.focusModeEnabled) {
                    val profileLabel = when (activeProfile) {
                        FocusProfileMode.STUDY -> if (isVi) "Học tập" else "Study"
                        FocusProfileMode.WORK -> if (isVi) "Làm việc" else "Work"
                        FocusProfileMode.LEISURE -> if (isVi) "Giải trí" else "Leisure"
                        FocusProfileMode.SLEEP -> if (isVi) "Ngủ" else "Sleep"
                        FocusProfileMode.OFF -> stringResource(R.string.focus_mode_active)
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        modifier = Modifier.clickable {
                            if (activeProfile != FocusProfileMode.OFF) onCycleFocusProfile() else onToggleFocusMode()
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DoNotDisturbOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = profileLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = flowColors.wallpaperTextPrimary
                            )
                        }
                    }
                } else if (!settings.ultraMinimalMode) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = flowColors.panelSurface.copy(alpha = 0.45f),
                        modifier = Modifier.clickable(onClick = onCycleFocusProfile)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = flowColors.wallpaperTextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isVi) "Chế độ" else "Focus",
                                style = MaterialTheme.typography.labelSmall,
                                color = flowColors.wallpaperTextSecondary
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                if (!state.isDefaultLauncher && !settings.ultraMinimalMode) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = flowColors.panelSurface.copy(alpha = 0.78f),
                        modifier = Modifier.clickable(onClick = onRequestDefaultLauncher)
                    ) {
                        Text(
                            text = stringResource(R.string.set_default_launcher),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Main scrollable minimalist area
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(top = FlowSpacing.lg, bottom = FlowSpacing.lg),
                verticalArrangement = when (settings.homeAlignment) {
                    HomeAlignmentOption.BOTTOM_ONE_HANDED -> Arrangement.Bottom
                    HomeAlignmentOption.CENTER -> Arrangement.Center
                    HomeAlignmentOption.LEFT -> Arrangement.Top
                }
            ) {
                item(key = "clock_header") {
                    FlowClockHeader(
                        settings = effectiveSettings,
                        battery = state.battery,
                        weather = state.weather,
                        calendarEvents = state.calendarEvents,
                        mediaState = state.mediaState,
                        onMediaPlayPause = onMediaPlayPause,
                        onMediaNext = onMediaNext,
                        onMediaPrev = onMediaPrev,
                        onClockClick = onOpenQuickPanel
                    )
                    Spacer(modifier = Modifier.height(FlowSpacing.lg))
                }

                // Smart Home Screen: Contextual Time-of-Day & Focus Profile Suggestions
                if (settings.smartTimeSuggestions && !settings.ultraMinimalMode && smartSet.suggestedApps.isNotEmpty()) {
                    item(key = "smart_home_strip") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.xs)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isVi) smartSet.badgeTitleVi else smartSet.badgeTitleEn,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = flowColors.wallpaperTextPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isVi) smartSet.subtitleVi else smartSet.subtitleEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = flowColors.wallpaperTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                smartSet.suggestedApps.forEach { app ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = flowColors.panelSurface.copy(alpha = 0.56f),
                                        modifier = Modifier
                                            .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                                            .clickable { onAppClick(app) }
                                    ) {
                                        Text(
                                            text = app.displayLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = flowColors.wallpaperTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(FlowSpacing.md))
                    }
                }

                // Android AppWidget Stack
                if (state.widgetSlots.isNotEmpty() && !settings.ultraMinimalMode) {
                    item(key = "widget_stack") {
                        AppWidgetStackView(
                            slots = state.widgetSlots,
                            widgetHostManager = widgetHostManager,
                            onRemoveWidget = onRemoveWidget
                        )
                        Spacer(modifier = Modifier.height(FlowSpacing.lg))
                    }
                }

                // Home Folders
                val homeFolders = state.folders.filter { it.showOnHome }
                items(homeFolders, key = { "folder_${it.id}" }) { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = FlowSpacing.touchTargetMin)
                            .clickable { onFolderClick(folder) }
                            .padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (settings.showAppIcons && !settings.ultraMinimalMode) {
                            Box(
                                modifier = Modifier
                                    .size(settings.iconSizeDp.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Folder,
                                    contentDescription = folder.name,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(FlowSpacing.md))
                        }
                        Column {
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = flowColors.wallpaperTextPrimary
                            )
                            Text(
                                text = "${folder.appKeys.size} apps",
                                style = MaterialTheme.typography.labelMedium,
                                color = flowColors.wallpaperTextSecondary
                            )
                        }
                    }
                }

                // Favorite Apps
                if (state.favoriteApps.isEmpty()) {
                    item(key = "empty_favorites") {
                        Text(
                            text = stringResource(R.string.no_favorites_yet),
                            style = MaterialTheme.typography.bodyMedium,
                            color = flowColors.wallpaperTextSecondary,
                            modifier = Modifier.padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.md)
                        )
                    }
                } else {
                    items(state.favoriteApps, key = { "fav_${it.id}" }) { app ->
                        AppRowItem(
                            app = app,
                            settings = settings,
                            iconCache = iconCache,
                            notifications = state.notificationsByPackage[app.packageName].orEmpty(),
                            onClick = { onAppClick(app) },
                            onLongClick = { onAppLongClick(app) },
                            showLabel = settings.showFavoriteLabels
                        )
                    }
                }

                // Optional Recent / Suggested Apps
                if (!settings.ultraMinimalMode && settings.showRecentApps && state.recentApps.isNotEmpty()) {
                    item(key = "recent_header") {
                        Spacer(modifier = Modifier.height(FlowSpacing.md))
                        Text(
                            text = "Recent",
                            style = MaterialTheme.typography.labelMedium,
                            color = flowColors.wallpaperTextSecondary,
                            modifier = Modifier.padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.xs)
                        )
                    }
                    items(state.recentApps.take(3), key = { "recent_${it.id}" }) { app ->
                        AppRowItem(
                            app = app,
                            settings = settings,
                            iconCache = iconCache,
                            notifications = state.notificationsByPackage[app.packageName].orEmpty(),
                            onClick = { onAppClick(app) },
                            onLongClick = { onAppLongClick(app) }
                        )
                    }
                }
            }

            // Bottom Quick Access Control bar (Lucian.lab hairline glass pill, zero heavy shadow)
            if (settings.showSearchButton) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(FlowSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val pillShape = RoundedCornerShape(28.dp)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = FlowSpacing.touchTargetMin)
                            .clip(pillShape)
                            .background(flowColors.panelSurface.copy(alpha = 0.52f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.14f), pillShape)
                            .clickable(onClick = onOpenSearch)
                            .padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.search_apps_hint),
                            tint = flowColors.wallpaperTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(FlowSpacing.sm))
                        Text(
                            text = stringResource(R.string.search_apps_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = flowColors.wallpaperTextSecondary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(pillShape)
                            .background(flowColors.panelSurface.copy(alpha = 0.52f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.14f), pillShape)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onOpenQuickPanel,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Dashboard,
                                contentDescription = stringResource(R.string.quick_access),
                                tint = flowColors.wallpaperTextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { onOpenAppListAtLetter(null) },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Apps,
                                contentDescription = stringResource(R.string.all_apps),
                                tint = flowColors.wallpaperTextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.settings),
                                tint = flowColors.wallpaperTextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
        }
    }
}
