package com.flow.launcher.feature.recents

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ClearAll
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.flow.launcher.core.designsystem.FlowSpacing
import com.flow.launcher.core.designsystem.ThemeWallpaperArtwork
import com.flow.launcher.core.platform.AppIconCache
import com.flow.launcher.domain.model.AppItem
import com.flow.launcher.feature.home.LauncherUiState
import kotlin.math.abs

/**
 * Ultra-smooth, lightweight Layered / Stacked Cards Recents Deck.
 * Swipe any layered card left or right (GPU-only graphicsLayer) to dismiss cleanly.
 */
@Composable
fun RecentsDeckScreen(
    state: LauncherUiState,
    iconCache: AppIconCache,
    onOpenApp: (AppItem) -> Unit,
    onDismissRecent: (AppItem) -> Unit,
    onTogglePinRecent: (AppItem) -> Unit = {},
    onOpenAppInfo: (AppItem) -> Unit,
    onClearAll: (includePinned: Boolean) -> Unit,
    onOpenSystemRecents: () -> Unit,
    onRefreshSync: () -> Unit = {},
    onOpenUsageAccess: () -> Unit = {},
    onTogglePreferSystemRecents: (Boolean) -> Unit = {},
    onToggleAutoClearAfterSystemRecents: (Boolean) -> Unit = {},
    onOpenSearch: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = state.settings
    val effectivePreset = s.effectiveForActiveProfile().themePreset
    val isVi = LocalConfiguration.current.locales[0]?.language == "vi"
    val recentApps = state.recentApps

    Box(modifier = modifier.fillMaxSize()) {
        if (s.useThemeWallpaper && !s.useCustomTheme) {
            ThemeWallpaperArtwork(preset = effectivePreset, modifier = Modifier.fillMaxSize())
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.86f))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = FlowSpacing.lg)
        ) {
            // Compact top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FlowSpacing.sm, vertical = FlowSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(FlowSpacing.touchTargetMin)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.Layers,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isVi) "Lịch sử mở của Flow (${recentApps.size})" else "Flow Open History (${recentApps.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (isVi) "Chỉ là lịch sử mở · Bấm 'Đa nhiệm hệ thống' hoặc nút ⏻ để tắt thật trên máy" else "History only · Use System Recents or ⏻ Force Stop to close on Android",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onOpenSearch, modifier = Modifier.size(FlowSpacing.touchTargetMin)) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Real-time Android Sync status banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FlowSpacing.lg, vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .border(
                        0.75.dp,
                        if (state.hasUsageAccessForRecentsSync) Color(0xFF4CAF50).copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        RoundedCornerShape(14.dp)
                    )
                    .clickable {
                        if (state.hasUsageAccessForRecentsSync) onRefreshSync() else onOpenUsageAccess()
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (state.hasUsageAccessForRecentsSync) Color(0xFF4CAF50)
                                else MaterialTheme.colorScheme.primary
                            )
                    )
                    Text(
                        text = if (state.hasUsageAccessForRecentsSync) {
                            if (isVi) "Đã đồng bộ trạng thái app từ Android · Chạm để làm mới"
                            else "Synced with Android activity · Tap to refresh"
                        } else {
                            if (isVi) "Bật Usage Access để tự đồng bộ app mở/tắt từ Android"
                            else "Enable Usage Access to sync opened/closed apps from Android"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.Sync,
                    contentDescription = "Sync",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Quick OEM / itelOS sync mode chips (1-tap toggle without leaving Recents)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FlowSpacing.lg, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val autoClearOn = s.clearRecentsOnSystemOverviewReturn
                val preferSysOn = s.preferSystemRecents
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (autoClearOn) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        )
                        .border(
                            0.75.dp,
                            if (autoClearOn) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onToggleAutoClearAfterSystemRecents(!autoClearOn) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (isVi) {
                            if (autoClearOn) "✓ Tự dọn sau Đa nhiệm máy" else "Tự dọn sau Đa nhiệm máy"
                        } else {
                            if (autoClearOn) "✓ Sync Clear-All" else "Sync Clear-All"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (autoClearOn) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (autoClearOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (preferSysOn) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        )
                        .border(
                            0.75.dp,
                            if (preferSysOn) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onTogglePreferSystemRecents(!preferSysOn) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (isVi) {
                            if (preferSysOn) "✓ Mở thẳng Đa nhiệm máy" else "Ưu tiên Đa nhiệm máy"
                        } else {
                            if (preferSysOn) "✓ System Recents" else "Prefer System Recents"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (preferSysOn) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (preferSysOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Layered / Stacked Cards vertical deck (ultra-lightweight GPU swipe)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (recentApps.isEmpty()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.Layers,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(FlowSpacing.sm))
                        Text(
                            text = if (isVi) "Chưa có ứng dụng gần đây" else "No recent apps yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = FlowSpacing.lg,
                            end = FlowSpacing.lg,
                            top = FlowSpacing.md,
                            bottom = 72.dp
                        ),
                        // Negative spacing creates the sleek layered/stacked card overlap!
                        verticalArrangement = Arrangement.spacedBy((-36).dp)
                    ) {
                        itemsIndexed(recentApps, key = { _, app -> "stack_card_${app.id}" }) { index, app ->
                            LayeredRecentCard(
                                app = app,
                                layerIndex = index,
                                totalCount = recentApps.size,
                                isPinned = app.id in state.pinnedRecentKeys,
                                state = state,
                                iconCache = iconCache,
                                isVi = isVi,
                                onOpen = { onOpenApp(app) },
                                onDismiss = { onDismissRecent(app) },
                                onTogglePin = { onTogglePinRecent(app) },
                                onAppInfo = { onOpenAppInfo(app) }
                            )
                        }
                    }
                }
            }

            // Bottom action bar: Prominent System Recents (primary) + Clear History (secondary)
            val hasPinned = state.pinnedRecentKeys.isNotEmpty()
            var showClearMenu by remember { mutableStateOf(false) }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FlowSpacing.lg),
                horizontalArrangement = Arrangement.spacedBy(FlowSpacing.sm, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(onClick = onOpenSystemRecents) {
                    Icon(Icons.Outlined.ViewCarousel, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isVi) "Đa nhiệm hệ thống" else "System Recents")
                }

                OutlinedButton(
                    onClick = {
                        if (hasPinned) showClearMenu = true else onClearAll(false)
                    },
                    enabled = recentApps.isNotEmpty()
                ) {
                    Icon(Icons.Outlined.ClearAll, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isVi) "Xóa toàn bộ lịch sử" else "Clear History")
                }
            }

            if (showClearMenu) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { showClearMenu = false },
                    title = { Text(if (isVi) "Xóa lịch sử Flow" else "Clear Flow History") },
                    text = {
                        Text(
                            if (isVi) "Chỉ xóa danh sách lịch sử trong Flow (không đóng ứng dụng đang chạy trong Android). Bạn có muốn xóa cả thẻ đã ghim không?"
                            else "This only clears Flow's history (does not close Android tasks). Also remove pinned apps?"
                        )
                    },
                    confirmButton = {
                        androidx.compose.material3.TextButton(onClick = {
                            showClearMenu = false
                            onClearAll(true)
                        }) {
                            Text(if (isVi) "Xóa cả thẻ ghim" else "Clear including pinned")
                        }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(onClick = {
                            showClearMenu = false
                            onClearAll(false)
                        }) {
                            Text(if (isVi) "Giữ thẻ đã ghim" else "Keep pinned")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun LayeredRecentCard(
    app: AppItem,
    layerIndex: Int,
    totalCount: Int,
    isPinned: Boolean,
    state: LauncherUiState,
    iconCache: AppIconCache,
    isVi: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onAppInfo: () -> Unit
) {
    val s = state.settings
    var dragOffsetX by remember(app.id) { mutableFloatStateOf(0f) }

    val effectivePreset = s.effectiveForActiveProfile().themePreset
    var iconBitmap by remember(app.id, effectivePreset, s.useThemeIcons, s.smartIconStyle, s.iconShape) {
        mutableStateOf<ImageBitmap?>(iconCache.getCached(app.id))
    }
    if (iconBitmap == null) {
        LaunchedEffect(app.id, effectivePreset, s.useThemeIcons, s.smartIconStyle, s.iconShape) {
            iconBitmap = iconCache.loadIcon(
                cacheKey = app.id,
                componentName = app.key.toComponentName(),
                userHandle = app.userHandle,
                customIconPackage = app.customIconPackage,
                customIconDrawable = app.customIconDrawable
            )
        }
    }

    val cardShape = RoundedCornerShape(24.dp)
    val depthFactor = (1f - (totalCount - 1 - layerIndex).coerceAtMost(5) * 0.014f).coerceIn(0.92f, 1f)
    val minutesAgo = ((System.currentTimeMillis() - app.lastLaunchedAt) / 60_000L).coerceAtLeast(0L)
    val timeLabel = when {
        minutesAgo < 1L -> if (isVi) "Vừa xong" else "Just now"
        minutesAgo < 60L -> if (isVi) "${minutesAgo}p" else "${minutesAgo}m"
        else -> if (isVi) "${minutesAgo / 60L}g" else "${minutesAgo / 60L}h"
    }

    val cardGradient = Brush.verticalGradient(
        listOf(
            MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f)
        )
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(142.dp)
            .zIndex(layerIndex.toFloat())
            .graphicsLayer {
                translationX = dragOffsetX
                rotationZ = (dragOffsetX / 45f).coerceIn(-10f, 10f)
                val dismissProgress = (abs(dragOffsetX) / 300f).coerceIn(0f, 1f)
                alpha = 1f - dismissProgress * 0.75f
                scaleX = depthFactor * (1f - dismissProgress * 0.06f)
                scaleY = depthFactor * (1f - dismissProgress * 0.04f)
            }
            .pointerInput(app.id) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, dragAmount ->
                        dragOffsetX += dragAmount
                    },
                    onDragEnd = {
                        if (abs(dragOffsetX) > 150f) {
                            onDismiss()
                        } else {
                            dragOffsetX = 0f
                        }
                    },
                    onDragCancel = { dragOffsetX = 0f }
                )
            }
            .clip(cardShape)
            .background(cardGradient)
            .border(
                width = if (isPinned) 1.5.dp else 1.dp,
                color = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                shape = cardShape
            )
            .clickable(onClick = onOpen)
            .padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.md),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Card header row (always visible even when stacked!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap!!,
                    contentDescription = app.displayLabel,
                    filterQuality = FilterQuality.Low,
                    modifier = Modifier.size(38.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                )
            }
            Spacer(modifier = Modifier.width(FlowSpacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.displayLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onTogglePin, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Outlined.PushPin,
                    contentDescription = "Pin",
                    tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onAppInfo, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Outlined.PowerSettingsNew,
                    contentDescription = if (isVi) "Buộc dừng trong cài đặt Android" else "Force Stop in Android Settings",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = if (isVi) "Xóa khỏi lịch sử" else "Remove from history",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Subtle layer accent bar at bottom of card
        Box(
            modifier = Modifier
                .fillMaxWidth(0.32f)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                .align(Alignment.CenterHorizontally)
        )
    }
}
