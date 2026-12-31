package com.flow.launcher.feature.applist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.flow.launcher.R
import com.flow.launcher.core.designsystem.FlowSpacing
import com.flow.launcher.core.designsystem.LocalFlowColors
import com.flow.launcher.core.platform.AppIconCache
import com.flow.launcher.core.preferences.AppSortOrder
import com.flow.launcher.core.preferences.HandednessOption
import com.flow.launcher.domain.model.AppItem
import com.flow.launcher.feature.home.LauncherUiState
import com.flow.launcher.feature.home.components.AppRowItem
import kotlinx.coroutines.launch

private sealed interface AppListRow {
    data class Header(val letter: Char) : AppListRow
    data class Entry(val app: AppItem) : AppListRow
}

@Composable
fun AppListScreen(
    state: LauncherUiState,
    initialLetter: Char?,
    iconCache: AppIconCache,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    onToggleSortOrder: () -> Unit,
    onOpenSearch: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = state.settings
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val headerHeightDp = 32.dp
    val appRowHeightDp = (settings.iconSizeDp + settings.appSpacingDp + 12).coerceAtLeast(52).dp
    val headerHeightPx = with(density) { headerHeightDp.toPx() }
    val appRowHeightPx = with(density) { appRowHeightDp.toPx() }
    var viewportHeightPx by remember { mutableFloatStateOf(1f) }

    val (rows, letterToIndex, availableLetters) = remember(state.visibleApps, settings.appSortOrder) {
        if (settings.appSortOrder == AppSortOrder.FREQUENCY) {
            val entries = state.visibleApps.map { AppListRow.Entry(it) }
            Triple(entries, emptyMap<Char, Int>(), emptyList<Char>())
        } else {
            val grouped = state.visibleApps.groupBy { it.alphabetBucket }
            val sortedKeys = grouped.keys.sortedWith(
                compareBy<Char> { if (it == '#') 0 else 1 }.thenBy { it }
            )
            val result = ArrayList<AppListRow>(state.visibleApps.size + sortedKeys.size)
            val indexMap = HashMap<Char, Int>()
            for (ch in sortedKeys) {
                indexMap[ch] = result.size
                result.add(AppListRow.Header(ch))
                for (app in grouped[ch].orEmpty()) {
                    result.add(AppListRow.Entry(app))
                }
            }
            Triple(result, indexMap, sortedKeys)
        }
    }

    // Exact cumulative pixel height table for monotonic, zero-jitter slow dragging
    val cumulativeTopsPx = remember(rows, headerHeightPx, appRowHeightPx) {
        FloatArray(rows.size + 1).also { arr ->
            var acc = 0f
            for (i in rows.indices) {
                arr[i] = acc
                acc += when (rows[i]) {
                    is AppListRow.Header -> headerHeightPx
                    is AppListRow.Entry -> appRowHeightPx
                }
            }
            arr[rows.size] = acc
        }
    }
    val totalContentHeightPx = cumulativeTopsPx[rows.size]

    LaunchedEffect(initialLetter, letterToIndex) {
        if (initialLetter != null) {
            val idx = letterToIndex[initialLetter]
            if (idx != null) listState.scrollToItem(idx)
        }
    }

    val scrubberOnRight = settings.handedness == HandednessOption.RIGHT

    Box(
        modifier = modifier
            .fillMaxSize()
            // Solid opaque background eliminates full-screen wallpaper alpha overdraw during 60fps scroll
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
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
                        contentDescription = stringResource(R.string.back)
                    )
                }
                Text(
                    text = "${stringResource(R.string.all_apps)} (${state.visibleApps.size})",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleSortOrder, modifier = Modifier.size(FlowSpacing.touchTargetMin)) {
                    Icon(
                        imageVector = if (settings.appSortOrder == AppSortOrder.ALPHABETICAL) {
                            Icons.Outlined.SortByAlpha
                        } else {
                            Icons.AutoMirrored.Outlined.TrendingUp
                        },
                        contentDescription = "Sort order"
                    )
                }
                IconButton(onClick = onOpenSearch, modifier = Modifier.size(FlowSpacing.touchTargetMin)) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.search_apps_hint)
                    )
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { viewportHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                        .padding(
                            start = if (!scrubberOnRight && availableLetters.isNotEmpty()) 36.dp else 0.dp,
                            end = if (scrubberOnRight && availableLetters.isNotEmpty()) 36.dp else 0.dp
                        ),
                    contentPadding = PaddingValues(bottom = FlowSpacing.xxl)
                ) {
                    items(
                        items = rows,
                        key = { row ->
                            when (row) {
                                is AppListRow.Header -> "hdr_${row.letter}"
                                is AppListRow.Entry -> "app_${row.app.id}"
                            }
                        },
                        contentType = { row ->
                            when (row) {
                                is AppListRow.Header -> 0
                                is AppListRow.Entry -> 1
                            }
                        }
                    ) { row ->
                        when (row) {
                            is AppListRow.Header -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(headerHeightDp)
                                        .padding(horizontal = FlowSpacing.lg),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = row.letter.toString(),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            is AppListRow.Entry -> {
                                AppRowItem(
                                    app = row.app,
                                    settings = settings,
                                    iconCache = iconCache,
                                    notifications = state.notificationsByPackage[row.app.packageName].orEmpty(),
                                    onClick = { onAppClick(row.app) },
                                    onLongClick = { onAppLongClick(row.app) },
                                    onWallpaper = false,
                                    modifier = Modifier.height(appRowHeightDp)
                                )
                            }
                        }
                    }
                }

                if (settings.showAlphabetScrollbar && rows.isNotEmpty()) {
                    val currentVisibleLetter by remember(rows) {
                        derivedStateOf {
                            val idx = listState.firstVisibleItemIndex.coerceIn(0, rows.lastIndex)
                            when (val r = rows[idx]) {
                                is AppListRow.Header -> r.letter
                                is AppListRow.Entry -> r.app.alphabetBucket
                            }
                        }
                    }

                    AlphabetScrubber(
                        availableLetters = availableLetters,
                        hapticEnabled = settings.hapticFeedback,
                        sensitivity = settings.alphabetSensitivity,
                        isOnRight = scrubberOnRight,
                        activeLetterOverride = currentVisibleLetter,
                        scrollProgress = {
                            val scrollable = (totalContentHeightPx - viewportHeightPx).coerceAtLeast(1f)
                            val firstIdx = listState.firstVisibleItemIndex.coerceIn(0, rows.lastIndex)
                            val currentPx = cumulativeTopsPx[firstIdx] + listState.firstVisibleItemScrollOffset
                            (currentPx / scrollable).coerceIn(0f, 1f)
                        },
                        onFractionChanged = { fraction ->
                            val scrollable = (totalContentHeightPx - viewportHeightPx).coerceAtLeast(0f)
                            val targetPx = (fraction * scrollable).coerceIn(0f, scrollable)
                            // Binary search exact row index in O(log N) — strictly monotonic, zero oscillation!
                            var lo = 0
                            var hi = rows.lastIndex
                            while (lo < hi) {
                                val mid = (lo + hi + 1) ushr 1
                                if (cumulativeTopsPx[mid] <= targetPx) lo = mid else hi = mid - 1
                            }
                            val offsetPx = (targetPx - cumulativeTopsPx[lo]).toInt().coerceAtLeast(0)
                            listState.requestScrollToItem(lo, offsetPx)
                        },
                        onLetterSelected = { ch ->
                            val idx = letterToIndex[ch]
                            if (idx != null) listState.requestScrollToItem(idx)
                        },
                        modifier = Modifier
                            .align(if (scrubberOnRight) Alignment.CenterEnd else Alignment.CenterStart)
                            .fillMaxHeight(0.88f)
                    )
                }
            }
        }
    }
}
