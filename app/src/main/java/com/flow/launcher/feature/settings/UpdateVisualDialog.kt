package com.flow.launcher.feature.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.flow.launcher.BuildConfig
import com.flow.launcher.data.update.AppUpdateInfo
import com.flow.launcher.data.update.AppUpdateRepository
import com.flow.launcher.data.update.AppUpdateState
import com.flow.launcher.data.update.UpdateVisualKind
import com.flow.launcher.data.update.UpdateVisualSlide
import java.util.Locale

/**
 * Visual-first In-App Update Dialog:
 * Replaces walls of changelog text with swipeable visual preview cards (either real GitHub Release
 * preview images or bespoke vector UI mockup illustrations) + short 3–6 word headlines.
 */
@Composable
fun InAppUpdateDialog(
    state: AppUpdateState,
    appUpdateRepository: AppUpdateRepository,
    isVi: Boolean,
    onDownloadAndInstall: (AppUpdateInfo) -> Unit,
    onInstallApk: (AppUpdateInfo, String) -> Unit,
    onRetryCheck: () -> Unit,
    onDismiss: () -> Unit
) {
    when (state) {
        is AppUpdateState.UpdateAvailable -> {
            val info = state.info
            val slides = remember(info) {
                info.visualSlides.ifEmpty {
                    listOf(UpdateVisualSlide(if (isVi) "Bản cập nhật mới" else "New Update", UpdateVisualKind.AUTO_UPDATE))
                }
            }
            val pagerState = rememberPagerState(pageCount = { slides.size })
            val sizeMb = String.format(Locale.US, "%.1f MB", info.assetSizeBytes / (1024f * 1024f))

            Dialog(onDismissRequest = onDismiss) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(28.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Minimal version pill header (zero text clutter)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SystemUpdate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME} → v${info.versionName}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = sizeMb,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Swipeable Visual Showcase Carousel
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxWidth(),
                            pageSpacing = 10.dp
                        ) { page ->
                            val slide = slides[page]
                            VisualUpdateSlideCard(
                                slide = slide,
                                appUpdateRepository = appUpdateRepository
                            )
                        }

                        // Page indicator dots
                        if (slides.size > 1) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(slides.size) { i ->
                                    val active = i == pagerState.currentPage
                                    Box(
                                        modifier = Modifier
                                            .height(6.dp)
                                            .width(if (active) 18.dp else 6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (active) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                            )
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Clean action buttons
                        Button(
                            onClick = { onDownloadAndInstall(info) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isVi) "Cập nhật ngay" else "Update Now",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                        TextButton(onClick = onDismiss) {
                            Text(
                                text = if (isVi) "Để sau" else "Later",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        is AppUpdateState.Downloading -> {
            val dlMb = String.format(Locale.US, "%.1f", state.downloadedBytes / (1024f * 1024f))
            val totalMb = if (state.totalBytes > 0L) String.format(Locale.US, "%.1f", state.totalBytes / (1024f * 1024f)) else "?"
            Dialog(onDismissRequest = {}) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDownload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "v${state.info.versionName} · ${state.progressPercent}%",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        LinearProgressIndicator(
                            progress = { (state.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                        Text(
                            text = "$dlMb / $totalMb MB",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = onDismiss) {
                            Text(if (isVi) "Hủy" else "Cancel")
                        }
                    }
                }
            }
        }

        is AppUpdateState.ReadyToInstall -> {
            Dialog(onDismissRequest = onDismiss) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (state.signatureMatchesCurrent) Icons.Outlined.VerifiedUser else Icons.Outlined.SystemUpdate,
                            contentDescription = null,
                            tint = if (state.signatureMatchesCurrent) Color(0xFF4CAF50) else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = if (isVi) "Sẵn sàng cài v${state.info.versionName}" else "Ready: v${state.info.versionName}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        if (!state.signatureMatchesCurrent) {
                            Text(
                                text = if (isVi) "Khác chữ ký bản cũ — cần gỡ bản cũ trước" else "Different signature — uninstall old version first",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                        }
                        Button(
                            onClick = { onInstallApk(state.info, state.apkFilePath) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isVi) "Cài đặt ngay" else "Install Now")
                        }
                        TextButton(onClick = onDismiss) {
                            Text(if (isVi) "Đóng" else "Close")
                        }
                    }
                }
            }
        }

        is AppUpdateState.NeedsInstallPermission -> {
            Dialog(onDismissRequest = onDismiss) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (isVi) "Cho phép cài bản cập nhật (1 lần)" else "Allow Updates (Once)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { onInstallApk(state.info, state.apkFilePath) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isVi) "Bật quyền ngay" else "Enable Now")
                        }
                        TextButton(onClick = onDismiss) {
                            Text(if (isVi) "Đóng" else "Close")
                        }
                    }
                }
            }
        }

        is AppUpdateState.Error -> {
            Dialog(onDismissRequest = onDismiss) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TextButton(onClick = onDismiss) {
                                Text(if (isVi) "Đóng" else "Close")
                            }
                            Button(onClick = onRetryCheck, shape = RoundedCornerShape(14.dp)) {
                                Text(if (isVi) "Thử lại" else "Retry")
                            }
                        }
                    }
                }
            }
        }

        else -> Unit
    }
}

@Composable
private fun VisualUpdateSlideCard(
    slide: UpdateVisualSlide,
    appUpdateRepository: AppUpdateRepository
) {
    var remoteBitmap by remember(slide.imageUrl) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(slide.imageUrl) {
        val url = slide.imageUrl
        if (!url.isNullOrBlank()) {
            remoteBitmap = appUpdateRepository.loadPreviewBitmap(url)?.asImageBitmap()
        }
    }

    val (bgStart, bgEnd, accent, badgeIcon) = when (slide.kind) {
        UpdateVisualKind.HOME_LAYOUT -> Quad(Color(0xFF152033), Color(0xFF223656), Color(0xFF7DD3FC), Icons.Outlined.ViewAgenda)
        UpdateVisualKind.RECENTS_SYNC -> Quad(Color(0xFF1A1F35), Color(0xFF2D2A54), Color(0xFFA78BFA), Icons.Outlined.Layers)
        UpdateVisualKind.AVATAR_THEME -> Quad(Color(0xFF261A2E), Color(0xFF3E2647), Color(0xFFF472B6), Icons.Outlined.Palette)
        UpdateVisualKind.AUTO_UPDATE -> Quad(Color(0xFF122620), Color(0xFF1E4237), Color(0xFF34D399), Icons.Outlined.SystemUpdate)
        UpdateVisualKind.PERFORMANCE -> Quad(Color(0xFF261E14), Color(0xFF42311A), Color(0xFFFBBF24), Icons.Outlined.Bolt)
        UpdateVisualKind.PRIVACY_VAULT -> Quad(Color(0xFF1A1D24), Color(0xFF2B3240), Color(0xFF94A3B8), Icons.Outlined.Lock)
        else -> Quad(Color(0xFF161D2B), Color(0xFF26334D), Color(0xFF60A5FA), Icons.Outlined.AutoAwesome)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(bgStart, bgEnd)))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
    ) {
        if (remoteBitmap != null) {
            Image(
                bitmap = remoteBitmap!!,
                contentDescription = slide.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Soft bottom scrim only behind the 1-line title
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)))
                    )
            )
        } else {
            // Bespoke miniature visual UI illustration tailored to the update category!
            UpdateMockupCanvas(
                kind = slide.kind,
                accent = accent,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 34.dp)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.2f))
                    .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Ultra-concise 1-line visual title (zero paragraphs!)
        Text(
            text = slide.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun UpdateMockupCanvas(
    kind: UpdateVisualKind,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cardSurface = Color.White.copy(alpha = 0.10f)
        val softLine = Color.White.copy(alpha = 0.24f)

        when (kind) {
            UpdateVisualKind.HOME_LAYOUT -> {
                // Miniature phone home screen: top multi pill + flush-left clock + draggable cards
                drawRoundRect(
                    color = accent.copy(alpha = 0.35f),
                    topLeft = Offset(w * 0.10f, h * 0.14f),
                    size = Size(w * 0.24f, h * 0.12f),
                    cornerRadius = CornerRadius(24f, 24f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.82f),
                    topLeft = Offset(w * 0.10f, h * 0.34f),
                    size = Size(w * 0.38f, h * 0.18f),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                repeat(2) { i ->
                    val y = h * (0.60f + i * 0.18f)
                    drawRoundRect(
                        color = cardSurface,
                        topLeft = Offset(w * 0.10f, y),
                        size = Size(w * 0.68f, h * 0.13f),
                        cornerRadius = CornerRadius(16f, 16f)
                    )
                    drawCircle(
                        color = accent.copy(alpha = 0.8f),
                        radius = h * 0.04f,
                        center = Offset(w * 0.16f, y + h * 0.065f)
                    )
                }
            }

            UpdateVisualKind.RECENTS_SYNC -> {
                // Layered multitasking cards stack
                repeat(3) { i ->
                    val inset = (2 - i) * w * 0.05f
                    val y = h * (0.20f + i * 0.14f)
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.08f + i * 0.06f),
                        topLeft = Offset(w * 0.16f + inset, y),
                        size = Size(w * 0.68f - inset * 2f, h * 0.34f),
                        cornerRadius = CornerRadius(24f, 24f)
                    )
                }
                drawRoundRect(
                    color = accent.copy(alpha = 0.7f),
                    topLeft = Offset(w * 0.32f, h * 0.74f),
                    size = Size(w * 0.36f, h * 0.06f),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }

            UpdateVisualKind.AVATAR_THEME -> {
                // Circular avatar + 4 theme color swatches
                drawCircle(
                    color = accent.copy(alpha = 0.30f),
                    radius = h * 0.24f,
                    center = Offset(w * 0.30f, h * 0.48f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = h * 0.09f,
                    center = Offset(w * 0.30f, h * 0.42f)
                )
                val swatches = listOf(Color(0xFF7DD3FC), Color(0xFFF6F7FB), Color(0xFFC084FC), Color(0xFFFBBF24))
                swatches.forEachIndexed { idx, c ->
                    drawCircle(
                        color = c,
                        radius = h * 0.09f,
                        center = Offset(w * (0.56f + (idx % 2) * 0.16f), h * (0.36f + (idx / 2) * 0.26f))
                    )
                }
            }

            UpdateVisualKind.AUTO_UPDATE -> {
                // Sleek update progress bar + clean storage ring
                drawCircle(
                    color = accent.copy(alpha = 0.18f),
                    radius = h * 0.26f,
                    center = Offset(w * 0.50f, h * 0.44f)
                )
                drawRoundRect(
                    color = cardSurface,
                    topLeft = Offset(w * 0.20f, h * 0.76f),
                    size = Size(w * 0.60f, h * 0.10f),
                    cornerRadius = CornerRadius(20f, 20f)
                )
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(w * 0.20f, h * 0.76f),
                    size = Size(w * 0.44f, h * 0.10f),
                    cornerRadius = CornerRadius(20f, 20f)
                )
            }

            else -> {
                // Clean minimalist concentric glow + pill bars
                drawCircle(
                    color = accent.copy(alpha = 0.16f),
                    radius = h * 0.28f,
                    center = Offset(w * 0.32f, h * 0.48f)
                )
                repeat(3) { i ->
                    drawRoundRect(
                        color = if (i == 0) accent.copy(alpha = 0.55f) else softLine,
                        topLeft = Offset(w * 0.50f, h * (0.30f + i * 0.16f)),
                        size = Size(w * (0.34f - i * 0.05f), h * 0.09f),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
