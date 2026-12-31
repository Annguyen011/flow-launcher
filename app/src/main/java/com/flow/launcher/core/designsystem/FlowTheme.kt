package com.flow.launcher.core.designsystem

import android.os.Build
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flow.launcher.core.preferences.FlowThemePreset
import com.flow.launcher.core.preferences.FontFamilyOption
import com.flow.launcher.core.preferences.IconShapeOption
import com.flow.launcher.core.preferences.LauncherSettings

/** 4dp spacing scale tokens */
object FlowSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val touchTargetMin = 48.dp
}

@Immutable
data class FlowExtendedColors(
    val wallpaperTextPrimary: Color,
    val wallpaperTextSecondary: Color,
    val wallpaperScrim: Color,
    val panelSurface: Color,
    val isDark: Boolean
)

val LocalFlowColors = staticCompositionLocalOf {
    FlowExtendedColors(
        wallpaperTextPrimary = Color.White,
        wallpaperTextSecondary = Color(0xCCFFFFFF),
        wallpaperScrim = Color(0x40000000),
        panelSurface = Color(0xE6101216),
        isDark = true
    )
}

fun IconShapeOption.toComposeShape(): Shape = when (this) {
    IconShapeOption.SYSTEM -> RoundedCornerShape(12.dp)
    IconShapeOption.CIRCLE -> CircleShape
    IconShapeOption.SQUIRCLE -> RoundedCornerShape(percent = 28)
    IconShapeOption.ROUNDED_SQUARE -> RoundedCornerShape(10.dp)
}

fun FontFamilyOption.toComposeFontFamily(): FontFamily = when (this) {
    FontFamilyOption.SANS -> FontFamily.SansSerif
    FontFamilyOption.SERIF -> FontFamily.Serif
    FontFamilyOption.MONOSPACE -> FontFamily.Monospace
}

fun buildColorScheme(
    preset: FlowThemePreset,
    accent: Color,
    useDynamic: Boolean,
    isSystemDark: Boolean,
    dynamicDark: ColorScheme?,
    dynamicLight: ColorScheme?
): Pair<ColorScheme, FlowExtendedColors> {
    if ((preset == FlowThemePreset.MATERIAL_YOU || useDynamic) && dynamicDark != null && dynamicLight != null) {
        val scheme = if (isSystemDark) dynamicDark else dynamicLight
        val ext = if (isSystemDark) {
            FlowExtendedColors(
                wallpaperTextPrimary = Color(0xFFF5F7FA),
                wallpaperTextSecondary = Color(0xC0E2E8F0),
                wallpaperScrim = Color(0x44000000),
                panelSurface = scheme.surface.copy(alpha = 0.92f),
                isDark = true
            )
        } else {
            FlowExtendedColors(
                wallpaperTextPrimary = Color(0xFF111318),
                wallpaperTextSecondary = Color(0xCC333842),
                wallpaperScrim = Color(0x33FFFFFF),
                panelSurface = scheme.surface.copy(alpha = 0.94f),
                isDark = false
            )
        }
        return scheme to ext
    }

    return when (preset) {
        FlowThemePreset.LUCIAN_LAB -> {
            darkColorScheme(
                primary = accent,
                onPrimary = Color(0xFF090B0E),
                secondary = Color(0xFF8E96A4),
                background = Color(0xFF090A0C),
                onBackground = Color(0xFFF4F5F7),
                surface = Color(0xFF101216),
                onSurface = Color(0xFFF4F5F7),
                surfaceVariant = Color(0xFF171A20),
                onSurfaceVariant = Color(0xFF9EA5B2),
                outline = Color(0xFF262A33)
            ) to FlowExtendedColors(
                wallpaperTextPrimary = Color(0xFFF7F8FA),
                wallpaperTextSecondary = Color(0xC8D8DEE9),
                wallpaperScrim = Color(0x38090A0C),
                panelSurface = Color(0xEB0B0D11),
                isDark = true
            )
        }

        FlowThemePreset.PURE_BLACK -> {
            darkColorScheme(
                primary = accent,
                onPrimary = Color(0xFF001422),
                secondary = accent.copy(alpha = 0.8f),
                background = Color(0xFF000000),
                onBackground = Color(0xFFF5F5F5),
                surface = Color(0xFF0A0A0A),
                onSurface = Color(0xFFF5F5F5),
                surfaceVariant = Color(0xFF161618),
                onSurfaceVariant = Color(0xFFB4B6BC),
                outline = Color(0xFF2B2D33)
            ) to FlowExtendedColors(
                wallpaperTextPrimary = Color.White,
                wallpaperTextSecondary = Color(0xCCECEFF4),
                wallpaperScrim = Color(0x4D000000),
                panelSurface = Color(0xF0050507),
                isDark = true
            )
        }

        FlowThemePreset.SNOW_WHITE -> {
            lightColorScheme(
                primary = accent,
                onPrimary = Color.White,
                secondary = Color(0xFF455A64),
                background = Color(0xFFFAFAFA),
                onBackground = Color(0xFF111318),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF111318),
                surfaceVariant = Color(0xFFF0F2F5),
                onSurfaceVariant = Color(0xFF4E5563),
                outline = Color(0xFFD5D9E0)
            ) to FlowExtendedColors(
                wallpaperTextPrimary = Color(0xFF101216),
                wallpaperTextSecondary = Color(0xCC2E3440),
                wallpaperScrim = Color(0x45FFFFFF),
                panelSurface = Color(0xF2FAFAFC),
                isDark = false
            )
        }

        FlowThemePreset.GRAPHITE -> {
            darkColorScheme(
                primary = accent,
                onPrimary = Color(0xFF0D1117),
                secondary = Color(0xFF9AA4B2),
                background = Color(0xFF14161A),
                onBackground = Color(0xFFECEFF4),
                surface = Color(0xFF1C1F24),
                onSurface = Color(0xFFECEFF4),
                surfaceVariant = Color(0xFF262A31),
                onSurfaceVariant = Color(0xFFA7B0BE),
                outline = Color(0xFF393F4A)
            ) to FlowExtendedColors(
                wallpaperTextPrimary = Color(0xFFF2F4F8),
                wallpaperTextSecondary = Color(0xCCD2D8E2),
                wallpaperScrim = Color(0x4414161A),
                panelSurface = Color(0xF0181B20),
                isDark = true
            )
        }

        FlowThemePreset.FOREST -> {
            darkColorScheme(
                primary = Color(0xFF7FD1AE),
                onPrimary = Color(0xFF072318),
                secondary = Color(0xFFA3D9B1),
                background = Color(0xFF0D1713),
                onBackground = Color(0xFFE7F2EC),
                surface = Color(0xFF13221C),
                onSurface = Color(0xFFE7F2EC),
                surfaceVariant = Color(0xFF1D3129),
                onSurfaceVariant = Color(0xFFA5BDB1),
                outline = Color(0xFF2F4A3E)
            ) to FlowExtendedColors(
                wallpaperTextPrimary = Color(0xFFEDF6F1),
                wallpaperTextSecondary = Color(0xCCC4DDD0),
                wallpaperScrim = Color(0x4A0A1611),
                panelSurface = Color(0xF0111F19),
                isDark = true
            )
        }

        FlowThemePreset.OCEAN -> {
            darkColorScheme(
                primary = Color(0xFF6CC4FF),
                onPrimary = Color(0xFF052033),
                secondary = Color(0xFF8FB8DE),
                background = Color(0xFF0B1420),
                onBackground = Color(0xFFEBF2FA),
                surface = Color(0xFF111E2E),
                onSurface = Color(0xFFEBF2FA),
                surfaceVariant = Color(0xFF1A2B40),
                onSurfaceVariant = Color(0xFFA3B8CE),
                outline = Color(0xFF2C425E)
            ) to FlowExtendedColors(
                wallpaperTextPrimary = Color(0xFFF0F6FC),
                wallpaperTextSecondary = Color(0xCCC6D9EC),
                wallpaperScrim = Color(0x4A09131F),
                panelSurface = Color(0xF00F1B2A),
                isDark = true
            )
        }

        FlowThemePreset.MATERIAL_YOU -> {
            // Fallback for API < 31
            buildColorScheme(
                preset = FlowThemePreset.GRAPHITE,
                accent = accent,
                useDynamic = false,
                isSystemDark = isSystemDark,
                dynamicDark = null,
                dynamicLight = null
            )
        }
    }
}

private fun buildTypography(fontFamily: FontFamily, scale: Float): Typography {
    val s = scale.coerceIn(0.85f, 1.35f)
    return Typography(
        displayLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.ExtraLight,
            fontSize = (58 * s).sp,
            lineHeight = (62 * s).sp,
            letterSpacing = (-2.0).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (24 * s).sp,
            lineHeight = (30 * s).sp
        ),
        titleLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (19 * s).sp,
            lineHeight = (24 * s).sp
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (16 * s).sp,
            lineHeight = (22 * s).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (15 * s).sp,
            lineHeight = (21 * s).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (13.5f * s).sp,
            lineHeight = (19 * s).sp
        ),
        labelMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (12 * s).sp,
            lineHeight = (16 * s).sp
        ),
        labelSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (11 * s).sp,
            lineHeight = (14 * s).sp
        )
    )
}

@Composable
fun FlowLauncherTheme(
    settings: LauncherSettings,
    wallpaperDark: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val accent = Color(settings.accentColorHex)
    val dynamicDark = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context)
    } else null
    val dynamicLight = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicLightColorScheme(context)
    } else null

    val (colorScheme, baseExt) = buildColorScheme(
        preset = settings.themePreset,
        accent = accent,
        useDynamic = settings.useDynamicColor,
        isSystemDark = settings.themePreset != FlowThemePreset.SNOW_WHITE,
        dynamicDark = dynamicDark,
        dynamicLight = dynamicLight
    )

    // Auto-adapt wallpaper text contrast if wallpaper is very light while using dark preset or vice versa
    val adaptedExt = if (!wallpaperDark && settings.themePreset == FlowThemePreset.SNOW_WHITE) {
        baseExt.copy(
            wallpaperTextPrimary = Color(0xFF101216),
            wallpaperTextSecondary = Color(0xCC2E3440),
            wallpaperScrim = Color.White.copy(alpha = settings.wallpaperScrimAlpha.coerceIn(0f, 0.7f))
        )
    } else {
        baseExt.copy(
            wallpaperTextPrimary = Color.White,
            wallpaperTextSecondary = Color(0xD8FFFFFF),
            wallpaperScrim = Color.Black.copy(alpha = settings.wallpaperScrimAlpha.coerceIn(0f, 0.75f))
        )
    }

    val typography = buildTypography(
        fontFamily = settings.fontFamily.toComposeFontFamily(),
        scale = settings.fontScale
    )

    CompositionLocalProvider(LocalFlowColors provides adaptedExt) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
