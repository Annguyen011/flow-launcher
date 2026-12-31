package com.flow.launcher.feature.home.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.flow.launcher.core.designsystem.FlowSpacing
import com.flow.launcher.core.designsystem.LocalFlowColors
import com.flow.launcher.core.designsystem.toComposeShape
import com.flow.launcher.core.platform.AppIconCache
import com.flow.launcher.core.preferences.LauncherSettings
import com.flow.launcher.domain.model.AppItem
import com.flow.launcher.domain.model.LauncherNotification

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppRowItem(
    app: AppItem,
    settings: LauncherSettings,
    iconCache: AppIconCache,
    notifications: List<LauncherNotification>,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    onWallpaper: Boolean = true
) {
    val flowColors = LocalFlowColors.current
    val haptic = LocalHapticFeedback.current
    val primaryText = if (onWallpaper) flowColors.wallpaperTextPrimary else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (onWallpaper) flowColors.wallpaperTextSecondary else MaterialTheme.colorScheme.onSurfaceVariant

    var iconBitmap by remember(app.id, settings.iconPackPackage) {
        mutableStateOf<ImageBitmap?>(iconCache.getCached(app.id))
    }

    if (settings.showAppIcons && !settings.ultraMinimalMode) {
        LaunchedEffect(app.id, settings.iconPackPackage) {
            if (iconBitmap == null) {
                iconBitmap = iconCache.loadIcon(
                    cacheKey = app.id,
                    componentName = app.key.toComponentName(),
                    userHandle = app.userHandle,
                    customIconPackage = app.customIconPackage,
                    customIconDrawable = app.customIconDrawable
                )
            }
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = FlowSpacing.touchTargetMin)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    if (settings.hapticFeedback) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onLongClick()
                }
            )
            .padding(
                horizontal = FlowSpacing.lg,
                vertical = (settings.appSpacingDp / 2).coerceAtLeast(4).dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (settings.showAppIcons && !settings.ultraMinimalMode) {
            Box(contentAlignment = Alignment.TopEnd) {
                val shape = settings.iconShape.toComposeShape()
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap!!,
                        contentDescription = app.displayLabel,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(settings.iconSizeDp.dp)
                            .clip(shape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(settings.iconSizeDp.dp)
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = app.displayLabel.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (settings.showNotificationBadges && notifications.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = notifications.size.coerceAtMost(9).toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(FlowSpacing.md))
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            if (showLabel || !settings.showAppIcons || settings.ultraMinimalMode) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = app.displayLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.isWorkProfile) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Outlined.WorkOutline,
                            contentDescription = "Work profile",
                            tint = secondaryText,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if ((!settings.showAppIcons || settings.ultraMinimalMode) &&
                        settings.showNotificationBadges && notifications.isNotEmpty()
                    ) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }

            if (settings.showNotificationPreviews && notifications.isNotEmpty() && !settings.ultraMinimalMode) {
                val top = notifications.first()
                val preview = if (settings.hideSensitiveNotificationContent && top.isSensitive) {
                    "New notification"
                } else {
                    listOf(top.title, top.text).filter { it.isNotBlank() }.joinToString(" · ")
                }
                if (preview.isNotBlank()) {
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
