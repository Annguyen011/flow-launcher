package com.flow.launcher.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.flow.launcher.R
import com.flow.launcher.core.common.QuickCalculator
import com.flow.launcher.core.common.VietnameseTextUtils
import com.flow.launcher.core.designsystem.FlowSpacing
import com.flow.launcher.core.designsystem.LocalFlowColors
import com.flow.launcher.core.platform.AppIconCache
import com.flow.launcher.domain.model.AppItem
import com.flow.launcher.feature.home.LauncherUiState
import com.flow.launcher.feature.home.components.AppRowItem

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    state: LauncherUiState,
    iconCache: AppIconCache,
    onQueryChange: (String) -> Unit,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    onOpenSettings: () -> Unit = {},
    onClearHistory: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LocalFlowColors.current.panelSurface)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FlowSpacing.sm, vertical = FlowSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(FlowSpacing.touchTargetMin)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.back)
                )
            }
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.search_apps_hint)) },
                singleLine = true,
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Outlined.Clear, contentDescription = "Clear")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        state.searchResults.firstOrNull()?.let { onAppClick(it) }
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = FlowSpacing.sm)
                    .focusRequester(focusRequester)
            )
        }

        if (state.searchQuery.isBlank() && state.settings.enableSearchHistory && state.searchHistory.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FlowSpacing.lg),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent searches",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onClearHistory) {
                    Text(stringResource(R.string.delete))
                }
            }
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FlowSpacing.lg),
                horizontalArrangement = Arrangement.spacedBy(FlowSpacing.sm)
            ) {
                state.searchHistory.take(8).forEach { item ->
                    AssistChip(
                        onClick = { onQueryChange(item) },
                        label = { Text(item) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(FlowSpacing.sm))
        }

        val calcResult = remember(state.searchQuery) {
            QuickCalculator.evaluate(state.searchQuery)
        }
        val matchesSettingsShortcut = remember(state.searchQuery) {
            val q = VietnameseTextUtils.normalize(state.searchQuery)
            q.length >= 2 && listOf(
                "settings", "cai dat", "theme", "giao dien", "ngon ngu", "language",
                "backup", "sao luu", "focus", "tap trung", "gesture", "cu chi", "widget", "icon"
            ).any { it.contains(q) || q.contains(it) }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = FlowSpacing.xxl)
        ) {
            // Universal Search: Instant Quick Calculator result
            if (calcResult != null) {
                item(key = "universal_calc") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.xs)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                            .padding(FlowSpacing.lg),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Calculate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(FlowSpacing.md))
                        Column {
                            Text(
                                text = state.searchQuery.trim(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "= $calcResult",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Universal Search: Quick Settings jump
            if (matchesSettingsShortcut) {
                item(key = "universal_settings") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.xs)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable(onClick = onOpenSettings)
                            .padding(horizontal = FlowSpacing.lg, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(FlowSpacing.md))
                        Text(
                            text = "${stringResource(R.string.settings)} · Flow Launcher",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            items(state.searchResults, key = { "search_${it.id}" }) { app ->
                AppRowItem(
                    app = app,
                    settings = state.settings,
                    iconCache = iconCache,
                    notifications = state.notificationsByPackage[app.packageName].orEmpty(),
                    onClick = { onAppClick(app) },
                    onLongClick = { onAppLongClick(app) },
                    onWallpaper = false
                )
            }
        }
    }
}
