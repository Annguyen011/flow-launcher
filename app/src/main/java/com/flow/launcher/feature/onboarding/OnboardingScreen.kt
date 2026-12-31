package com.flow.launcher.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.flow.launcher.core.designsystem.CURATED_THEMES
import com.flow.launcher.core.designsystem.ThemePreviewCard
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.flow.launcher.R
import com.flow.launcher.core.designsystem.FlowSpacing
import com.flow.launcher.core.preferences.AppLanguageOption
import com.flow.launcher.core.preferences.FlowThemePreset
import com.flow.launcher.core.preferences.HandednessOption
import com.flow.launcher.domain.model.AppItem
import com.flow.launcher.feature.home.LauncherUiState

@Composable
fun OnboardingScreen(
    state: LauncherUiState,
    onSelectLanguage: (AppLanguageOption) -> Unit,
    onSelectTheme: (FlowThemePreset) -> Unit,
    onToggleFavorite: (AppItem) -> Unit,
    onSelectHandedness: (HandednessOption) -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 7
    val isVi = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]?.language == "vi"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(FlowSpacing.xl)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${step + 1} / $totalSteps",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(onClick = onComplete) {
                Text(stringResource(R.string.skip))
            }
        }

        Spacer(modifier = Modifier.height(FlowSpacing.md))

        Column(modifier = Modifier.weight(1f)) {
            when (step) {
                0 -> {
                    Text(stringResource(R.string.onboarding_welcome), style = MaterialTheme.typography.headlineMedium)
                    Spacer(modifier = Modifier.height(FlowSpacing.sm))
                    Text(stringResource(R.string.onboarding_subtitle), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(FlowSpacing.xl))
                    Text(stringResource(R.string.onboarding_language), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(FlowSpacing.md))
                    AppLanguageOption.entries.forEach { lang ->
                        val label = when (lang) {
                            AppLanguageOption.SYSTEM -> if (isVi) "Theo hệ thống" else "System Default"
                            AppLanguageOption.VIETNAMESE -> "Tiếng Việt"
                            AppLanguageOption.ENGLISH -> "English"
                        }
                        FilterChip(
                            selected = state.settings.language == lang,
                            onClick = { onSelectLanguage(lang) },
                            label = { Text(label) },
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }

                1 -> {
                    Text(stringResource(R.string.onboarding_theme), style = MaterialTheme.typography.headlineMedium)
                    Spacer(modifier = Modifier.height(FlowSpacing.lg))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(FlowSpacing.md)
                    ) {
                        items(CURATED_THEMES, key = { it.name }) { preset ->
                            ThemePreviewCard(
                                preset = preset,
                                iconShape = state.settings.iconShape,
                                selected = state.settings.themePreset == preset,
                                onClick = { onSelectTheme(preset) }
                            )
                        }
                    }
                }

                2 -> {
                    Text(stringResource(R.string.onboarding_favorites), style = MaterialTheme.typography.headlineMedium)
                    Spacer(modifier = Modifier.height(FlowSpacing.sm))
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(state.allApps.take(40), key = { it.id }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleFavorite(app) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = app.isFavorite,
                                    onCheckedChange = { onToggleFavorite(app) }
                                )
                                Text(app.displayLabel, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }

                3 -> {
                    Text(stringResource(R.string.onboarding_handedness), style = MaterialTheme.typography.headlineMedium)
                    Spacer(modifier = Modifier.height(FlowSpacing.lg))
                    HandednessOption.entries.forEach { opt ->
                        val label = if (opt == HandednessOption.RIGHT) {
                            if (isVi) "Thuận tay phải (Thanh chữ A–Z bên phải)" else "Right-handed (Alphabet on Right)"
                        } else {
                            if (isVi) "Thuận tay trái (Thanh chữ A–Z bên trái)" else "Left-handed (Alphabet on Left)"
                        }
                        FilterChip(
                            selected = state.settings.handedness == opt,
                            onClick = { onSelectHandedness(opt) },
                            label = { Text(label) },
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                }

                4 -> {
                    Text(stringResource(R.string.onboarding_gestures), style = MaterialTheme.typography.headlineMedium)
                    Spacer(modifier = Modifier.height(FlowSpacing.lg))
                    val guides = if (isVi) listOf(
                        "Kéo thanh chữ A–Z" to "Nhảy tức thì tới mọi ứng dụng",
                        "Chạm thanh bên trái" to "Mở thẻ ứng dụng đang chạy dạng xếp lớp",
                        "Vuốt lên" to "Mở nhanh danh sách ứng dụng gần đây",
                        "Vuốt xuống" to "Kéo bảng thông báo hệ thống",
                        "Chạm đúp" to "Khóa màn hình (tùy chọn Trợ năng)",
                        "Nhấn giữ ứng dụng" to "Yêu thích, Lối tắt, Thư mục, Ẩn app"
                    ) else listOf(
                        "Drag edge A–Z" to "Jump straight to any app",
                        "Tap left Recents rail" to "Open layered recent apps deck",
                        "Swipe Up" to "Open Recent Apps Deck",
                        "Swipe Down" to "Expand Notifications",
                        "Double Tap" to "Lock Screen (optional Accessibility)",
                        "Long Press App" to "Favorites, Shortcuts, Folders, Hide"
                    )
                    guides.forEach { (gesture, desc) ->
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Text(gesture, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                5 -> {
                    Text(stringResource(R.string.onboarding_default), style = MaterialTheme.typography.headlineMedium)
                    Spacer(modifier = Modifier.height(FlowSpacing.md))
                    Text(
                        text = if (state.isDefaultLauncher) {
                            stringResource(R.string.default_launcher_active)
                        } else if (isVi) {
                            "Chọn Flow Launcher làm ứng dụng Màn hình chính để bấm nút Home luôn quay về đây mượt mà."
                        } else {
                            "Choose Flow Launcher as your Home app so pressing Home returns here seamlessly."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(FlowSpacing.lg))
                    Button(onClick = onRequestDefaultLauncher) {
                        Text(stringResource(R.string.set_default_launcher))
                    }
                }

                6 -> {
                    Text(stringResource(R.string.onboarding_permissions), style = MaterialTheme.typography.headlineMedium)
                    Spacer(modifier = Modifier.height(FlowSpacing.sm))
                    Text(
                        text = "All permissions are optional. Flow Launcher works offline without them.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(FlowSpacing.lg))
                    OutlinedButton(onClick = onOpenNotificationAccess, modifier = Modifier.fillMaxWidth()) {
                        Text("Notification Access (Badges, Replies, Music)")
                    }
                    Spacer(modifier = Modifier.height(FlowSpacing.sm))
                    OutlinedButton(onClick = onRequestCalendarPermission, modifier = Modifier.fillMaxWidth()) {
                        Text("Calendar Permission (Upcoming Events)")
                    }
                    Spacer(modifier = Modifier.height(FlowSpacing.sm))
                    OutlinedButton(onClick = onOpenUsageAccess, modifier = Modifier.fillMaxWidth()) {
                        Text("Usage Access (Digital Wellbeing Stats)")
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (step > 0) {
                OutlinedButton(onClick = { step-- }) {
                    Text(stringResource(R.string.back))
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            Button(
                onClick = {
                    if (step < totalSteps - 1) step++ else onComplete()
                }
            ) {
                Text(if (step < totalSteps - 1) stringResource(R.string.next) else stringResource(R.string.get_started))
            }
        }
    }
}
