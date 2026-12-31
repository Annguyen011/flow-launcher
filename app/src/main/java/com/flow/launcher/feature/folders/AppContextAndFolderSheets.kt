package com.flow.launcher.feature.folders

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.automirrored.outlined.Shortcut
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.flow.launcher.R
import com.flow.launcher.core.designsystem.FlowSpacing
import com.flow.launcher.core.platform.AppIconCache
import com.flow.launcher.core.preferences.LauncherSettings
import com.flow.launcher.domain.model.AppItem
import com.flow.launcher.domain.model.AppShortcutItem
import com.flow.launcher.domain.model.FolderModel
import com.flow.launcher.domain.model.LauncherNotification
import com.flow.launcher.feature.home.LauncherUiState
import com.flow.launcher.feature.home.components.AppRowItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContextMenuSheet(
    app: AppItem,
    shortcuts: List<AppShortcutItem>,
    notifications: List<LauncherNotification>,
    folders: List<FolderModel>,
    hideSensitive: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRename: (String?) -> Unit,
    onHide: () -> Unit,
    onToggleDistracting: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onAddToFolder: (Long) -> Unit,
    onCreateFolderWithApp: (String) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onOpenNotification: (LauncherNotification) -> Unit,
    onDismissNotification: (LauncherNotification) -> Unit,
    onReplyNotification: (LauncherNotification, String) -> Unit
) {
    var showRenameDialog by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = FlowSpacing.xl)
        ) {
            item {
                Text(
                    text = app.displayLabel,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.sm)
                )
            }

            // Notifications for this app (with direct reply!)
            if (notifications.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.menu_notifications),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.xs)
                    )
                }
                items(notifications.take(3), key = { it.key }) { notif ->
                    var replyText by remember(notif.key) { mutableStateOf("") }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenNotification(notif) }
                            .padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.xs)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                val title = if (hideSensitive && notif.isSensitive) "Protected notification" else notif.title
                                val text = if (hideSensitive && notif.isSensitive) "Tap to open" else notif.text
                                if (title.isNotBlank()) {
                                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (text.isNotBlank()) {
                                    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (notif.isClearable) {
                                IconButton(onClick = { onDismissNotification(notif) }) {
                                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.dismiss))
                                }
                            }
                        }
                        if (notif.canDirectReply && !(hideSensitive && notif.isSensitive)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                            ) {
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
                item { HorizontalDivider(modifier = Modifier.padding(vertical = FlowSpacing.sm)) }
            }

            // App Shortcuts
            if (shortcuts.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.menu_shortcuts),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.xs)
                    )
                }
                items(shortcuts, key = { it.id }) { shortcut ->
                    MenuActionRow(
                        icon = Icons.AutoMirrored.Outlined.Shortcut,
                        label = shortcut.shortLabel,
                        onClick = { onLaunchShortcut(shortcut) }
                    )
                }
                item { HorizontalDivider(modifier = Modifier.padding(vertical = FlowSpacing.sm)) }
            }

            // Core Actions
            item {
                MenuActionRow(Icons.AutoMirrored.Outlined.OpenInNew, stringResource(R.string.menu_open), onOpen)
                MenuActionRow(
                    icon = if (app.isFavorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                    label = stringResource(if (app.isFavorite) R.string.menu_remove_favorite else R.string.menu_add_favorite),
                    onClick = {
                        onToggleFavorite()
                        onDismiss()
                    }
                )
                MenuActionRow(Icons.Outlined.Edit, stringResource(R.string.menu_rename)) {
                    showRenameDialog = true
                }
                MenuActionRow(Icons.Outlined.CreateNewFolder, stringResource(R.string.menu_add_to_folder)) {
                    showFolderDialog = true
                }
                MenuActionRow(
                    icon = Icons.Outlined.DoNotDisturbOn,
                    label = stringResource(if (app.isDistracting) R.string.menu_focus_allow else R.string.menu_focus_distracting),
                    onClick = {
                        onToggleDistracting()
                        onDismiss()
                    }
                )
                MenuActionRow(Icons.Outlined.VisibilityOff, stringResource(R.string.menu_hide_app), onHide)
                MenuActionRow(Icons.Outlined.Info, stringResource(R.string.menu_app_info), onAppInfo)
                MenuActionRow(Icons.Outlined.Delete, stringResource(R.string.menu_uninstall), onUninstall)
            }
        }
    }

    if (showRenameDialog) {
        var name by remember { mutableStateOf(app.displayLabel) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(stringResource(R.string.menu_rename)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(stringResource(R.string.rename_app_hint)) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRename(name)
                    showRenameDialog = false
                    onDismiss()
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    onRename(null)
                    showRenameDialog = false
                    onDismiss()
                }) { Text(stringResource(R.string.reset)) }
            }
        )
    }

    if (showFolderDialog) {
        var newFolderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showFolderDialog = false },
            title = { Text(stringResource(R.string.menu_add_to_folder)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(FlowSpacing.sm)) {
                    folders.forEach { folder ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAddToFolder(folder.id)
                                    showFolderDialog = false
                                    onDismiss()
                                }
                                .padding(vertical = FlowSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Folder, contentDescription = null)
                            Spacer(modifier = Modifier.width(FlowSpacing.sm))
                            Text(folder.name, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        placeholder = { Text(stringResource(R.string.folder_name_hint)) },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newFolderName.isNotBlank()) {
                            onCreateFolderWithApp(newFolderName.trim())
                            showFolderDialog = false
                            onDismiss()
                        }
                    }
                ) { Text(stringResource(R.string.create_folder)) }
            },
            dismissButton = {
                TextButton(onClick = { showFolderDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderPopupSheet(
    folder: FolderModel,
    allApps: List<AppItem>,
    settings: LauncherSettings,
    iconCache: AppIconCache,
    notificationsByPkg: Map<String, List<LauncherNotification>>,
    onDismiss: () -> Unit,
    onAppClick: (AppItem) -> Unit,
    onRemoveApp: (String) -> Unit,
    onDeleteFolder: () -> Unit
) {
    val appMap = remember(allApps) { allApps.associateBy { it.id } }
    val folderApps = remember(folder.appKeys, appMap) {
        folder.appKeys.mapNotNull { appMap[it] }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = FlowSpacing.xl)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(folder.name, style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDeleteFolder) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.delete))
                }
            }
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                items(folderApps, key = { it.id }) { app ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppRowItem(
                            app = app,
                            settings = settings,
                            iconCache = iconCache,
                            notifications = notificationsByPkg[app.packageName].orEmpty(),
                            onClick = { onAppClick(app) },
                            onLongClick = { onRemoveApp(app.id) },
                            onWallpaper = false,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onRemoveApp(app.id) }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Remove")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickPanelSheet(
    state: LauncherUiState,
    onDismiss: () -> Unit,
    onToggleFocusMode: () -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onOpenSettings: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onOpenFolder: (FolderModel) -> Unit,
    onOpenNotification: (LauncherNotification) -> Unit
) {
    var showNewFolder by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FlowSpacing.lg)
                .padding(bottom = FlowSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(FlowSpacing.sm)
        ) {
            item {
                Text(stringResource(R.string.quick_access), style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(FlowSpacing.xs))
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.DoNotDisturbOn, contentDescription = null)
                        Spacer(modifier = Modifier.width(FlowSpacing.md))
                        Text(stringResource(R.string.focus_mode_active), style = MaterialTheme.typography.bodyLarge)
                    }
                    Switch(checked = state.settings.focusModeEnabled, onCheckedChange = { onToggleFocusMode() })
                }
            }

            item {
                MenuActionRow(Icons.Outlined.Widgets, stringResource(R.string.add_widget)) {
                    onDismiss()
                    onOpenWidgetPicker()
                }
                MenuActionRow(Icons.Outlined.CreateNewFolder, stringResource(R.string.create_folder)) {
                    showNewFolder = true
                }
                MenuActionRow(Icons.Outlined.Settings, stringResource(R.string.settings)) {
                    onDismiss()
                    onOpenSettings()
                }
            }

            if (state.folders.isNotEmpty()) {
                item {
                    HorizontalDivider()
                    Text(
                        text = "Folders",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = FlowSpacing.sm)
                    )
                }
                items(state.folders, key = { it.id }) { folder ->
                    MenuActionRow(Icons.Outlined.Folder, "${folder.name} (${folder.appKeys.size})") {
                        onDismiss()
                        onOpenFolder(folder)
                    }
                }
            }

            val allNotifs = state.notificationsByPackage.values.flatten().take(5)
            if (allNotifs.isNotEmpty()) {
                item {
                    HorizontalDivider()
                    Text(
                        text = stringResource(R.string.menu_notifications),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = FlowSpacing.sm)
                    )
                }
                items(allNotifs, key = { it.key }) { n ->
                    val label = if (state.settings.hideSensitiveNotificationContent && n.isSensitive) {
                        "Protected notification"
                    } else {
                        listOf(n.title, n.text).filter { it.isNotBlank() }.joinToString(" — ")
                    }
                    MenuActionRow(Icons.Outlined.Notifications, label.ifBlank { n.packageName }) {
                        onOpenNotification(n)
                        onDismiss()
                    }
                }
            }
        }
    }

    if (showNewFolder) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolder = false },
            title = { Text(stringResource(R.string.create_folder)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(stringResource(R.string.folder_name_hint)) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) onCreateFolder(name.trim())
                    showNewFolder = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolder = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetPickerSheet(
    providers: List<AppWidgetProviderInfo>,
    onSelect: (AppWidgetProviderInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FlowSpacing.lg)
                .padding(bottom = FlowSpacing.xl)
        ) {
            Text(stringResource(R.string.add_widget), style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(FlowSpacing.sm))
            LazyColumn(modifier = Modifier.heightIn(max = 460.dp)) {
                items(providers, key = { it.provider.flattenToShortString() }) { info ->
                    val label = remember(info) { info.loadLabel(context.packageManager) }
                    MenuActionRow(
                        icon = Icons.Outlined.Add,
                        label = "$label (${info.provider.packageName})",
                        onClick = { onSelect(info) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = FlowSpacing.touchTargetMin)
            .clickable(onClick = onClick)
            .padding(horizontal = FlowSpacing.lg, vertical = FlowSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(FlowSpacing.md))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
