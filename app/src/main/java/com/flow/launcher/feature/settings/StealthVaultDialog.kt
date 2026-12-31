package com.flow.launcher.feature.settings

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
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.flow.launcher.core.common.VietnameseTextUtils
import com.flow.launcher.core.designsystem.FlowSpacing
import com.flow.launcher.domain.model.AppItem
import java.security.MessageDigest

object StealthVaultCrypto {
    private const val SALT = "flow.launcher.stealth.vault.v1:"

    fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((SALT + pin).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        if (pin.length !in 4..6 || storedHash.isBlank()) return false
        val computed = hashPin(pin).toByteArray(Charsets.UTF_8)
        val expected = storedHash.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(computed, expected)
    }
}

/**
 * Stealth Hidden Apps Vault:
 * - No visible entry on main Settings; unlocked only via 7 rapid taps on the Settings version footer.
 * - Protected by a salted SHA-256 numeric PIN (4-6 digits).
 * - Auto-locks immediately when the launcher goes to background (ON_PAUSE).
 */
@Composable
fun StealthVaultDialog(
    storedPinHash: String,
    autoDismissSystemNotifs: Boolean,
    allApps: List<AppItem>,
    isVi: Boolean,
    onSavePinHash: (String) -> Unit,
    onToggleAutoDismissSystemNotifs: (Boolean) -> Unit,
    onLaunchHiddenApp: (AppItem) -> Boolean,
    onOpenHiddenAppSettings: (AppItem) -> Unit = {},
    onOpenSystemRecents: () -> Unit = {},
    onToggleHideApp: (AppItem, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    fun t(vi: String, en: String) = if (isVi) vi else en

    // Auto-lock immediately if screen turns off or user switches apps
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                onDismiss()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var isUnlocked by remember { mutableStateOf(false) }
    var isSettingPin by remember(storedPinHash) { mutableStateOf(storedPinHash.isBlank()) }
    var firstPinDraft by remember { mutableStateOf<String?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Hidden Apps, 1 = Add/Hide Apps
    var searchQuery by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            if (!isUnlocked || isSettingPin) {
                // Disguised minimalist PIN Keypad (no obvious "Hidden Apps" title while locked!)
                Column(
                    modifier = Modifier.padding(FlowSpacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(FlowSpacing.md)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    isSettingPin && firstPinDraft == null -> t("Tạo mã PIN bí mật (4–6 số)", "Set Secret PIN (4–6 digits)")
                                    isSettingPin -> t("Nhập lại mã PIN", "Confirm Secret PIN")
                                    else -> t("Xác thực", "Verify")
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = t("Đóng", "Close"))
                        }
                    }

                    // PIN Dots
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = FlowSpacing.sm)
                    ) {
                        repeat(6) { idx ->
                            val filled = idx < pinInput.length
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (filled) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    )
                            )
                        }
                    }

                    pinError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    // Numeric Keypad (3x4)
                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("C", "0", "⌫")
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                row.forEach { key ->
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                            .clickable {
                                                pinError = null
                                                when (key) {
                                                    "C" -> pinInput = ""
                                                    "⌫" -> if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                                                    else -> if (pinInput.length < 6) pinInput += key
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (key == "⌫") {
                                            Icon(Icons.AutoMirrored.Outlined.Backspace, contentDescription = "Delete")
                                        } else {
                                            Text(
                                                text = key,
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (pinInput.length < 4) {
                                pinError = t("Nhập tối thiểu 4 chữ số", "Enter at least 4 digits")
                                return@Button
                            }
                            if (isSettingPin) {
                                if (firstPinDraft == null) {
                                    firstPinDraft = pinInput
                                    pinInput = ""
                                } else if (firstPinDraft == pinInput) {
                                    onSavePinHash(StealthVaultCrypto.hashPin(pinInput))
                                    pinInput = ""
                                    firstPinDraft = null
                                    isSettingPin = false
                                    isUnlocked = true
                                } else {
                                    pinError = t("Mã PIN không khớp, thử lại", "PINs do not match, try again")
                                    firstPinDraft = null
                                    pinInput = ""
                                }
                            } else {
                                if (StealthVaultCrypto.verifyPin(pinInput, storedPinHash)) {
                                    pinInput = ""
                                    isUnlocked = true
                                } else {
                                    pinInput = ""
                                    pinError = t("Sai mã xác thực", "Incorrect PIN")
                                }
                            }
                        },
                        enabled = pinInput.length >= 4,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (isSettingPin) t("Tiếp tục", "Continue") else t("Mở khóa", "Unlock")
                        )
                    }
                }
            } else {
                // UNLOCKED STEALTH VAULT
                val hiddenApps = remember(allApps) { allApps.filter { it.isHidden } }
                val filteredAll = remember(allApps, searchQuery) {
                    val q = VietnameseTextUtils.normalize(searchQuery).trim()
                    if (q.isEmpty()) allApps
                    else allApps.filter { VietnameseTextUtils.normalize(it.displayLabel).contains(q) }
                }

                Column(
                    modifier = Modifier.padding(FlowSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(FlowSpacing.md)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.VisibilityOff, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(t("Két Ứng Dụng Ẩn", "Stealth Vault"), style = MaterialTheme.typography.titleLarge)
                        }
                        Row {
                            IconButton(onClick = {
                                onDismiss()
                                onOpenSystemRecents()
                            }) {
                                Icon(Icons.Outlined.ViewCarousel, contentDescription = t("Mở đa nhiệm Android", "Android System Recents"))
                            }
                            IconButton(onClick = {
                                isSettingPin = true
                                firstPinDraft = null
                                pinInput = ""
                                pinError = null
                            }) {
                                Icon(Icons.Outlined.Key, contentDescription = t("Đổi PIN", "Change PIN"))
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Outlined.Lock, contentDescription = t("Khóa ngay", "Lock"))
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            label = { Text("${t("Đang ẩn", "Hidden")} (${hiddenApps.size})") }
                        )
                        FilterChip(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            label = { Text(t("Chọn app để ẩn", "Hide Apps")) }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t("Tự xóa thông báo hệ thống của app ẩn", "Auto-dismiss system notifications"),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = t(
                                    "Mặc định chỉ ẩn trong Flow. Bật tùy chọn này sẽ tự xóa thông báo khỏi thanh trạng thái Android (cần Quyền thông báo).",
                                    "By default only hidden in Flow. Enabling also clears notifications from Android's status bar."
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = autoDismissSystemNotifs,
                            onCheckedChange = onToggleAutoDismissSystemNotifs
                        )
                    }

                    Text(
                        text = t(
                            "Lưu ý: Ẩn trong Flow không ẩn ứng dụng khỏi hệ điều hành Android. Bấm biểu tượng Khiên để mở 'Buộc dừng trong cài đặt Android', hoặc mở Đa nhiệm Android ở góc trên.",
                            "Note: Hiding in Flow does not hide apps from Android OS. Tap Shield for 'Force Stop in Android Settings', or open Android Recents above."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (activeTab == 0) {
                        if (hiddenApps.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = t(
                                        "Chưa có ứng dụng nào trong két ẩn.\nChuyển sang tab 'Chọn app để ẩn' để thêm.",
                                        "No hidden apps yet.\nSwitch to 'Hide Apps' tab to add."
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 360.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(hiddenApps, key = { "vault_${it.id}" }) { app ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                            .clickable {
                                                if (onLaunchHiddenApp(app)) {
                                                    onDismiss()
                                                }
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = app.displayLabel,
                                            style = MaterialTheme.typography.bodyLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { onOpenHiddenAppSettings(app) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Shield,
                                                contentDescription = t("Buộc dừng trong cài đặt Android", "Force Stop in Android Settings"),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        TextButton(onClick = { onToggleHideApp(app, false) }) {
                                            Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(t("Hiện", "Unhide"))
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(t("Tìm ứng dụng...", "Filter apps...")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(filteredAll, key = { "pick_hide_${it.id}" }) { app ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (app.isHidden) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                        )
                                        .border(
                                            width = if (app.isHidden) 1.dp else 0.dp,
                                            color = if (app.isHidden) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onToggleHideApp(app, !app.isHidden) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = app.displayLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (app.isHidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = null,
                                        tint = if (app.isHidden) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
