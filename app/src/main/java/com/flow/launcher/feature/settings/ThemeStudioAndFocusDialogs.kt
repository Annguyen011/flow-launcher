package com.flow.launcher.feature.settings

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.flow.launcher.core.designsystem.FlowSpacing
import com.flow.launcher.core.designsystem.previewSpec
import com.flow.launcher.core.preferences.CustomThemeConfig
import com.flow.launcher.core.preferences.FlowThemePreset
import com.flow.launcher.core.preferences.FocusProfileConfig
import com.flow.launcher.core.preferences.FocusProfileMode
import com.flow.launcher.core.preferences.SmartIconStyle
import com.flow.launcher.core.preferences.defaultFocusProfiles
import com.flow.launcher.domain.model.AppItem
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object ThemeStudioCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(config: CustomThemeConfig): String = json.encodeToString(config.sanitized())

    fun decode(raw: String): Result<CustomThemeConfig> = runCatching {
        require(raw.length <= 64 * 1024) { "Theme config file is too large" }
        val parsed = json.decodeFromString<CustomThemeConfig>(raw)
        require(parsed.schemaVersion in 1..2) { "Unsupported theme schema version" }
        parsed.sanitized()
    }
}

@Composable
fun ThemeStudioDialog(
    initialConfig: CustomThemeConfig,
    isVi: Boolean,
    onApply: (CustomThemeConfig) -> Unit,
    onExportThemeFile: (CustomThemeConfig) -> Unit,
    onImportThemeFile: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var draft by remember(initialConfig) { mutableStateOf(initialConfig) }
    fun t(vi: String, en: String) = if (isVi) vi else en

    val bgSwatches = listOf(0xFF000000L, 0xFF0A0C10L, 0xFF111322L, 0xFF0B1612L, 0xFF161B24L, 0xFFFAFAFC, 0xFFF5EFE6)
    val surfaceSwatches = listOf(0xFF121214L, 0xFF151922L, 0xFF1D2036L, 0xFF162922L, 0xFF222A38L, 0xFFECEFF4, 0xFFE9DFD0)
    val accentSwatches = listOf(0xFF90CAF9L, 0xFF9D7CD8L, 0xFF6EE7B7L, 0xFFFFB74DL, 0xFFF48FB1L, 0xFF2DD4BFL, 0xFF2563EBL)
    val textSwatches = listOf(0xFFFFFFFFL, 0xFFF8FAFCL, 0xFFECEFF4L, 0xFF0F172AL, 0xFF1F1A14L)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .padding(FlowSpacing.lg)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(FlowSpacing.md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Theme Studio", style = MaterialTheme.typography.titleLarge)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = t("Đóng", "Close"))
                    }
                }

                // Live Interactive Mini-Phone Preview
                val previewBg = Color(draft.backgroundHex)
                val previewSurface = Color(draft.surfaceHex)
                val previewAccent = Color(draft.accentHex)
                val previewText = Color(draft.textHex)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(previewBg)
                        .border(1.dp, previewAccent.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                        .padding(FlowSpacing.lg)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "09:41",
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Light),
                            color = previewText
                        )
                        Text(
                            text = "${draft.name} · ${draft.iconStyle.name}",
                            style = MaterialTheme.typography.labelMedium,
                            color = previewAccent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        listOf("Notion", "ChatGPT", "Calendar").forEach { appName ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(previewSurface.copy(alpha = 0.78f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            when (draft.iconStyle) {
                                                SmartIconStyle.OUTLINE -> Color.Transparent
                                                SmartIconStyle.MONOCHROME -> previewText.copy(alpha = 0.16f)
                                                SmartIconStyle.MATERIAL_YOU -> previewAccent.copy(alpha = 0.30f)
                                                SmartIconStyle.GLASS -> previewSurface.copy(alpha = 0.9f)
                                            }
                                        )
                                        .border(
                                            1.dp,
                                            if (draft.iconStyle == SmartIconStyle.OUTLINE) previewAccent else previewText.copy(alpha = 0.25f),
                                            RoundedCornerShape(6.dp)
                                        )
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(appName, style = MaterialTheme.typography.bodyMedium, color = previewText)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { draft = draft.copy(name = it.take(40)) },
                    label = { Text(t("Tên Theme", "Theme Name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(t("Chế độ nền sáng (Light Theme)", "Light Theme Mode"), style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = draft.isLight,
                        onCheckedChange = { light ->
                            draft = draft.copy(
                                isLight = light,
                                backgroundHex = if (light) 0xFFFAFAFC else 0xFF0A0C10,
                                surfaceHex = if (light) 0xFFECEFF4 else 0xFF151922,
                                textHex = if (light) 0xFF0F172A else 0xFFF8FAFC
                            )
                        }
                    )
                }

                SwatchRow(t("Màu nền (Background)", "Background"), bgSwatches, draft.backgroundHex) {
                    draft = draft.copy(backgroundHex = it)
                }
                SwatchRow(t("Màu thẻ (Surface)", "Surface"), surfaceSwatches, draft.surfaceHex) {
                    draft = draft.copy(surfaceHex = it)
                }
                SwatchRow(t("Màu nhấn (Accent)", "Accent"), accentSwatches, draft.accentHex) {
                    draft = draft.copy(accentHex = it)
                }
                SwatchRow(t("Màu chữ (Text)", "Text"), textSwatches, draft.textHex) {
                    draft = draft.copy(textHex = it)
                }

                Text(t("Phong cách Smart Icon", "Smart Icon Style"), style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SmartIconStyle.entries.forEach { style ->
                        FilterChip(
                            selected = draft.iconStyle == style,
                            onClick = { draft = draft.copy(iconStyle = style) },
                            label = { Text(style.name.replace('_', ' ')) }
                        )
                    }
                }

                // Export, Import, Share row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onExportThemeFile(draft) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(t("Xuất", "Export"), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onImportThemeFile,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(t("Nhập", "Import"), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val payload = ThemeStudioCodec.encode(draft)
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Flow Launcher Theme: ${draft.name}")
                                putExtra(Intent.EXTRA_TEXT, payload)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(sendIntent, t("Chia sẻ Theme", "Share Theme")))
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(t("Chia sẻ", "Share"), maxLines = 1)
                    }
                }

                Button(
                    onClick = {
                        onApply(draft.sanitized())
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(t("Áp dụng Theme này", "Apply Custom Theme"))
                }
            }
        }
    }
}

@Composable
private fun SwatchRow(
    label: String,
    swatches: List<Long>,
    selected: Long,
    onSelect: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            swatches.forEach { hex ->
                val isSelected = selected == hex
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable { onSelect(hex) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = if (hex == 0xFFFAFAFC || hex == 0xFFF5EFE6 || hex == 0xFFECEFF4 || hex == 0xFFE9DFD0 || hex == 0xFFFFFFFFL) Color.Black else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FocusProfileEditorDialog(
    initialProfiles: Map<FocusProfileMode, FocusProfileConfig>,
    allApps: List<AppItem>,
    isVi: Boolean,
    onSave: (FocusProfileMode, FocusProfileConfig) -> Unit,
    onDismiss: () -> Unit
) {
    fun t(vi: String, en: String) = if (isVi) vi else en
    val editableModes = listOf(
        FocusProfileMode.STUDY,
        FocusProfileMode.WORK,
        FocusProfileMode.LEISURE,
        FocusProfileMode.SLEEP
    )
    var selectedMode by remember { mutableStateOf(FocusProfileMode.STUDY) }
    var draftConfig by remember(selectedMode, initialProfiles) {
        mutableStateOf(
            initialProfiles[selectedMode]
                ?: defaultFocusProfiles()[selectedMode]
                ?: FocusProfileConfig()
        )
    }

    val presetChoices = listOf(
        FlowThemePreset.LUCIAN_LAB,
        FlowThemePreset.NORDIC,
        FlowThemePreset.TOKYO_NIGHT,
        FlowThemePreset.PURE_BLACK,
        FlowThemePreset.SNOW_WHITE
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(FlowSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(FlowSpacing.md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = t("Tùy chỉnh Hồ sơ Tập trung", "Focus Profile Studio"),
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = t("Đóng", "Close"))
                    }
                }

                // Mode tabs: Study / Work / Leisure / Sleep
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    editableModes.forEach { mode ->
                        val label = when (mode) {
                            FocusProfileMode.STUDY -> t("Học tập", "Study")
                            FocusProfileMode.WORK -> t("Làm việc", "Work")
                            FocusProfileMode.LEISURE -> t("Giải trí", "Leisure")
                            FocusProfileMode.SLEEP -> t("Ngủ", "Sleep")
                            else -> ""
                        }
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            label = { Text(label) }
                        )
                    }
                }

                // Dedicated Theme picker for this mode
                Text(t("Theme riêng cho chế độ này", "Dedicated Theme"), style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presetChoices.forEach { preset ->
                        FilterChip(
                            selected = draftConfig.themePreset == preset,
                            onClick = { draftConfig = draftConfig.copy(themePreset = preset) },
                            label = { Text(preset.previewSpec().name) }
                        )
                    }
                }

                // Dedicated Widgets for this mode
                Text(t("Widget hiển thị trong chế độ này", "Widgets in this Mode"), style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = draftConfig.showClock,
                        onClick = { draftConfig = draftConfig.copy(showClock = !draftConfig.showClock) },
                        label = { Text(t("Đồng hồ", "Clock")) }
                    )
                    FilterChip(
                        selected = draftConfig.showCalendarWidget,
                        onClick = { draftConfig = draftConfig.copy(showCalendarWidget = !draftConfig.showCalendarWidget) },
                        label = { Text(t("Lịch", "Calendar")) }
                    )
                    FilterChip(
                        selected = draftConfig.showWeatherWidget,
                        onClick = { draftConfig = draftConfig.copy(showWeatherWidget = !draftConfig.showWeatherWidget) },
                        label = { Text(t("Thời tiết", "Weather")) }
                    )
                    FilterChip(
                        selected = draftConfig.showMusicWidget,
                        onClick = { draftConfig = draftConfig.copy(showMusicWidget = !draftConfig.showMusicWidget) },
                        label = { Text(t("Nhạc", "Music")) }
                    )
                }

                // Dedicated App List for this mode
                Text(
                    text = t(
                        "Ứng dụng ưu tiên (${draftConfig.appKeys.size} đã chọn)",
                        "Dedicated Apps (${draftConfig.appKeys.size} selected)"
                    ),
                    style = MaterialTheme.typography.labelMedium
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 220.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    items(allApps, key = { "fp_${it.id}" }) { app ->
                        val checked = app.id in draftConfig.appKeys
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val updated = if (checked) draftConfig.appKeys - app.id else draftConfig.appKeys + app.id
                                    draftConfig = draftConfig.copy(appKeys = updated)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    val updated = if (checked) draftConfig.appKeys - app.id else draftConfig.appKeys + app.id
                                    draftConfig = draftConfig.copy(appKeys = updated)
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = app.displayLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(t("Hủy", "Cancel"))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSave(selectedMode, draftConfig)
                            onDismiss()
                        }
                    ) {
                        Text(t("Lưu hồ sơ", "Save Profile"))
                    }
                }
            }
        }
    }
}
