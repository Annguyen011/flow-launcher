package com.flow.launcher.feature.recents

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ClearAll
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.flow.launcher.core.designsystem.FlowSpacing
import com.flow.launcher.core.designsystem.ThemeWallpaperArtwork
import com.flow.launcher.core.platform.AppIconCache
import com.flow.launcher.domain.model.AppItem
import com.flow.launcher.feature.home.LauncherUiState

/**
 * Theme-matched Recents Deck opened via Swipe Up from Home.
 * Displays recently launched apps as swipe-up-to-dismiss cards styled with the active theme,
 * with direct shortcuts to Android App Info (for official Force Stop) and System Recents.
 */
@Composable
fun RecentsDeckScreen(
    state: LauncherUiState,
    iconCache: AppIconCache,
    onOpenApp: (AppItem) -> Unit,
    onDismissRecent: (AppItem) -> Unit,
    onTogglePinRecent: (AppItem) -> Unit = {},
    onOpenAppInfo: (AppItem) -> Unit,
    onClearAll: () -> Unit,
    onOpenSystemRecents: () -> Unit,
    onOpenSearch: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = state.settings
    // Uses unified Focus-filtered recentApps from LauncherViewModel (P0-5!)
    val recentApps = state.recentApps

    Box(modifier = modifier.fillMaxSize()) {
        if (s.useThemeWallpaper) {
            ThemeWallpaperArtwork(preset = s.themePreset, modifier = Modifier.fillMaxSize())
        }

        // Theme-matched translucent backdrop
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.84f))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = FlowSpacing.lg)
        ) {
            // Top bar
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Recent App History",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Swipe up to remove from history · Tap info for Android App Settings",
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

            // Main horizontal swipeable card deck
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (recentApps.isEmpty()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No recent apps in Flow",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(FlowSpacing.xs))
                        Text(
                            text = "Apps you launch from Flow Launcher will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = FlowSpacing.xl),
                        horizontalArrangement = Arrangement.spacedBy(FlowSpacing.lg),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(recentApps, key = { "recent_card_${it.id}" }) { app ->
                            RecentAppCard(
                                app = app,
                                isPinned = app.id in state.pinnedRecentKeys,
                                state = state,
                                iconCache = iconCache,
                                onOpen = { onOpenApp(app) },
                                onDismiss = { onDismissRecent(app) },
                                onTogglePin = { onTogglePinRecent(app) },
                                onAppInfo = { onOpenAppInfo(app) }
                            )
                        }
                    }
                }
            }

            // Bottom action bar (Clear All + System Recents)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FlowSpacing.xl),
                horizontalArrangement = Arrangement.spacedBy(FlowSpacing.md, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onClearAll,
                    enabled = recentApps.isNotEmpty()
                ) {
                    Icon(Icons.Outlined.ClearAll, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear All")
                }

                OutlinedButton(onClick = onOpenSystemRecents) {
                    Icon(Icons.Outlined.ViewCarousel, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("System Recents")
                }
            }
        }
    }
}

@Composable
private fun RecentAppCard(
    app: AppItem,
    isPinned: Boolean,
    state: LauncherUiState,
    iconCache: AppIconCache,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onAppInfo: () -> Unit
) {
    val s = state.settings
    var dragOffsetY by remember(app.id) { mutableFloatStateOf(0f) }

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

    val cardShape = RoundedCornerShape(26.dp)
    val minutesAgo = ((System.currentTimeMillis() - app.lastLaunchedAt) / 60_000L).coerceAtLeast(0L)
    val timeLabel = when {
        minutesAgo < 1L -> "Just now"
        minutesAgo < 60L -> "${minutesAgo}m ago"
        else -> "${minutesAgo / 60L}h ago"
    }

    Column(
        modifier = Modifier
            .width(224.dp)
            .height(340.dp)
            .graphicsLayer {
                translationY = dragOffsetY
                val progress = (-dragOffsetY / 260f).coerceIn(0f, 1f)
                alpha = 1f - progress * 0.7f
                scaleX = 1f - progress * 0.08f
                scaleY = 1f - progress * 0.08f
            }
            .pointerInput(app.id) {
                detectVerticalDragGestures(
                    onVerticalDrag = { _, dragAmount ->
                        // Allow swiping upward to dismiss card
                        dragOffsetY = (dragOffsetY + dragAmount).coerceAtMost(24f)
                    },
                    onDragEnd = {
                        if (dragOffsetY < -140f) {
                            onDismiss()
                        } else {
                            dragOffsetY = 0f
                        }
                    },
                    onDragCancel = { dragOffsetY = 0f }
                )
            }
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), cardShape)
            .clickable(onClick = onOpen)
            .padding(FlowSpacing.lg),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Card header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Row {
                IconButton(onClick = onTogglePin, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = if (isPinned) "Unpin" else "Pin",
                        tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(onClick = onAppInfo, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "App info / Force stop",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Dismiss",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Center showcase with themed custom icon
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val bmp = iconBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = app.displayLabel,
                    filterQuality = FilterQuality.Low,
                    modifier = Modifier.size(72.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = app.displayLabel.take(1).uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.height(FlowSpacing.md))
            Text(
                text = app.displayLabel,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Footer hint
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Tap to open · Swipe up to remove",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
