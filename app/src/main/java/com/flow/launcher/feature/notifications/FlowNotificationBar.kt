package com.flow.launcher.feature.notifications

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.flow.launcher.R
import com.flow.launcher.core.designsystem.FlowSpacing
import com.flow.launcher.core.designsystem.LocalFlowColors
import com.flow.launcher.core.platform.AppIconCache
import com.flow.launcher.domain.model.AppItem
import com.flow.launcher.domain.model.LauncherNotification

/**
 * Sleek Lucian.lab top notification pill on the Home screen.
 * Appears only when there are active notifications; tapping opens the theme-matched Notification Center.
 */
@Composable
fun TopNotificationPill(
    notificationsByPackage: Map<String, List<LauncherNotification>>,
    hideSensitive: Boolean,
    onOpenCenter: () -> Unit,
    onDismissTop: (LauncherNotification) -> Unit,
    modifier: Modifier = Modifier
) {
    val all = remember(notificationsByPackage) {
        notificationsByPackage.values.flatten().sortedByDescending { it.timestamp }
    }
    if (all.isEmpty()) return

    val top = all.first()
    val flowColors = LocalFlowColors.current
    val pillShape = RoundedCornerShape(22.dp)

    val titleText = if (hideSensitive && top.isSensitive) {
        "Thông báo bảo mật"
    } else {
        top.title.ifBlank { top.packageName.substringAfterLast('.') }
    }
    val bodyText = if (hideSensitive && top.isSensitive) {
        "Chạm để xem"
    } else {
        top.text
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.xs)
            .clip(pillShape)
            .background(flowColors.panelSurface.copy(alpha = 0.72f))
            .border(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), pillShape)
            .clickable(onClick = onOpenCenter)
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Accent unread dot + count pill
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = all.size.coerceAtMost(99).toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titleText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = flowColors.wallpaperTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (bodyText.isNotBlank()) {
                Text(
                    text = bodyText,
                    style = MaterialTheme.typography.labelSmall,
                    color = flowColors.wallpaperTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (top.isClearable) {
            IconButton(
                onClick = { onDismissTop(top) },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.dismiss),
                    tint = flowColors.wallpaperTextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Theme-matched Notification Center sheet with grouped previews, direct RemoteInput reply,
 * and one-tap dismiss. Zero logging, zero network transmission.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationCenterSheet(
    notificationsByPackage: Map<String, List<LauncherNotification>>,
    allApps: List<AppItem>,
    iconCache: AppIconCache,
    hasAccess: Boolean,
    hideSensitive: Boolean,
    onGrantAccess: () -> Unit,
    onOpenNotification: (LauncherNotification) -> Unit,
    onDismissNotification: (LauncherNotification) -> Unit,
    onReplyNotification: (LauncherNotification, String) -> Unit,
    onDismiss: () -> Unit
) {
    val appByPkg = remember(allApps) { allApps.associateBy { it.packageName } }
    val allNotifs = remember(notificationsByPackage) {
        notificationsByPackage.values.flatten().sortedByDescending { it.timestamp }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FlowSpacing.lg)
                .padding(bottom = FlowSpacing.xl)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stringResource(R.string.menu_notifications)} (${allNotifs.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close))
                }
            }

            Spacer(modifier = Modifier.height(FlowSpacing.sm))

            if (!hasAccess) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = FlowSpacing.lg),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsNone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(FlowSpacing.sm))
                    Text(
                        text = "Grant Notification Access to view & reply here",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(FlowSpacing.md))
                    Button(onClick = onGrantAccess) {
                        Text(stringResource(R.string.grant_permission))
                    }
                }
            } else if (allNotifs.isEmpty()) {
                Text(
                    text = "All caught up · No notifications",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = FlowSpacing.lg)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(FlowSpacing.sm)
                ) {
                    items(allNotifs, key = { it.key }) { notif ->
                        val app = appByPkg[notif.packageName]
                        val bmp = remember(app?.id) { app?.let { iconCache.getCached(it.id) } }
                        var replyText by remember(notif.key) { mutableStateOf("") }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .border(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                                .clickable {
                                    onOpenNotification(notif)
                                    onDismiss()
                                }
                                .padding(FlowSpacing.md)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = null,
                                        filterQuality = FilterQuality.Low,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    val appLabel = app?.displayLabel ?: notif.packageName.substringAfterLast('.')
                                    Text(
                                        text = appLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val title = if (hideSensitive && notif.isSensitive) "Protected notification" else notif.title
                                    if (title.isNotBlank()) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    val body = if (hideSensitive && notif.isSensitive) "Tap to open" else notif.text
                                    if (body.isNotBlank()) {
                                        Text(
                                            text = body,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (notif.isClearable) {
                                    IconButton(
                                        onClick = { onDismissNotification(notif) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.dismiss),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            if (notif.canDirectReply && !(hideSensitive && notif.isSensitive)) {
                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = replyText,
                                        onValueChange = { replyText = it },
                                        placeholder = { Text(stringResource(R.string.reply_hint)) },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            if (replyText.isNotBlank()) {
                                                onReplyNotification(notif, replyText)
                                                replyText = ""
                                            }
                                        }
                                    ) {
                                        Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = stringResource(R.string.send))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
