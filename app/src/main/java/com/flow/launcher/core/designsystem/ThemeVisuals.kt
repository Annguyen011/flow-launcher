package com.flow.launcher.core.designsystem

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flow.launcher.R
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

@DrawableRes
fun FlowThemePreset.wallpaperResId(): Int = when (this) {
    FlowThemePreset.LUCIAN_LAB -> R.drawable.wp_lucian_lab
    FlowThemePreset.PURE_BLACK -> R.drawable.wp_pure_black
    FlowThemePreset.NORDIC -> R.drawable.wp_nordic
    FlowThemePreset.TOKYO_NIGHT -> R.drawable.wp_tokyo_night
    FlowThemePreset.SNOW_WHITE, FlowThemePreset.PAPER_SEPIA -> R.drawable.wp_snow_white
    else -> R.drawable.wp_lucian_lab
}

/**
 * Natural fine-art photographic wallpaper unique to each curated theme.
 */
@Composable
fun ThemeWallpaperArtwork(
    preset: FlowThemePreset,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = preset.wallpaperResId()),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.fillMaxSize()
    )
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
