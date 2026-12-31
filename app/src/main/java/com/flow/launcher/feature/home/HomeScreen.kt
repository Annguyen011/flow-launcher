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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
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
import com.flow.launcher.feature.applist.AlphabetScrubber
import com.flow.launcher.feature.home.components.AppRowItem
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
    modifier: Modifier = Modifier
) {
    val settings = state.settings
    val flowColors = LocalFlowColors.current

    val availableLetters = remember(state.visibleApps) {
        state.visibleApps.map { it.alphabetBucket }.distinct().sortedWith(
            compareBy<Char> { if (it == '#') 0 else 1 }.thenBy { it }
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
        if (settings.useThemeWallpaper) {
            ThemeWallpaperArtwork(
                preset = settings.themePreset,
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
            // Focus Mode indicator or Default Launcher subtle prompt
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (settings.focusModeEnabled) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        modifier = Modifier.clickable(onClick = onToggleFocusMode)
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
                                text = stringResource(R.string.focus_mode_active),
                                style = MaterialTheme.typography.labelMedium,
                                color = flowColors.wallpaperTextPrimary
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
                        settings = settings,
                        battery = state.battery,
                        weather = state.weather,
                        calendarEvents = state.calendarEvents,
                        mediaState = state.mediaState,
                        onMediaPlayPause = onMediaPlayPause,
                        onMediaNext = onMediaNext,
                        onMediaPrev = onMediaPrev,
                        onClockClick = onOpenQuickPanel
                    )
                    Spacer(modifier = Modifier.height(FlowSpacing.xl))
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

        // Edge Alphabet Scrubber with thumb-tracking teardrop indicator directly accessible from Home
        if (settings.showAlphabetScrollbar) {
            AlphabetScrubber(
                availableLetters = availableLetters,
                hapticEnabled = settings.hapticFeedback,
                sensitivity = settings.alphabetSensitivity,
                isOnRight = scrubberOnRight,
                onLetterSelected = { letter ->
                    onOpenAppListAtLetter(letter)
                },
                modifier = Modifier
                    .align(if (scrubberOnRight) Alignment.CenterEnd else Alignment.CenterStart)
                    .fillMaxHeight(0.76f)
            )
        }
        }
    }
}
