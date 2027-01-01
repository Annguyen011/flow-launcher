package com.flow.launcher.feature.home

import android.graphics.BitmapFactory
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.flow.launcher.core.common.UniversalSearchProviders
import com.flow.launcher.core.preferences.FlowThemePreset
import com.flow.launcher.core.preferences.FocusProfileMode
import com.flow.launcher.core.preferences.LauncherSettings
import com.flow.launcher.core.preferences.defaultFocusProfiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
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
import androidx.compose.runtime.rememberUpdatedState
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

@OptIn(ExperimentalFoundationApi::class)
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
    onOpenFlowHistory: () -> Unit = {},
    onOpenNotificationCenter: () -> Unit = {},
    onDismissNotification: (LauncherNotification) -> Unit = {},
    onReorderHomeCards: (List<String>) -> Unit = {},
    onReorderFavorites: (List<String>) -> Unit = {},
    onPickAvatar: () -> Unit = {},
    onClearAvatar: () -> Unit = {},
    onSelectThemePreset: (FlowThemePreset) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val settings = state.settings
    val effectiveSettings = remember(settings) { settings.effectiveForActiveProfile() }
    val flowColors = LocalFlowColors.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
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

    var isEditMode by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var avatarBitmap by remember(settings.userAvatarPath, settings.userAvatarUpdatedAt) {
        mutableStateOf<ImageBitmap?>(null)
    }
    LaunchedEffect(settings.userAvatarPath, settings.userAvatarUpdatedAt) {
        avatarBitmap = if (settings.userAvatarPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(settings.userAvatarPath)
                    if (file.exists()) BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() else null
                }.getOrNull()
            }
        } else null
    }

    var cardOrder by remember(settings.homeCardOrder) {
        mutableStateOf(settings.normalizedHomeCardOrder())
    }
    var favOrder by remember(state.favoriteApps) {
        mutableStateOf(state.favoriteApps)
    }

    var dragDx by remember { mutableFloatStateOf(0f) }
    var dragDy by remember { mutableFloatStateOf(0f) }

    // Bright, airy, easy-on-the-eyes atmospheric scrim that preserves wallpaper clarity & crisp text legibility
    val scrimGradient = remember(flowColors.wallpaperScrim) {
        val base = flowColors.wallpaperScrim
        Brush.verticalGradient(
            0.0f to base.copy(alpha = (base.alpha * 0.85f).coerceAtMost(0.55f)),
            0.45f to base.copy(alpha = (base.alpha * 0.28f).coerceAtLeast(0.03f)),
            1.0f to base.copy(alpha = (base.alpha * 1.10f).coerceAtMost(0.65f))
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
                .pointerInput(settings, isEditMode) {
                    if (!isEditMode) {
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
                }
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
        val scrubberOnRight = settings.handedness == HandednessOption.RIGHT
        val contentPaddingEnd = if (settings.showAlphabetScrollbar && scrubberOnRight) 38.dp else 0.dp
        val contentPaddingStart = if (settings.showAlphabetScrollbar && !scrubberOnRight) 38.dp else 0.dp

        Column(
            modifier = Modifier.fillMaxSize()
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

            // Full-width Airy Top Control Row:
            // Left (flush 12dp): Custom Profile Avatar + Multi (Recents) Pill
            // Right (flush 12dp): 6-Dot Card Reorder + Quick Theme / Focus + Default Home badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FlowSpacing.md, vertical = FlowSpacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left cluster: User Avatar + Multi Pill
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!settings.ultraMinimalMode) {
                        // Circular User Avatar (1-tap opens Profile Photo & Quick Theme Studio)
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(flowColors.panelSurface.copy(alpha = 0.56f))
                                .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                                .clickable { showProfileSheet = true },
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarBitmap != null) {
                                Image(
                                    bitmap = avatarBitmap!!,
                                    contentDescription = if (isVi) "Ảnh đại diện" else "Profile Avatar",
                                    contentScale = ContentScale.Crop,
                                    filterQuality = FilterQuality.Medium,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = if (isVi) "Ảnh đại diện" else "Profile Avatar",
                                    tint = flowColors.wallpaperTextPrimary.copy(alpha = 0.85f),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        // Multi / Recents Horizontal Pill: 1-tap opens Real Android System Recents, long-press opens Flow History
                        val railApps = state.recentApps.take(4)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(flowColors.panelSurface.copy(alpha = 0.50f))
                                .border(0.75.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(20.dp))
                                .combinedClickable(
                                    onClick = onOpenRecents,
                                    onLongClick = onOpenFlowHistory
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Layers,
                                contentDescription = "Multitasking",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                            if (railApps.isNotEmpty()) {
                                railApps.forEach { app ->
                                    HomeMiniAppIcon(
                                        app = app,
                                        settings = settings,
                                        iconCache = iconCache,
                                        sizeDp = 22,
                                        onClick = onOpenRecents
                                    )
                                }
                            } else {
                                Text(
                                    text = if (isVi) "Đa nhiệm" else "Multi",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = flowColors.wallpaperTextSecondary
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                }

                // Right cluster (truly flush right 12dp!): 6-dot Drag-Edit + Theme/Focus + Default Launcher
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!settings.ultraMinimalMode) {
                        // Quick Theme & Avatar button
                        Surface(
                            shape = CircleShape,
                            color = flowColors.panelSurface.copy(alpha = 0.48f),
                            modifier = Modifier
                                .size(36.dp)
                                .border(0.75.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                .clickable { showProfileSheet = true }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Palette,
                                    contentDescription = if (isVi) "Đổi theme & ảnh đại diện" else "Theme & Avatar",
                                    tint = flowColors.wallpaperTextPrimary.copy(alpha = 0.9f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // 6-Dot Card Reorder toggle
                        Surface(
                            shape = CircleShape,
                            color = if (isEditMode) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f) else flowColors.panelSurface.copy(alpha = 0.48f),
                            modifier = Modifier
                                .size(36.dp)
                                .border(
                                    0.75.dp,
                                    if (isEditMode) MaterialTheme.colorScheme.primary.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.18f),
                                    CircleShape
                                )
                                .clickable {
                                    isEditMode = !isEditMode
                                    if (settings.hapticFeedback) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isEditMode) Icons.Outlined.Check else Icons.Outlined.DragIndicator,
                                    contentDescription = if (isVi) "Chỉnh vị trí thẻ" else "Edit home cards",
                                    tint = if (isEditMode) MaterialTheme.colorScheme.primary else flowColors.wallpaperTextPrimary.copy(alpha = 0.9f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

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
                            color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f) else flowColors.panelSurface.copy(alpha = 0.48f),
                            modifier = Modifier
                                .size(36.dp)
                                .border(0.75.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                .clickable {
                                    if (activeProfile != FocusProfileMode.OFF || !settings.focusModeEnabled) onCycleFocusProfile() else onToggleFocusMode()
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = profileIcon,
                                    contentDescription = "Focus Mode",
                                    tint = if (isActive) MaterialTheme.colorScheme.primary else flowColors.wallpaperTextPrimary.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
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
            }

            // Compact Edit Mode Helper Banner (visible only while dragging/arranging cards)
            if (isEditMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = FlowSpacing.md, vertical = FlowSpacing.xs)
                        .clip(RoundedCornerShape(14.dp))
                        .background(flowColors.panelSurface.copy(alpha = 0.72f))
                        .border(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isVi) "Kéo thẻ lên / xuống để sắp xếp" else "Drag cards up / down to reorder",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = flowColors.wallpaperTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = if (isVi) "Mặc định" else "Reset",
                            tint = flowColors.wallpaperTextSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable {
                                    cardOrder = LauncherSettings.DEFAULT_HOME_CARD_ORDER
                                    onReorderHomeCards(cardOrder)
                                    if (settings.hapticFeedback) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                        )
                        Text(
                            text = if (isVi) "Xong" else "Done",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { isEditMode = false }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Compute visible ordered Home cards so drag swaps only jump across visible cards
            val homeFolders = remember(state.folders) { state.folders.filter { it.showOnHome } }
            val visibleCardIds = remember(
                cardOrder,
                settings.smartTimeSuggestions,
                settings.ultraMinimalMode,
                settings.showRecentApps,
                smartSet.suggestedApps,
                state.widgetSlots,
                homeFolders,
                state.recentApps
            ) {
                cardOrder.filter { id ->
                    when (id) {
                        LauncherSettings.CARD_CLOCK -> true
                        LauncherSettings.CARD_SMART -> settings.smartTimeSuggestions && !settings.ultraMinimalMode && smartSet.suggestedApps.isNotEmpty()
                        LauncherSettings.CARD_WIDGETS -> state.widgetSlots.isNotEmpty() && !settings.ultraMinimalMode
                        LauncherSettings.CARD_FOLDERS -> homeFolders.isNotEmpty()
                        LauncherSettings.CARD_FAVORITES -> true
                        LauncherSettings.CARD_RECENTS -> !settings.ultraMinimalMode && settings.showRecentApps && state.recentApps.isNotEmpty()
                        else -> false
                    }
                }
            }

            fun moveVisibleCard(cardId: String, direction: Int) {
                val visIdx = visibleCardIds.indexOf(cardId)
                val targetVisIdx = visIdx + direction
                if (visIdx < 0 || targetVisIdx !in visibleCardIds.indices) return
                val targetCardId = visibleCardIds[targetVisIdx]
                val mutable = cardOrder.toMutableList()
                val fromIdx = mutable.indexOf(cardId)
                val toIdx = mutable.indexOf(targetCardId)
                if (fromIdx < 0 || toIdx < 0) return
                mutable[fromIdx] = targetCardId
                mutable[toIdx] = cardId
                cardOrder = mutable
                onReorderHomeCards(mutable)
                if (settings.hapticFeedback) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }

            fun moveFavoriteApp(appId: String, direction: Int) {
                val idx = favOrder.indexOfFirst { it.id == appId }
                val targetIdx = idx + direction
                if (idx < 0 || targetIdx !in favOrder.indices) return
                val mutable = favOrder.toMutableList()
                val item = mutable.removeAt(idx)
                mutable.add(targetIdx, item)
                favOrder = mutable
                onReorderFavorites(mutable.map { it.id })
                if (settings.hapticFeedback) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }

            val swapThresholdPx = with(density) { 54.dp.toPx() }
            val favSwapThresholdPx = with(density) { 42.dp.toPx() }

            // Main scrollable minimalist area with reorderable Home cards (respects Alphabet Scrubber edge)
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = contentPaddingStart, end = contentPaddingEnd),
                contentPadding = PaddingValues(top = FlowSpacing.sm, bottom = FlowSpacing.lg),
                verticalArrangement = when (settings.homeAlignment) {
                    HomeAlignmentOption.BOTTOM_ONE_HANDED -> Arrangement.Bottom
                    HomeAlignmentOption.CENTER -> Arrangement.Center
                    HomeAlignmentOption.LEFT -> Arrangement.Top
                }
            ) {
                visibleCardIds.forEach { cardId ->
                    val cardTitle = when (cardId) {
                        LauncherSettings.CARD_CLOCK -> if (isVi) "Đồng hồ & Thông tin" else "Clock & Status"
                        LauncherSettings.CARD_SMART -> if (isVi) "Gợi ý thông minh" else "Smart Suggestions"
                        LauncherSettings.CARD_WIDGETS -> "Widgets"
                        LauncherSettings.CARD_FOLDERS -> if (isVi) "Thư mục" else "Folders"
                        LauncherSettings.CARD_FAVORITES -> if (isVi) "Ứng dụng yêu thích" else "Favorites"
                        LauncherSettings.CARD_RECENTS -> if (isVi) "Mở gần đây" else "Recent Apps"
                        else -> cardId
                    }

                    item(key = "home_card_$cardId") {
                        DraggableHomeSectionCard(
                            cardId = cardId,
                            title = cardTitle,
                            isEditMode = isEditMode,
                            swapThresholdPx = swapThresholdPx,
                            onMoveDirection = { dir -> moveVisibleCard(cardId, dir) }
                        ) {
                            when (cardId) {
                                LauncherSettings.CARD_CLOCK -> {
                                    FlowClockHeader(
                                        settings = effectiveSettings,
                                        battery = state.battery,
                                        weather = state.weather,
                                        calendarEvents = state.calendarEvents,
                                        mediaState = state.mediaState,
                                        onMediaPlayPause = onMediaPlayPause,
                                        onMediaNext = onMediaNext,
                                        onMediaPrev = onMediaPrev,
                                        onClockClick = onOpenQuickPanel,
                                        onClockLongClick = {
                                            isEditMode = !isEditMode
                                            if (settings.hapticFeedback) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(FlowSpacing.md))
                                }

                                LauncherSettings.CARD_SMART -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = FlowSpacing.md, end = FlowSpacing.lg, top = FlowSpacing.xs, bottom = FlowSpacing.xs)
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
                                    Spacer(modifier = Modifier.height(FlowSpacing.sm))
                                }

                                LauncherSettings.CARD_WIDGETS -> {
                                    AppWidgetStackView(
                                        slots = state.widgetSlots,
                                        widgetHostManager = widgetHostManager,
                                        onRemoveWidget = onRemoveWidget
                                    )
                                    Spacer(modifier = Modifier.height(FlowSpacing.md))
                                }

                                LauncherSettings.CARD_FOLDERS -> {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        homeFolders.forEach { folder ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = FlowSpacing.touchTargetMin)
                                                    .clickable { onFolderClick(folder) }
                                                    .padding(start = FlowSpacing.md, end = FlowSpacing.lg, top = FlowSpacing.sm, bottom = FlowSpacing.sm),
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
                                    }
                                }

                                LauncherSettings.CARD_FAVORITES -> {
                                    if (favOrder.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.no_favorites_yet),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = flowColors.wallpaperTextSecondary,
                                            modifier = Modifier.padding(start = FlowSpacing.md, end = FlowSpacing.lg, top = FlowSpacing.md, bottom = FlowSpacing.md)
                                        )
                                    } else {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            favOrder.forEach { app ->
                                                if (isEditMode) {
                                                    DraggableFavoriteRow(
                                                        app = app,
                                                        settings = settings,
                                                        iconCache = iconCache,
                                                        notifications = state.notificationsByPackage[app.packageName].orEmpty(),
                                                        swapThresholdPx = favSwapThresholdPx,
                                                        onMoveDirection = { dir -> moveFavoriteApp(app.id, dir) }
                                                    )
                                                } else {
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
                                        }
                                    }
                                }

                                LauncherSettings.CARD_RECENTS -> {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Spacer(modifier = Modifier.height(FlowSpacing.xs))
                                        Text(
                                            text = if (isVi) "Gần đây" else "Recent",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = flowColors.wallpaperTextSecondary,
                                            modifier = Modifier.padding(start = FlowSpacing.md, end = FlowSpacing.lg, top = FlowSpacing.xs, bottom = FlowSpacing.xs)
                                        )
                                        state.recentApps.take(3).forEach { app ->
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
                            }
                        }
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

        if (showProfileSheet) {
            ProfileAndThemeDialog(
                avatarBitmap = avatarBitmap,
                hasCustomAvatar = settings.userAvatarPath.isNotBlank(),
                currentPreset = effectiveSettings.themePreset,
                isVi = isVi,
                onPickAvatar = {
                    showProfileSheet = false
                    onPickAvatar()
                },
                onClearAvatar = {
                    onClearAvatar()
                },
                onSelectTheme = { preset ->
                    onSelectThemePreset(preset)
                },
                onDismiss = { showProfileSheet = false }
            )
        }
    }
}

@Composable
private fun ProfileAndThemeDialog(
    avatarBitmap: ImageBitmap?,
    hasCustomAvatar: Boolean,
    currentPreset: FlowThemePreset,
    isVi: Boolean,
    onPickAvatar: () -> Unit,
    onClearAvatar: () -> Unit,
    onSelectTheme: (FlowThemePreset) -> Unit,
    onDismiss: () -> Unit
) {
    val presets = remember {
        listOf(
            Triple(FlowThemePreset.LUCIAN_LAB, "Lucian Lab", Color(0xFF141821) to Color(0xFF7DD3FC)),
            Triple(FlowThemePreset.SNOW_WHITE, "Snow White", Color(0xFFF6F7FB) to Color(0xFF2563EB)),
            Triple(FlowThemePreset.PAPER_SEPIA, "Warm Paper", Color(0xFFF5EFE6) to Color(0xFFB45309)),
            Triple(FlowThemePreset.NORDIC, "Nordic", Color(0xFF1B2430) to Color(0xFF93C5FD)),
            Triple(FlowThemePreset.TOKYO_NIGHT, "Tokyo Night", Color(0xFF16162A) to Color(0xFFC084FC)),
            Triple(FlowThemePreset.PURE_BLACK, "AMOLED", Color(0xFF000000) to Color(0xFFE5E7EB))
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Large Circular Avatar with camera overlay badge
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clickable(onClick = onPickAvatar),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarBitmap != null) {
                            Image(
                                bitmap = avatarBitmap,
                                contentDescription = if (isVi) "Ảnh đại diện" else "Avatar",
                                contentScale = ContentScale.Crop,
                                filterQuality = FilterQuality.Medium,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = if (isVi) "Đổi ảnh" else "Change photo",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                // Avatar action buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onPickAvatar)
                    ) {
                        Text(
                            text = if (isVi) "Đổi ảnh đại diện" else "Change Avatar",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                    if (hasCustomAvatar) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onClearAvatar)
                        ) {
                            Text(
                                text = if (isVi) "Xóa ảnh" else "Remove",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Quick Theme Switcher Section
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isVi) "Giao diện nhanh" else "Quick Theme",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        presets.forEach { (preset, label, colors) ->
                            val selected = preset == currentPreset
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    )
                                    .border(
                                        width = if (selected) 1.5.dp else 0.75.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { onSelectTheme(preset) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(colors.first)
                                        .border(2.dp, colors.second, CircleShape)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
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

@Composable
private fun DraggableHomeSectionCard(
    cardId: String,
    title: String,
    isEditMode: Boolean,
    swapThresholdPx: Float,
    onMoveDirection: (Int) -> Unit,
    content: @Composable () -> Unit
) {
    if (!isEditMode) {
        content()
        return
    }
    val flowColors = LocalFlowColors.current
    val latestOnMove by rememberUpdatedState(onMoveDirection)
    var dragOffsetY by remember(cardId) { mutableFloatStateOf(0f) }
    var isDragging by remember(cardId) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 10f else 0f)
            .graphicsLayer {
                translationY = dragOffsetY
                scaleX = if (isDragging) 1.02f else 1f
                scaleY = if (isDragging) 1.02f else 1f
            }
            .padding(start = FlowSpacing.md, end = FlowSpacing.lg, top = 4.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                flowColors.panelSurface.copy(alpha = if (isDragging) 0.78f else 0.44f)
            )
            .border(
                width = if (isDragging) 1.5.dp else 0.75.dp,
                color = if (isDragging) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(top = 6.dp, bottom = 6.dp)
    ) {
        // Drag handle header strip — grab and drag vertically to reorder cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(cardId, swapThresholdPx) {
                    detectVerticalDragGestures(
                        onDragStart = { isDragging = true },
                        onDragEnd = {
                            isDragging = false
                            dragOffsetY = 0f
                        },
                        onDragCancel = {
                            isDragging = false
                            dragOffsetY = 0f
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            dragOffsetY += dragAmount
                            if (dragOffsetY > swapThresholdPx) {
                                latestOnMove(1)
                                dragOffsetY -= swapThresholdPx
                            } else if (dragOffsetY < -swapThresholdPx) {
                                latestOnMove(-1)
                                dragOffsetY += swapThresholdPx
                            }
                        }
                    )
                }
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
            Icon(
                imageVector = Icons.Outlined.DragHandle,
                contentDescription = "Drag $title",
                tint = flowColors.wallpaperTextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        content()
    }
}

@Composable
private fun DraggableFavoriteRow(
    app: AppItem,
    settings: LauncherSettings,
    iconCache: AppIconCache,
    notifications: List<LauncherNotification>,
    swapThresholdPx: Float,
    onMoveDirection: (Int) -> Unit
) {
    val flowColors = LocalFlowColors.current
    val latestOnMove by rememberUpdatedState(onMoveDirection)
    var dragOffsetY by remember(app.id) { mutableFloatStateOf(0f) }
    var isDragging by remember(app.id) { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 12f else 0f)
            .graphicsLayer {
                translationY = dragOffsetY
                scaleX = if (isDragging) 1.02f else 1f
                scaleY = if (isDragging) 1.02f else 1f
            }
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isDragging) flowColors.panelSurface.copy(alpha = 0.85f) else Color.Transparent
            )
            .border(
                width = if (isDragging) 1.dp else 0.dp,
                color = if (isDragging) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .pointerInput(app.id, swapThresholdPx) {
                detectVerticalDragGestures(
                    onDragStart = { isDragging = true },
                    onDragEnd = {
                        isDragging = false
                        dragOffsetY = 0f
                    },
                    onDragCancel = {
                        isDragging = false
                        dragOffsetY = 0f
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        dragOffsetY += dragAmount
                        if (dragOffsetY > swapThresholdPx) {
                            latestOnMove(1)
                            dragOffsetY -= swapThresholdPx
                        } else if (dragOffsetY < -swapThresholdPx) {
                            latestOnMove(-1)
                            dragOffsetY += swapThresholdPx
                        }
                    }
                )
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f)) {
            AppRowItem(
                app = app,
                settings = settings,
                iconCache = iconCache,
                notifications = notifications,
                onClick = {},
                onLongClick = {},
                showLabel = settings.showFavoriteLabels
            )
        }
        Icon(
            imageVector = Icons.Outlined.DragHandle,
            contentDescription = "Reorder ${app.displayLabel}",
            tint = flowColors.wallpaperTextSecondary,
            modifier = Modifier
                .padding(end = 12.dp)
                .size(20.dp)
        )
    }
}
