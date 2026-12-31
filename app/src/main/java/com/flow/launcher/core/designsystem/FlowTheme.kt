package com.flow.launcher.core.designsystem

import android.os.Build
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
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
import com.flow.launcher.core.preferences.FocusProfileMode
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

@Immutable
data class ThemePreviewSpec(
    val name: String,
    val bg: Color,
    val surface: Color,
    val accent: Color,
    val text: Color
)

val LocalFlowColors = staticCompositionLocalOf {
    FlowExtendedColors(
        wallpaperTextPrimary = Color.White,
        wallpaperTextSecondary = Color(0xE0F1F5F9),
        wallpaperScrim = Color(0x45000000),
        panelSurface = Color(0xF20D1016),
        isDark = true
    )
}

fun FlowThemePreset.previewSpec(): ThemePreviewSpec = when (this) {
    FlowThemePreset.LUCIAN_LAB -> ThemePreviewSpec("Lucian Lab", Color(0xFF0A0C10), Color(0xFF151922), Color(0xFF90CAF9), Color(0xFFF8FAFC))
    FlowThemePreset.PURE_BLACK -> ThemePreviewSpec("Pure AMOLED", Color(0xFF000000), Color(0xFF121214), Color(0xFF64B5F6), Color(0xFFFFFFFF))
    FlowThemePreset.SNOW_WHITE -> ThemePreviewSpec("Snow White", Color(0xFFFAFAFC), Color(0xFFECEFF4), Color(0xFF2563EB), Color(0xFF0F172A))
    FlowThemePreset.GRAPHITE -> ThemePreviewSpec("Graphite Pro", Color(0xFF14171D), Color(0xFF222732), Color(0xFF93C5FD), Color(0xFFF1F5F9))
    FlowThemePreset.NORDIC -> ThemePreviewSpec("Nordic Frost", Color(0xFF161B24), Color(0xFF222A38), Color(0xFF88C0D0), Color(0xFFECEFF4))
    FlowThemePreset.TOKYO_NIGHT -> ThemePreviewSpec("Tokyo Night", Color(0xFF111322), Color(0xFF1D2036), Color(0xFF9D7CD8), Color(0xFFF0F4FF))
    FlowThemePreset.FOREST -> ThemePreviewSpec("Emerald Forest", Color(0xFF0B1612), Color(0xFF162922), Color(0xFF6EE7B7), Color(0xFFECFDF5))
    FlowThemePreset.OCEAN -> ThemePreviewSpec("Deep Ocean", Color(0xFF091320), Color(0xFF13253B), Color(0xFF60C5FF), Color(0xFFF0F9FF))
    FlowThemePreset.SUNSET_AMBER -> ThemePreviewSpec("Sunset Amber", Color(0xFF16110D), Color(0xFF271E17), Color(0xFFFFB74D), Color(0xFFFFF8EE))
    FlowThemePreset.ROSE_VELVET -> ThemePreviewSpec("Rose Velvet", Color(0xFF180F14), Color(0xFF2B1A23), Color(0xFFF48FB1), Color(0xFFFFF1F6))
    FlowThemePreset.CYBER_MINT -> ThemePreviewSpec("Cyber Mint", Color(0xFF09100F), Color(0xFF132220), Color(0xFF2DD4BF), Color(0xFFF0FDFA))
    FlowThemePreset.PAPER_SEPIA -> ThemePreviewSpec("Paper Sepia", Color(0xFFF5EFE6), Color(0xFFE9DFD0), Color(0xFFB45309), Color(0xFF1F1A14))
    FlowThemePreset.MATERIAL_YOU -> ThemePreviewSpec("Material You", Color(0xFF1A1C22), Color(0xFF2B2F3A), Color(0xFFA8C7FA), Color(0xFFF1F5F9))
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

private fun highContrastDarkScheme(
    bg: Color,
    surface: Color,
    surfaceVariant: Color,
    primary: Color,
    secondary: Color,
    text: Color = Color(0xFFF8FAFC),
    textSecondary: Color = Color(0xFFCBD5E1),
    outline: Color = Color(0xFF334155)
): Pair<ColorScheme, FlowExtendedColors> {
    return darkColorScheme(
        primary = primary,
        onPrimary = Color(0xFF071019),
        secondary = secondary,
        onSecondary = Color(0xFF071019),
        background = bg,
        onBackground = text,
        surface = surface,
        onSurface = text,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = textSecondary,
        outline = outline,
        error = Color(0xFFF87171),
        onError = Color(0xFF1F0909)
    ) to FlowExtendedColors(
        wallpaperTextPrimary = Color(0xFFFFFFFF),
        wallpaperTextSecondary = Color(0xE6E2E8F0),
        wallpaperScrim = bg.copy(alpha = 0.42f),
        panelSurface = surface.copy(alpha = 0.96f),
        isDark = true
    )
}

private fun highContrastLightScheme(
    bg: Color,
    surface: Color,
    surfaceVariant: Color,
    primary: Color,
    secondary: Color,
    text: Color = Color(0xFF0F172A),
    textSecondary: Color = Color(0xFF475569),
    outline: Color = Color(0xFFCBD5E1)
): Pair<ColorScheme, FlowExtendedColors> {
    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        secondary = secondary,
        onSecondary = Color.White,
        background = bg,
        onBackground = text,
        surface = surface,
        onSurface = text,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = textSecondary,
        outline = outline
    ) to FlowExtendedColors(
        wallpaperTextPrimary = text,
        wallpaperTextSecondary = textSecondary,
        wallpaperScrim = bg.copy(alpha = 0.45f),
        panelSurface = surface.copy(alpha = 0.96f),
        isDark = false
    )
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
                wallpaperTextPrimary = Color(0xFFFFFFFF),
                wallpaperTextSecondary = Color(0xE0E2E8F0),
                wallpaperScrim = Color(0x48000000),
                panelSurface = scheme.surface.copy(alpha = 0.96f),
                isDark = true
            )
        } else {
            FlowExtendedColors(
                wallpaperTextPrimary = Color(0xFF0F172A),
                wallpaperTextSecondary = Color(0xCC334155),
                wallpaperScrim = Color(0x40FFFFFF),
                panelSurface = scheme.surface.copy(alpha = 0.96f),
                isDark = false
            )
        }
        return scheme to ext
    }

    return when (preset) {
        FlowThemePreset.LUCIAN_LAB -> highContrastDarkScheme(
            bg = Color(0xFF0A0C10),
            surface = Color(0xFF12151C),
            surfaceVariant = Color(0xFF1C212C),
            primary = accent,
            secondary = Color(0xFFB0BEC5),
            text = Color(0xFFF8FAFC),
            textSecondary = Color(0xFFCBD5E1),
            outline = Color(0xFF2D3545)
        )

        FlowThemePreset.PURE_BLACK -> highContrastDarkScheme(
            bg = Color(0xFF000000),
            surface = Color(0xFF0D0D10),
            surfaceVariant = Color(0xFF1A1B20),
            primary = accent,
            secondary = Color(0xFFB0B8C4),
            text = Color(0xFFFFFFFF),
            textSecondary = Color(0xFFD1D5DB),
            outline = Color(0xFF30323A)
        )

        FlowThemePreset.SNOW_WHITE -> highContrastLightScheme(
            bg = Color(0xFFFAFAFC),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFECEFF4),
            primary = if (accent == Color(0xFFFFFFFF)) Color(0xFF2563EB) else accent,
            secondary = Color(0xFF475569)
        )

        FlowThemePreset.GRAPHITE -> highContrastDarkScheme(
            bg = Color(0xFF14171D),
            surface = Color(0xFF1D212B),
            surfaceVariant = Color(0xFF282E3C),
            primary = accent,
            secondary = Color(0xFFA8B3C5),
            text = Color(0xFFF8FAFC),
            textSecondary = Color(0xFFCBD5E1),
            outline = Color(0xFF3E4656)
        )

        FlowThemePreset.NORDIC -> highContrastDarkScheme(
            bg = Color(0xFF161B24),
            surface = Color(0xFF1F2633),
            surfaceVariant = Color(0xFF2A3344),
            primary = Color(0xFF88C0D0),
            secondary = Color(0xFF81A1C1),
            text = Color(0xFFECEFF4),
            textSecondary = Color(0xFFD8DEE9),
            outline = Color(0xFF434C5E)
        )

        FlowThemePreset.TOKYO_NIGHT -> highContrastDarkScheme(
            bg = Color(0xFF111322),
            surface = Color(0xFF191C30),
            surfaceVariant = Color(0xFF252A45),
            primary = Color(0xFF9D7CD8),
            secondary = Color(0xFF7DCFFF),
            text = Color(0xFFF1F5FF),
            textSecondary = Color(0xFFC8D3F5),
            outline = Color(0xFF3B4261)
        )

        FlowThemePreset.FOREST -> highContrastDarkScheme(
            bg = Color(0xFF0B1612),
            surface = Color(0xFF12231D),
            surfaceVariant = Color(0xFF1C352C),
            primary = Color(0xFF6EE7B7),
            secondary = Color(0xFFA7F3D0),
            text = Color(0xFFECFDF5),
            textSecondary = Color(0xFFC6E7D9),
            outline = Color(0xFF2E5244)
        )

        FlowThemePreset.OCEAN -> highContrastDarkScheme(
            bg = Color(0xFF091320),
            surface = Color(0xFF102033),
            surfaceVariant = Color(0xFF1A314D),
            primary = Color(0xFF60C5FF),
            secondary = Color(0xFF93C5FD),
            text = Color(0xFFF0F9FF),
            textSecondary = Color(0xFFCCE4F7),
            outline = Color(0xFF2B4B6F)
        )

        FlowThemePreset.SUNSET_AMBER -> highContrastDarkScheme(
            bg = Color(0xFF16110D),
            surface = Color(0xFF211913),
            surfaceVariant = Color(0xFF31251C),
            primary = Color(0xFFFFB74D),
            secondary = Color(0xFFFFCC80),
            text = Color(0xFFFFF8EE),
            textSecondary = Color(0xFFE5D2BC),
            outline = Color(0xFF4D3B2C)
        )

        FlowThemePreset.ROSE_VELVET -> highContrastDarkScheme(
            bg = Color(0xFF180F14),
            surface = Color(0xFF24161E),
            surfaceVariant = Color(0xFF36212D),
            primary = Color(0xFFF48FB1),
            secondary = Color(0xFFF8BBD0),
            text = Color(0xFFFFF1F6),
            textSecondary = Color(0xFFE8C6D4),
            outline = Color(0xFF523344)
        )

        FlowThemePreset.CYBER_MINT -> highContrastDarkScheme(
            bg = Color(0xFF09100F),
            surface = Color(0xFF101C1B),
            surfaceVariant = Color(0xFF192B29),
            primary = Color(0xFF2DD4BF),
            secondary = Color(0xFF5EEAD4),
            text = Color(0xFFF0FDFA),
            textSecondary = Color(0xFFC2E8E2),
            outline = Color(0xFF284743)
        )

        FlowThemePreset.PAPER_SEPIA -> highContrastLightScheme(
            bg = Color(0xFFF5EFE6),
            surface = Color(0xFFFCF8F2),
            surfaceVariant = Color(0xFFE9DFD0),
            primary = Color(0xFFB45309),
            secondary = Color(0xFF78350F),
            text = Color(0xFF1F1A14),
            textSecondary = Color(0xFF574A3D),
            outline = Color(0xFFD6C7B2)
        )

        FlowThemePreset.MATERIAL_YOU -> buildColorScheme(
            preset = FlowThemePreset.LUCIAN_LAB,
            accent = accent,
            useDynamic = false,
            isSystemDark = isSystemDark,
            dynamicDark = null,
            dynamicLight = null
        )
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
    val effectivePreset = when (settings.focusProfile) {
        FocusProfileMode.STUDY -> FlowThemePreset.NORDIC
        FocusProfileMode.WORK -> FlowThemePreset.LUCIAN_LAB
        FocusProfileMode.SLEEP -> FlowThemePreset.PURE_BLACK
        FocusProfileMode.LEISURE, FocusProfileMode.OFF -> settings.themePreset
    }
    val accent = Color(if (settings.useCustomTheme) settings.customTheme.accentHex else settings.accentColorHex)
    val isLightPreset = if (settings.useCustomTheme) {
        settings.customTheme.isLight
    } else {
        effectivePreset == FlowThemePreset.SNOW_WHITE || effectivePreset == FlowThemePreset.PAPER_SEPIA
    }

    val dynamicDark = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context)
    } else null
    val dynamicLight = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicLightColorScheme(context)
    } else null

    val (colorScheme, baseExt) = if (settings.useCustomTheme) {
        val ct = settings.customTheme
        if (ct.isLight) {
            highContrastLightScheme(
                bg = Color(ct.backgroundHex),
                surface = Color(ct.surfaceHex),
                surfaceVariant = Color(ct.surfaceHex),
                primary = Color(ct.accentHex),
                secondary = Color(ct.accentHex).copy(alpha = 0.8f),
                text = Color(ct.textHex)
            )
        } else {
            highContrastDarkScheme(
                bg = Color(ct.backgroundHex),
                surface = Color(ct.surfaceHex),
                surfaceVariant = Color(ct.surfaceHex),
                primary = Color(ct.accentHex),
                secondary = Color(ct.accentHex).copy(alpha = 0.8f),
                text = Color(ct.textHex)
            )
        }
    } else {
        buildColorScheme(
            preset = effectivePreset,
            accent = accent,
            useDynamic = settings.useDynamicColor,
            isSystemDark = !isLightPreset,
            dynamicDark = dynamicDark,
            dynamicLight = dynamicLight
        )
    }

    val adaptedExt = if ((!wallpaperDark || settings.useThemeWallpaper) && isLightPreset) {
        baseExt.copy(
            wallpaperTextPrimary = colorScheme.onBackground,
            wallpaperTextSecondary = colorScheme.onSurfaceVariant,
            wallpaperScrim = colorScheme.background.copy(alpha = settings.wallpaperScrimAlpha.coerceIn(0.15f, 0.7f))
        )
    } else {
        baseExt.copy(
            wallpaperTextPrimary = Color(0xFFFFFFFF),
            wallpaperTextSecondary = Color(0xE6F1F5F9),
            wallpaperScrim = Color.Black.copy(alpha = settings.wallpaperScrimAlpha.coerceIn(0.2f, 0.75f))
        )
    }

    val typography = buildTypography(
        fontFamily = settings.fontFamily.toComposeFontFamily(),
        scale = settings.fontScale
    )

    // Provide BOTH LocalFlowColors AND LocalContentColor so every Text/Icon is crisp & legible in dark themes!
    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography
    ) {
        CompositionLocalProvider(
            LocalFlowColors provides adaptedExt,
            LocalContentColor provides colorScheme.onBackground,
            content = content
        )
    }
}
