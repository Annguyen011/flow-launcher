package com.flow.launcher.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flow.launcher.core.preferences.FlowThemePreset
import com.flow.launcher.core.preferences.IconShapeOption

/**
 * 5 flagship curated themes — fewer, higher-craft visual identities.
 */
val CURATED_THEMES: List<FlowThemePreset> = listOf(
    FlowThemePreset.LUCIAN_LAB,
    FlowThemePreset.PURE_BLACK,
    FlowThemePreset.NORDIC,
    FlowThemePreset.TOKYO_NIGHT,
    FlowThemePreset.SNOW_WHITE
)

fun FlowThemePreset.tagline(): String = when (this) {
    FlowThemePreset.LUCIAN_LAB -> "Obsidian · Swiss Minimal"
    FlowThemePreset.PURE_BLACK -> "True Black · OLED Saver"
    FlowThemePreset.NORDIC -> "Arctic Slate · Calm Blue"
    FlowThemePreset.TOKYO_NIGHT -> "Midnight · Violet Neon"
    FlowThemePreset.SNOW_WHITE -> "Alabaster · Crisp Light"
    else -> previewSpec().name
}

/**
 * Procedural minimalist wallpaper artwork unique to each curated theme.
 * Zero APK bloat, crisp at any DPI, ultra-lightweight GPU Canvas.
 */
@Composable
fun ThemeWallpaperArtwork(
    preset: FlowThemePreset,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        when (preset) {
            FlowThemePreset.LUCIAN_LAB -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF0A0D14), Color(0xFF121826), Color(0xFF07090D))
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x5590CAF9), Color.Transparent),
                        center = Offset(w * 0.82f, h * 0.22f),
                        radius = w * 0.78f
                    ),
                    radius = w * 0.78f,
                    center = Offset(w * 0.82f, h * 0.22f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x3364748B), Color.Transparent),
                        center = Offset(w * 0.18f, h * 0.78f),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(w * 0.18f, h * 0.78f)
                )
                // Subtle Swiss hairline ring
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = w * 0.42f,
                    center = Offset(w * 0.76f, h * 0.26f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f)
                )
            }

            FlowThemePreset.PURE_BLACK -> {
                drawRect(Color(0xFF000000))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x3864B5F6), Color(0x101E293B), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.34f),
                        radius = w * 0.62f
                    ),
                    radius = w * 0.62f,
                    center = Offset(w * 0.5f, h * 0.34f)
                )
                drawCircle(
                    color = Color(0xFF64B5F6).copy(alpha = 0.22f),
                    radius = w * 0.28f,
                    center = Offset(w * 0.5f, h * 0.34f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f)
                )
            }

            FlowThemePreset.NORDIC -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF141A24), Color(0xFF1E293B), Color(0xFF111822)),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x5A88C0D0), Color(0x2081A1C1), Color.Transparent),
                        center = Offset(w * 0.22f, h * 0.25f),
                        radius = w * 0.85f
                    ),
                    radius = w * 0.85f,
                    center = Offset(w * 0.22f, h * 0.25f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x33A3BE8C), Color.Transparent),
                        center = Offset(w * 0.85f, h * 0.72f),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(w * 0.85f, h * 0.72f)
                )
            }

            FlowThemePreset.TOKYO_NIGHT -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF0E1020), Color(0xFF1A1B38), Color(0xFF0D0F1C))
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x669D7CD8), Color.Transparent),
                        center = Offset(w * 0.75f, h * 0.28f),
                        radius = w * 0.75f
                    ),
                    radius = w * 0.75f,
                    center = Offset(w * 0.75f, h * 0.28f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x4A7DCFFF), Color.Transparent),
                        center = Offset(w * 0.2f, h * 0.75f),
                        radius = w * 0.70f
                    ),
                    radius = w * 0.70f,
                    center = Offset(w * 0.2f, h * 0.75f)
                )
            }

            FlowThemePreset.SNOW_WHITE -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFF8FAFC), Color(0xFFEEF2F8), Color(0xFFE5ECF6))
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x332563EB), Color.Transparent),
                        center = Offset(w * 0.8f, h * 0.2f),
                        radius = w * 0.72f
                    ),
                    radius = w * 0.72f,
                    center = Offset(w * 0.8f, h * 0.2f)
                )
            }

            else -> {
                val spec = preset.previewSpec()
                drawRect(spec.bg)
            }
        }
    }
}

/**
 * Miniature phone mockup card displaying the theme's custom wallpaper artwork,
 * editorial clock typography, and 4 custom-styled theme icons.
 */
@Composable
fun ThemePreviewCard(
    preset: FlowThemePreset,
    iconShape: IconShapeOption,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spec = preset.previewSpec()
    val cardShape = RoundedCornerShape(22.dp)
    val customIconShape = iconShape.toComposeShape()
    val isLight = preset == FlowThemePreset.SNOW_WHITE

    val iconBg = if (isLight) Color.White.copy(alpha = 0.88f) else spec.surface.copy(alpha = 0.82f)
    val iconBorder = if (isLight) Color.Black.copy(alpha = 0.08f) else spec.accent.copy(alpha = 0.35f)
    val iconTint = spec.accent

    Column(
        modifier = modifier
            .width(146.dp)
            .clip(cardShape)
            .border(
                width = if (selected) 2.2.dp else 1.dp,
                color = if (selected) spec.accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = cardShape
            )
            .clickable(onClick = onClick)
    ) {
        // Mini phone viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(184.dp)
        ) {
            ThemeWallpaperArtwork(preset = preset)

            // Selected checkmark badge
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(spec.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = if (isLight) Color.White else Color(0xFF071019),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // Mini Clock + Custom Icon Showcase
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "09:41",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraLight,
                        letterSpacing = (-1).sp,
                        color = spec.text
                    )
                    Text(
                        text = "TH 5 · 31 THG 12",
                        fontSize = 8.5.sp,
                        letterSpacing = 0.9.sp,
                        color = spec.text.copy(alpha = 0.72f)
                    )
                }

                // 4 Custom-styled theme icons
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiniThemeIcon(Icons.Outlined.PhotoCamera, iconBg, iconBorder, iconTint, customIconShape)
                        MiniThemeIcon(Icons.Outlined.ChatBubbleOutline, iconBg, iconBorder, iconTint, customIconShape)
                        MiniThemeIcon(Icons.Outlined.MusicNote, iconBg, iconBorder, iconTint, customIconShape)
                    }
                    // Mini Lucian.lab search pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(iconBg)
                            .border(0.6.dp, iconBorder, RoundedCornerShape(11.dp))
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Public,
                            contentDescription = null,
                            tint = spec.text.copy(alpha = 0.65f),
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Flow",
                            fontSize = 9.sp,
                            color = spec.text.copy(alpha = 0.65f)
                        )
                    }
                }
            }
        }

        // Theme title footer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(spec.bg)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = spec.name,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                color = spec.text,
                maxLines = 1
            )
            Text(
                text = preset.tagline(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = spec.text.copy(alpha = 0.68f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniThemeIcon(
    icon: ImageVector,
    bg: Color,
    border: Color,
    tint: Color,
    shape: androidx.compose.ui.graphics.Shape
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(shape)
            .background(bg)
            .border(0.75.dp, border, shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
    }
}
