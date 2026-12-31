package com.flow.launcher.feature.applist

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flow.launcher.core.designsystem.FlowSpacing
import com.flow.launcher.core.platform.AppIconCache
import com.flow.launcher.core.preferences.LauncherSettings
import com.flow.launcher.domain.model.AppItem

data class AppLetterGroup(
    val letter: Char,
    val apps: List<AppItem>
)

/**
 * FLOWCHART MODE:
 * Engineering schematic layout with a vertical backbone rail, hexagonal/rounded letter hubs,
 * right-angle connector branches with arrowheads, and hairline app nodes.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FlowchartAppListView(
    groups: List<AppLetterGroup>,
    listState: LazyListState,
    settings: LauncherSettings,
    iconCache: AppIconCache,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.48f)
    val accentColor = MaterialTheme.colorScheme.primary
    val nodeSurface = MaterialTheme.colorScheme.surface
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = FlowSpacing.lg,
            end = FlowSpacing.lg,
            top = FlowSpacing.sm,
            bottom = FlowSpacing.xxl
        )
    ) {
        groups.forEachIndexed { groupIdx, group ->
            val isLastGroup = groupIdx == groups.lastIndex

            // Flowchart Hub Node (Letter)
            item(key = "fc_hub_${group.letter}", contentType = "fc_hub") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentColor.copy(alpha = 0.18f))
                            .border(1.2.dp, accentColor, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = group.letter.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${group.apps.size} nodes",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Connected Flowchart App Nodes
            itemsIndexed(
                items = group.apps,
                key = { _, app -> "fc_app_${app.id}" },
                contentType = { _, _ -> "fc_app" }
            ) { idx, app ->
                val isLastInGroup = idx == group.apps.lastIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Flowchart orthogonal trunk + arrow branch
                    Canvas(
                        modifier = Modifier
                            .width(42.dp)
                            .fillMaxHeight()
                    ) {
                        val trunkX = 17.dp.toPx()
                        val midY = size.height / 2f
                        val endX = size.width - 4.dp.toPx()

                        // Vertical trunk
                        val bottomY = if (isLastInGroup && isLastGroup) midY else size.height
                        drawLine(
                            color = lineColor,
                            start = Offset(trunkX, 0f),
                            end = Offset(trunkX, bottomY),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        // Horizontal branch to node
                        drawLine(
                            color = lineColor,
                            start = Offset(trunkX, midY),
                            end = Offset(endX, midY),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        // Arrowhead pointing into node
                        val arrowSize = 4.5.dp.toPx()
                        drawLine(
                            color = accentColor,
                            start = Offset(endX - arrowSize, midY - arrowSize * 0.7f),
                            end = Offset(endX, midY),
                            strokeWidth = 1.8.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = accentColor,
                            start = Offset(endX - arrowSize, midY + arrowSize * 0.7f),
                            end = Offset(endX, midY),
                            strokeWidth = 1.8.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        // Junction dot
                        drawCircle(color = accentColor, radius = 3.dp.toPx(), center = Offset(trunkX, midY))
                    }

                    // Flowchart App Box Node
                    val nodeShape = RoundedCornerShape(14.dp)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(nodeShape)
                            .background(nodeSurface)
                            .border(0.8.dp, borderColor, nodeShape)
                            .combinedClickable(
                                onClick = { onAppClick(app) },
                                onLongClick = { onAppLongClick(app) }
                            )
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (settings.showAppIcons && !settings.ultraMinimalMode) {
                            CachedAppIcon(app = app, settings = settings, iconCache = iconCache, sizeDp = 28)
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Text(
                            text = app.displayLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * DIAGRAM / MINDMAP MODE:
 * Curved cubic-Bezier branches radiating from each letter root node to compact 2-column app chips.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DiagramAppListView(
    groups: List<AppLetterGroup>,
    listState: LazyListState,
    settings: LauncherSettings,
    iconCache: AppIconCache,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val curveColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
    val accent = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val outline = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = FlowSpacing.md,
            end = FlowSpacing.lg,
            top = FlowSpacing.sm,
            bottom = FlowSpacing.xxl
        ),
        verticalArrangement = Arrangement.spacedBy(FlowSpacing.lg)
    ) {
        itemsIndexed(
            items = groups,
            key = { _, g -> "diag_${g.letter}" },
            contentType = { _, _ -> "diag_cluster" }
        ) { _, group ->
            val chunked = remember(group.apps) { group.apps.chunked(2) }
            val clusterHeightDp = (chunked.size * 52).coerceAtLeast(56).dp

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Root circular hub node
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.4.dp, accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = group.letter.toString(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent
                    )
                }

                // Bezier mindmap connector curves
                Canvas(
                    modifier = Modifier
                        .width(28.dp)
                        .height(clusterHeightDp)
                ) {
                    val rowsCount = chunked.size.coerceAtLeast(1)
                    val startY = size.height / 2f
                    val rowStep = size.height / rowsCount
                    for (i in 0 until rowsCount) {
                        val endY = rowStep * i + rowStep / 2f
                        val path = Path().apply {
                            moveTo(0f, startY)
                            cubicTo(
                                size.width * 0.55f, startY,
                                size.width * 0.45f, endY,
                                size.width, endY
                            )
                        }
                        drawPath(
                            path = path,
                            color = curveColor,
                            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // 2-column child nodes
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    chunked.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { app ->
                                val pillShape = RoundedCornerShape(22.dp)
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(pillShape)
                                        .background(surface)
                                        .border(0.8.dp, outline, pillShape)
                                        .combinedClickable(
                                            onClick = { onAppClick(app) },
                                            onLongClick = { onAppLongClick(app) }
                                        )
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (settings.showAppIcons && !settings.ultraMinimalMode) {
                                        CachedAppIcon(app = app, settings = settings, iconCache = iconCache, sizeDp = 24)
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = app.displayLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * COMPACT GRID MODE:
 * Clean 4-column grid grouped by letter with themed custom icons.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GridAppListView(
    groups: List<AppLetterGroup>,
    listState: LazyListState,
    settings: LauncherSettings,
    iconCache: AppIconCache,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = FlowSpacing.md,
            end = FlowSpacing.lg,
            top = FlowSpacing.sm,
            bottom = FlowSpacing.xxl
        ),
        verticalArrangement = Arrangement.spacedBy(FlowSpacing.md)
    ) {
        groups.forEach { group ->
            item(key = "grid_hdr_${group.letter}", contentType = "grid_hdr") {
                Text(
                    text = group.letter.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 6.dp, top = 4.dp)
                )
            }
            val rows = group.apps.chunked(4)
            itemsIndexed(
                items = rows,
                key = { idx, _ -> "grid_${group.letter}_$idx" },
                contentType = { _, _ -> "grid_row" }
            ) { _, rowApps ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowApps.forEach { app ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .combinedClickable(
                                    onClick = { onAppClick(app) },
                                    onLongClick = { onAppLongClick(app) }
                                )
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CachedAppIcon(app = app, settings = settings, iconCache = iconCache, sizeDp = 42)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = app.displayLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    repeat(4 - rowApps.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CachedAppIcon(
    app: AppItem,
    settings: LauncherSettings,
    iconCache: AppIconCache,
    sizeDp: Int
) {
    val effectivePreset = settings.effectiveForActiveProfile().themePreset
    var bmp by remember(app.id, effectivePreset, settings.useThemeIcons, settings.smartIconStyle, settings.iconShape, settings.iconPackPackage) {
        mutableStateOf<ImageBitmap?>(iconCache.getCached(app.id))
    }
    if (bmp == null) {
        LaunchedEffect(app.id, effectivePreset, settings.useThemeIcons, settings.smartIconStyle, settings.iconShape, settings.iconPackPackage) {
            bmp = iconCache.loadIcon(
                cacheKey = app.id,
                componentName = app.key.toComponentName(),
                userHandle = app.userHandle,
                customIconPackage = app.customIconPackage,
                customIconDrawable = app.customIconDrawable
            )
        }
    }
    val current = bmp
    if (current != null) {
        Image(
            bitmap = current,
            contentDescription = null,
            filterQuality = FilterQuality.Low,
            modifier = Modifier.size(sizeDp.dp)
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = app.displayLabel.take(1).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
