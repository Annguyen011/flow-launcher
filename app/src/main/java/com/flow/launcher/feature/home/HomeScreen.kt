package com.flow.launcher.feature.home

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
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
import androidx.compose.ui.unit.sp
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
    onOpenRecents: () -> Unit = {},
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
        val showLeftRecentsRail = !settings.ultraMinimalMode
        val contentPaddingEnd = if (settings.showAlphabetScrollbar && scrubberOnRight) 38.dp else if (showLeftRecentsRail && !scrubberOnRight) 44.dp else 0.dp
        val contentPaddingStart = if (settings.showAlphabetScrollbar && !scrubberOnRight) 38.dp else if (showLeftRecentsRail && scrubberOnRight) 44.dp else 0.dp

        // Floating Left (or opposite-hand) Active Apps / Recents Rail -> 1-tap opens Stacked Layered Deck!
        if (showLeftRecentsRail) {
            val railApps = state.recentApps.take(4)
            Column(
                modifier = Modifier
                    .align(if (scrubberOnRight) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 5.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(flowColors.panelSurface.copy(alpha = 0.56f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenRecents)
                    .padding(vertical = 10.dp, horizontal = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Layers,
                    contentDescription = "Recent Apps",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                railApps.forEach { app ->
                    HomeMiniAppIcon(
                        app = app,
                        settings = settings,
                        iconCache = iconCache,
                        sizeDp = 26,
                        onClick = onOpenRecents
                    )
                }
            }
        }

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

            // Compact Icon-Only Focus Profile & Default Launcher badges (zero text clutter!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeProfile = settings.focusProfile
                if (!settings.ultraMinimalMode || activeProfile != FocusProfileMode.OFF || settings.focusModeEnabled) {
                    val profileIcon = when (activeProfile) {
                        FocusProfileMode.STUDY -> Icons.Outlined.School
                        FocusProfileMode.WORK -> Icons.Outlined.WorkOutline
                        FocusProfileMode.LEISURE -> Icons.Outlined.Headphones
                        FocusProfileMode.SLEEP -> Icons.Outlined.Bedtime
                        FocusProfileMode.OFF -> if (settings.focusModeEnabled) Icons.Outlined.DoNotDisturbOn else Icons.Outlined.AutoAwesome
                    }
                    val isActive = activeProfile != FocusProfileMode.OFF || settings.focusModeEnabled
                    Surface(
                        shape = CircleShape,
                        color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f) else flowColors.panelSurface.copy(alpha = 0.45f),
                        modifier = Modifier
                            .size(36.dp)
                            .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                            .clickable {
                                if (activeProfile != FocusProfileMode.OFF || !settings.focusModeEnabled) onCycleFocusProfile() else onToggleFocusMode()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = profileIcon,
                                contentDescription = "Focus Mode",
                                tint = if (isActive) MaterialTheme.colorScheme.primary else flowColors.wallpaperTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                if (!state.isDefaultLauncher && !settings.ultraMinimalMode) {
                    Surface(
                        shape = CircleShape,
                        color = flowColors.panelSurface.copy(alpha = 0.65f),
                        modifier = Modifier
                            .size(36.dp)
                            .border(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), CircleShape)
                            .clickable(onClick = onRequestDefaultLauncher)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Home,
                                contentDescription = stringResource(R.string.set_default_launcher),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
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

                // Smart Home Screen: Sleek Icon-Only Contextual Suggestions Dock (zero text clutter!)
                if (settings.smartTimeSuggestions && !settings.ultraMinimalMode && smartSet.suggestedApps.isNotEmpty()) {
                    item(key = "smart_home_strip") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.xs)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = if (isVi) smartSet.badgeTitleVi else smartSet.badgeTitleEn,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            smartSet.suggestedApps.forEach { app ->
                                HomeMiniAppIcon(
                                    app = app,
                                    settings = settings,
                                    iconCache = iconCache,
                                    sizeDp = 38,
                                    onClick = { onAppClick(app) }
                                )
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

            // Sleek Pure-Icon Floating Glass Dock (replaces text-heavy bottom bar!)
            if (settings.showSearchButton) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.sm),
                    contentAlignment = Alignment.Center
                ) {
                    val pillShape = RoundedCornerShape(28.dp)
                    Row(
                        modifier = Modifier
                            .clip(pillShape)
                            .background(flowColors.panelSurface.copy(alpha = 0.56f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.16f), pillShape)
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onOpenSearch,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = stringResource(R.string.search_apps_hint),
                                tint = flowColors.wallpaperTextPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenRecents,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Layers,
                                contentDescription = "Recents",
                                tint = flowColors.wallpaperTextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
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
                                modifier = Modifier.size(21.dp)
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

            // Ultra-minimal optional copyright signature at very bottom edge (non-intrusive, toggleable in Settings)
            if (settings.showHomeSignature && !settings.ultraMinimalMode) {
                Text(
                    text = "© Annguyen011 · Flow",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.2.sp
                    ),
                    color = flowColors.wallpaperTextSecondary.copy(alpha = 0.48f),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 4.dp)
                )
            }
        }
        }
    }
}

@Composable
private fun HomeMiniAppIcon(
    app: AppItem,
    settings: com.flow.launcher.core.preferences.LauncherSettings,
    iconCache: AppIconCache,
    sizeDp: Int,
    onClick: () -> Unit
) {
    val effectivePreset = settings.effectiveForActiveProfile().themePreset
    var bmp by remember(
        app.id,
        effectivePreset,
        settings.useThemeIcons,
        settings.smartIconStyle,
        settings.iconShape,
        settings.iconPackPackage
    ) {
        mutableStateOf<ImageBitmap?>(iconCache.getCached(app.id))
    }
    if (bmp == null) {
        LaunchedEffect(
            app.id,
            effectivePreset,
            settings.useThemeIcons,
            settings.smartIconStyle,
            settings.iconShape,
            settings.iconPackPackage
        ) {
            bmp = iconCache.loadIcon(
                cacheKey = app.id,
                componentName = app.key.toComponentName(),
                userHandle = app.userHandle,
                customIconPackage = app.customIconPackage,
                customIconDrawable = app.customIconDrawable
            )
        }
    }
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp!!,
                contentDescription = app.displayLabel,
                filterQuality = FilterQuality.Low,
                modifier = Modifier.size(sizeDp.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(sizeDp.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            )
        }
    }
}
