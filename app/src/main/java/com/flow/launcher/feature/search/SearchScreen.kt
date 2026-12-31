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
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.flow.launcher.R
import com.flow.launcher.core.common.ContactSearchResult
import com.flow.launcher.core.common.QuickCalculator
import com.flow.launcher.core.common.UniversalSearchProviders
import com.flow.launcher.core.common.VietnameseTextUtils
import com.flow.launcher.core.designsystem.FlowSpacing
import com.flow.launcher.core.designsystem.LocalFlowColors
import com.flow.launcher.core.platform.AppIconCache
import com.flow.launcher.domain.model.AppItem
import com.flow.launcher.domain.model.AppShortcutItem
import com.flow.launcher.feature.home.LauncherUiState
import com.flow.launcher.feature.home.components.AppRowItem
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    state: LauncherUiState,
    iconCache: AppIconCache,
    onQueryChange: (String) -> Unit,
    onAppClick: (AppItem) -> Unit,
    onAppLongClick: (AppItem) -> Unit,
    onShortcutClick: (AppShortcutItem) -> Unit = {},
    onLoadShortcuts: suspend (String, List<AppItem>) -> List<AppShortcutItem> = { _, _ -> emptyList() },
    onRequestContactsPermission: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onClearHistory: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isVi = LocalConfiguration.current.locales[0]?.language == "vi"
    val focusRequester = remember { FocusRequester() }
    val hasContactsPerm = UniversalSearchProviders.hasContactsPermission(context)

    var contacts by remember { mutableStateOf<List<ContactSearchResult>>(emptyList()) }
    var matchedShortcuts by remember { mutableStateOf<List<AppShortcutItem>>(emptyList()) }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(state.searchQuery, hasContactsPerm, state.searchResults) {
        val q = state.searchQuery.trim()
        if (q.length < 2) {
            contacts = emptyList()
            matchedShortcuts = emptyList()
            return@LaunchedEffect
        }
        delay(90)
        contacts = if (hasContactsPerm) {
            UniversalSearchProviders.searchContacts(context, q, limit = 5)
        } else {
            emptyList()
        }
        val shortcutCandidates = (state.searchResults.take(4) + state.favoriteApps.take(4)).distinctBy { it.id }
        matchedShortcuts = onLoadShortcuts(q, shortcutCandidates)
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
                placeholder = {
                    Text(
                        if (isVi) "Tìm ứng dụng, danh bạ, cài đặt, tính toán..."
                        else "Search apps, contacts, settings, math..."
                    )
                },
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
                    text = if (isVi) "Tìm kiếm gần đây" else "Recent searches",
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

        // Opt-in Contacts Search prompt (never requested at startup)
        if (!hasContactsPerm && state.searchQuery.length >= 2) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FlowSpacing.lg, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = onRequestContactsPermission,
                    label = {
                        Text(if (isVi) "Bật tìm danh bạ (tùy chọn)" else "Enable Contacts search (optional)")
                    },
                    leadingIcon = {
                        Icon(Icons.Outlined.Contacts, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                )
            }
        }

        val calcResult = remember(state.searchQuery) {
            QuickCalculator.evaluate(state.searchQuery)
        }
        val systemSettingsMatches = remember(state.searchQuery) {
            UniversalSearchProviders.searchSystemSettings(state.searchQuery, limit = 4)
        }
        val matchesFlowSettings = remember(state.searchQuery) {
            val q = VietnameseTextUtils.normalize(state.searchQuery)
            q.length >= 2 && listOf(
                "settings", "cai dat", "theme", "giao dien", "ngon ngu", "language",
                "backup", "sao luu", "focus", "tap trung", "gesture", "cu chi", "widget", "icon"
            ).any { it.contains(q) || q.contains(it) }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(bottom = FlowSpacing.xxl)
        ) {
            // 1. Universal Search: Quick Calculator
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

            // 2. Universal Search: Contacts (when READ_CONTACTS granted)
            if (contacts.isNotEmpty()) {
                item(key = "contacts_header") {
                    Text(
                        text = if (isVi) "DANH BẠ" else "CONTACTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = FlowSpacing.lg, vertical = 6.dp)
                    )
                }
                items(contacts, key = { "contact_${it.id}_${it.phoneNumber}" }) { contact ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = FlowSpacing.lg, vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { UniversalSearchProviders.dialContact(context, contact.phoneNumber) }
                            .padding(horizontal = FlowSpacing.md, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(FlowSpacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = contact.displayName,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = contact.phoneNumber,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { UniversalSearchProviders.dialContact(context, contact.phoneNumber) }) {
                            Icon(Icons.Outlined.Call, contentDescription = "Call", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { UniversalSearchProviders.smsContact(context, contact.phoneNumber) }) {
                            Icon(Icons.AutoMirrored.Outlined.Message, contentDescription = "SMS", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // 3. Universal Search: App Shortcuts
            if (matchedShortcuts.isNotEmpty()) {
                item(key = "shortcuts_header") {
                    Text(
                        text = if (isVi) "LỐI TẮT ỨNG DỤNG" else "APP SHORTCUTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = FlowSpacing.lg, vertical = 6.dp)
                    )
                }
                items(matchedShortcuts, key = { "sc_${it.packageName}_${it.id}" }) { sc ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = FlowSpacing.lg, vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { onShortcutClick(sc) }
                            .padding(horizontal = FlowSpacing.md, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(FlowSpacing.md))
                        Column {
                            Text(text = sc.shortLabel, style = MaterialTheme.typography.bodyLarge)
                            if (sc.longLabel.isNotBlank() && sc.longLabel != sc.shortLabel) {
                                Text(
                                    text = sc.longLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 4. Universal Search: System Settings & Flow Settings
            if (systemSettingsMatches.isNotEmpty() || matchesFlowSettings) {
                item(key = "sys_settings_header") {
                    Text(
                        text = if (isVi) "CÀI ĐẶT HỆ THỐNG" else "SYSTEM SETTINGS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = FlowSpacing.lg, vertical = 6.dp)
                    )
                }
                items(systemSettingsMatches, key = { "sys_${it.id}" }) { sys ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = FlowSpacing.lg, vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { UniversalSearchProviders.openSystemSetting(context, sys) }
                            .padding(horizontal = FlowSpacing.lg, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(FlowSpacing.md))
                        Text(
                            text = if (isVi) sys.titleVi else sys.titleEn,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (matchesFlowSettings) {
                    item(key = "universal_settings") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = FlowSpacing.lg, vertical = 4.dp)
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
            }

            // 5. Universal Search: Installed Apps (Focus-Mode filtered)
            items(state.searchResults, key = { "search_${it.id}" }) { app ->
                AppRowItem(
                    app = app,
                    settings = state.settings,
                    iconCache = iconCache,
                    notifications = state.notificationsByPackage[app.packageName].orEmpty(),
                    onClick = { onAppClick(app) },
                    onLongClick = { onAppLongClick(app) }
                )
            }
        }
    }
}
