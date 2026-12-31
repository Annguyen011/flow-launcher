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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.flow.launcher.core.designsystem.FlowSpacing
import com.flow.launcher.core.designsystem.LocalFlowColors
import com.flow.launcher.core.platform.AppIconCache
import com.flow.launcher.core.preferences.LauncherSettings
import com.flow.launcher.domain.model.AppItem
import com.flow.launcher.domain.model.LauncherNotification

/**
 * Ultra-lightweight, zero-clip-path AppRowItem designed for 60fps scrolling on budget GPUs.
 * Icons are pre-clipped in AppIconCache on IO thread so Image draws directly without GPU clip layers.
 */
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

    val showIcon = settings.showAppIcons && !settings.ultraMinimalMode
    val badgeCount = if (settings.showNotificationBadges) notifications.size else 0
    val previewText = remember(notifications, settings.showNotificationPreviews, settings.hideSensitiveNotificationContent, settings.ultraMinimalMode) {
        if (!settings.showNotificationPreviews || notifications.isEmpty() || settings.ultraMinimalMode) {
            null
        } else {
            val top = notifications.first()
            if (settings.hideSensitiveNotificationContent && top.isSensitive) {
                "New notification"
            } else {
                listOf(top.title, top.text).filter { it.isNotBlank() }.joinToString(" · ").takeIf { it.isNotBlank() }
            }
        }
    }

    val effectivePreset = settings.effectiveForActiveProfile().themePreset
    var iconBitmap by remember(
        app.id,
        settings.iconPackPackage,
        settings.iconShape,
        effectivePreset,
        settings.useThemeIcons,
        settings.smartIconStyle
    ) {
        mutableStateOf<ImageBitmap?>(if (showIcon) iconCache.getCached(app.id) else null)
    }

    if (showIcon && iconBitmap == null) {
        LaunchedEffect(
            app.id,
            settings.iconPackPackage,
            settings.iconShape,
            effectivePreset,
            settings.useThemeIcons,
            settings.smartIconStyle
        ) {
            iconBitmap = iconCache.loadIcon(
                cacheKey = app.id,
                componentName = app.key.toComponentName(),
                userHandle = app.userHandle,
                customIconPackage = app.customIconPackage,
                customIconDrawable = app.customIconDrawable
            )
        }
    }

    val verticalPad = (settings.appSpacingDp / 2).coerceAtLeast(4).dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = FlowSpacing.touchTargetMin)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    if (settings.hapticFeedback) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onLongClick()
                }
            )
            .padding(horizontal = FlowSpacing.lg, vertical = verticalPad),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showIcon) {
            val bmp = iconBitmap
            val iconSize = settings.iconSizeDp.dp
            if (badgeCount == 0) {
                if (bmp != null) {
                    // Direct bitmap draw — ZERO Box wrapper, ZERO GPU clip path!
                    Image(
                        bitmap = bmp,
                        contentDescription = null,
                        filterQuality = FilterQuality.Low,
                        modifier = Modifier.size(iconSize)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(iconSize)
                            .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = app.displayLabel.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Box(contentAlignment = Alignment.TopEnd) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = null,
                            filterQuality = FilterQuality.Low,
                            modifier = Modifier.size(iconSize)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(iconSize)
                                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = badgeCount.coerceAtMost(9).toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(FlowSpacing.md))
        }

        if (previewText == null && !app.isWorkProfile && (showLabel || !showIcon) && (showIcon || badgeCount == 0)) {
            // Fast-path: single Text node, zero extra Column/Row nesting!
            Text(
                text = app.displayLabel,
                style = MaterialTheme.typography.titleMedium,
                color = primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        } else {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                if (showLabel || !showIcon) {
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
                        if (!showIcon && badgeCount > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                            )
                        }
                    }
                }
                if (previewText != null) {
                    Text(
                        text = previewText,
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
