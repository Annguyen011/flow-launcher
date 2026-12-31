package com.flow.launcher.core.platform

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.UserHandle
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import com.flow.launcher.core.preferences.FlowThemePreset
import com.flow.launcher.core.preferences.IconShapeOption
import com.flow.launcher.core.preferences.SmartIconStyle
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import javax.inject.Inject
import javax.inject.Singleton

data class IconPackInfo(
    val packageName: String,
    val label: String
)

/**
 * Memory-bounded LruCache for app icons with optional third-party Icon Pack (appfilter.xml) support.
 * Runs all bitmap decoding and icon pack parsing off the main thread.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class AppIconCache @Inject constructor(
    @ApplicationContext private val context: Context
) {
    // 240 icons at 64x64 ARGB_8888 = ~3.8MB max: fits every installed app in RAM for 0ms scroll jank
    private val maxEntries = 240
    private val bitmapCache = object : LruCache<String, Bitmap>(maxEntries) {}
    private val composeCache = object : LruCache<String, ImageBitmap>(maxEntries) {}
    // Limit parallel icon decoding to 2 threads so background preload never starves UI/RenderThread
    private val iconDispatcher = Dispatchers.IO.limitedParallelism(2)

    @Volatile
    private var activeIconPackPackage: String = ""

    @Volatile
    private var iconPackMap: Map<String, String> = emptyMap()

    @Volatile
    private var iconPackResources: Resources? = null

    @Volatile
    private var activeIconShape: IconShapeOption = IconShapeOption.SQUIRCLE

    @Volatile
    private var activeThemePreset: FlowThemePreset = FlowThemePreset.LUCIAN_LAB

    @Volatile
    private var useThemeIcons: Boolean = true

    @Volatile
    private var activeIconStyle: SmartIconStyle = SmartIconStyle.GLASS

    fun getCached(key: String): ImageBitmap? = composeCache.get(key)

    fun getCachedBitmap(key: String): Bitmap? = bitmapCache.get(key)

    fun setIconShape(shape: IconShapeOption) {
        if (activeIconShape != shape) {
            activeIconShape = shape
            clear()
        }
    }

    fun setThemeStyle(
        preset: FlowThemePreset,
        enabled: Boolean,
        style: SmartIconStyle = activeIconStyle
    ) {
        if (activeThemePreset != preset || useThemeIcons != enabled || activeIconStyle != style) {
            activeThemePreset = preset
            useThemeIcons = enabled
            activeIconStyle = style
            clear()
        }
    }

    fun onTrimMemory(level: Int) {
        // Keep icon cache warm across normal screen-off / app-switch (UI_HIDDEN=20 / BACKGROUND=40)
        // so waking the phone never causes icon re-decode jank (~3.8 MB max RAM).
        // Only trim under genuine OS memory emergency (level >= 80, TRIM_MEMORY_COMPLETE).
        if (level >= 80) {
            bitmapCache.trimToSize(48)
            composeCache.trimToSize(48)
        }
    }

    fun clear() {
        bitmapCache.evictAll()
        composeCache.evictAll()
    }

    /**
     * Evicts only cached icons belonging to [packageName] when a single app updates or uninstalls,
     * keeping all other 200+ app icons warm in RAM to prevent scroll stutter.
     */
    fun evictPackage(packageName: String?) {
        if (packageName.isNullOrBlank()) return
        val prefix = "$packageName/"
        val keys = bitmapCache.snapshot().keys.filter { it.startsWith(prefix) }
        for (k in keys) {
            bitmapCache.remove(k)
            composeCache.remove(k)
        }
    }

    suspend fun setIconPack(packageName: String) = withContext(Dispatchers.IO) {
        if (activeIconPackPackage == packageName) return@withContext
        activeIconPackPackage = packageName
        clear()
        if (packageName.isBlank()) {
            iconPackMap = emptyMap()
            iconPackResources = null
            return@withContext
        }
        runCatching {
            val res = context.packageManager.getResourcesForApplication(packageName)
            val parsed = parseAppFilter(res, packageName)
            iconPackResources = res
            iconPackMap = parsed
        }.onFailure {
            iconPackResources = null
            iconPackMap = emptyMap()
        }
    }

    suspend fun loadInstalledIconPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val actions = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.gau.go.launcherex.theme"
        )
        val seen = LinkedHashMap<String, IconPackInfo>()
        for (action in actions) {
            val resolved = pm.queryIntentActivities(Intent(action), PackageManager.MATCH_DEFAULT_ONLY)
            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg !in seen) {
                    val label = ri.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg }
                    seen[pkg] = IconPackInfo(pkg, label)
                }
            }
        }
        seen.values.sortedBy { it.label.lowercase() }
    }

    suspend fun loadBitmap(
        cacheKey: String,
        componentName: ComponentName,
        userHandle: UserHandle,
        customIconPackage: String? = null,
        customIconDrawable: String? = null,
        targetSizePx: Int = 64
    ): Bitmap? {
        bitmapCache.get(cacheKey)?.let { return it }

        return withContext(iconDispatcher) {
            bitmapCache.get(cacheKey)?.let { return@withContext it }

            val drawable: Drawable? = loadCustomDrawable(customIconPackage, customIconDrawable)
                ?: loadFromActiveIconPack(componentName)
                ?: loadFromLauncherApps(componentName, userHandle)

            val bmp = drawable?.let { drawableToBitmap(it, componentName.packageName, targetSizePx) }
            if (bmp != null) {
                bitmapCache.put(cacheKey, bmp)
                composeCache.put(cacheKey, bmp.asImageBitmap())
            }
            bmp
        }
    }

    suspend fun preloadBatch(
        items: List<Triple<String, ComponentName, UserHandle>>,
        targetSizePx: Int = 64
    ) = withContext(iconDispatcher) {
        for ((cacheKey, comp, user) in items) {
            if (bitmapCache.get(cacheKey) != null) continue
            val drawable = loadFromActiveIconPack(comp) ?: loadFromLauncherApps(comp, user) ?: continue
            val bmp = drawableToBitmap(drawable, comp.packageName, targetSizePx)
            bitmapCache.put(cacheKey, bmp)
            composeCache.put(cacheKey, bmp.asImageBitmap())
        }
    }

    suspend fun loadIcon(
        cacheKey: String,
        componentName: ComponentName,
        userHandle: UserHandle,
        customIconPackage: String? = null,
        customIconDrawable: String? = null,
        targetSizePx: Int = 64
    ): ImageBitmap? {
        composeCache.get(cacheKey)?.let { return it }
        return loadBitmap(
            cacheKey = cacheKey,
            componentName = componentName,
            userHandle = userHandle,
            customIconPackage = customIconPackage,
            customIconDrawable = customIconDrawable,
            targetSizePx = targetSizePx
        )?.asImageBitmap()
    }

    private fun loadCustomDrawable(pkg: String?, drawableName: String?): Drawable? {
        if (pkg.isNullOrBlank() || drawableName.isNullOrBlank()) return null
        return runCatching {
            val res = context.packageManager.getResourcesForApplication(pkg)
            val id = res.getIdentifier(drawableName, "drawable", pkg)
            if (id != 0) res.getDrawable(id, null) else null
        }.getOrNull()
    }

    private fun loadFromActiveIconPack(componentName: ComponentName): Drawable? {
        val pkg = activeIconPackPackage
        val res = iconPackResources
        if (pkg.isBlank() || res == null) return null
        val componentKey = "ComponentInfo{${componentName.packageName}/${componentName.className}}"
        val drawableName = iconPackMap[componentKey] ?: iconPackMap[componentName.packageName] ?: return null
        return runCatching {
            val id = res.getIdentifier(drawableName, "drawable", pkg)
            if (id != 0) res.getDrawable(id, null) else null
        }.getOrNull()
    }

    private fun loadFromLauncherApps(componentName: ComponentName, userHandle: UserHandle): Drawable? {
        return runCatching {
            val launcherApps = context.getSystemService(LauncherApps::class.java)
            val activities = launcherApps?.getActivityList(componentName.packageName, userHandle).orEmpty()
            val match = activities.firstOrNull { it.componentName == componentName } ?: activities.firstOrNull()
            match?.getBadgedIcon(context.resources.displayMetrics.densityDpi)
                ?: context.packageManager.getActivityIcon(componentName)
        }.getOrNull()
    }

    private fun parseAppFilter(res: Resources, pkg: String): Map<String, String> {
        val map = HashMap<String, String>(512)
        val xmlId = res.getIdentifier("appfilter", "xml", pkg)
        if (xmlId != 0) {
            val parser = res.getXml(xmlId)
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "item") {
                    val comp = parser.getAttributeValue(null, "component")
                    val drawable = parser.getAttributeValue(null, "drawable")
                    if (!comp.isNullOrBlank() && !drawable.isNullOrBlank()) {
                        map[comp] = drawable
                    }
                }
                event = parser.next()
            }
            parser.close()
        }
        return map
    }

    private enum class ThemeIconArtStyle {
        SWISS_GLASS,      // Lucian Lab: frosted smoked glass + 45° sheen + Swiss corner ticks
        AMOLED_NEON,      // Pure Black: pitch #000000 core + double glowing OLED neon rim
        NORDIC_PEBBLE,    // Nordic: soft frosted glacier pebble + top ice-rim highlight
        TOKYO_CYBER,      // Tokyo Night: chamfered cut-corner badge + violet/cyan neon gradient + CRT lines
        SNOW_CERAMIC,     // Snow White: tactile porcelain tile + soft recessed shadow + cobalt pip
        SEPIA_BOOKPLATE,  // Paper Sepia: warm parchment + fountain-pen double frame
        TONAL_GRADIENT    // Forest, Ocean, Sunset, Rose, Cyber Mint, Material You
    }

    private data class ThemeIconPalette(
        val bgTop: Int,
        val bgBottom: Int,
        val borderStart: Int,
        val borderEnd: Int,
        val glyphTint: Int,
        val accentDot: Int,
        val isLightBg: Boolean,
        val artStyle: ThemeIconArtStyle,
        val glyphSaturation: Float = 0.22f
    )

    private fun paletteFor(preset: FlowThemePreset): ThemeIconPalette = when (preset) {
        FlowThemePreset.LUCIAN_LAB -> ThemeIconPalette(
            bgTop = Color.parseColor("#EB1D2433"),
            bgBottom = Color.parseColor("#F00C1018"),
            borderStart = Color.parseColor("#9990CAF9"),
            borderEnd = Color.parseColor("#26FFFFFF"),
            glyphTint = Color.parseColor("#F8FAFC"),
            accentDot = Color.parseColor("#90CAF9"),
            isLightBg = false,
            artStyle = ThemeIconArtStyle.SWISS_GLASS,
            glyphSaturation = 0.15f
        )
        FlowThemePreset.PURE_BLACK -> ThemeIconPalette(
            bgTop = Color.parseColor("#FF000000"),
            bgBottom = Color.parseColor("#FF040507"),
            borderStart = Color.parseColor("#FF64B5F6"),
            borderEnd = Color.parseColor("#AAFFFFFF"),
            glyphTint = Color.parseColor("#FFFFFF"),
            accentDot = Color.parseColor("#64B5F6"),
            isLightBg = false,
            artStyle = ThemeIconArtStyle.AMOLED_NEON,
            glyphSaturation = 0.05f
        )
        FlowThemePreset.NORDIC -> ThemeIconPalette(
            bgTop = Color.parseColor("#EB2F4156"),
            bgBottom = Color.parseColor("#F21A2433"),
            borderStart = Color.parseColor("#B3A3E4D7"),
            borderEnd = Color.parseColor("#4488C0D0"),
            glyphTint = Color.parseColor("#E6F7FA"),
            accentDot = Color.parseColor("#88C0D0"),
            isLightBg = false,
            artStyle = ThemeIconArtStyle.NORDIC_PEBBLE,
            glyphSaturation = 0.28f
        )
        FlowThemePreset.TOKYO_NIGHT -> ThemeIconPalette(
            bgTop = Color.parseColor("#F02A144D"),
            bgBottom = Color.parseColor("#F5101326"),
            borderStart = Color.parseColor("#FFFF2E97"),
            borderEnd = Color.parseColor("#FF00F0FF"),
            glyphTint = Color.parseColor("#F3E8FF"),
            accentDot = Color.parseColor("#00F0FF"),
            isLightBg = false,
            artStyle = ThemeIconArtStyle.TOKYO_CYBER,
            glyphSaturation = 0.45f
        )
        FlowThemePreset.SNOW_WHITE -> ThemeIconPalette(
            bgTop = Color.parseColor("#FFFFFFFF"),
            bgBottom = Color.parseColor("#FFE8EEF5"),
            borderStart = Color.parseColor("#FFFFFFFF"),
            borderEnd = Color.parseColor("#400F172A"),
            glyphTint = Color.parseColor("#0F172A"),
            accentDot = Color.parseColor("#2563EB"),
            isLightBg = true,
            artStyle = ThemeIconArtStyle.SNOW_CERAMIC,
            glyphSaturation = 0.55f
        )
        FlowThemePreset.PAPER_SEPIA -> ThemeIconPalette(
            bgTop = Color.parseColor("#FFF8F2E6"),
            bgBottom = Color.parseColor("#FFEADCC4"),
            borderStart = Color.parseColor("#CCB45309"),
            borderEnd = Color.parseColor("#8878350F"),
            glyphTint = Color.parseColor("#3B2412"),
            accentDot = Color.parseColor("#B45309"),
            isLightBg = true,
            artStyle = ThemeIconArtStyle.SEPIA_BOOKPLATE,
            glyphSaturation = 0.20f
        )
        FlowThemePreset.FOREST -> ThemeIconPalette(
            bgTop = Color.parseColor("#EB163A2A"),
            bgBottom = Color.parseColor("#F5081711"),
            borderStart = Color.parseColor("#CC6EE7B7"),
            borderEnd = Color.parseColor("#4434D399"),
            glyphTint = Color.parseColor("#ECFDF5"),
            accentDot = Color.parseColor("#6EE7B7"),
            isLightBg = false,
            artStyle = ThemeIconArtStyle.TONAL_GRADIENT,
            glyphSaturation = 0.35f
        )
        FlowThemePreset.OCEAN -> ThemeIconPalette(
            bgTop = Color.parseColor("#EB0F3454"),
            bgBottom = Color.parseColor("#F5071524"),
            borderStart = Color.parseColor("#CC38BDF8"),
            borderEnd = Color.parseColor("#440284C7"),
            glyphTint = Color.parseColor("#F0F9FF"),
            accentDot = Color.parseColor("#38BDF8"),
            isLightBg = false,
            artStyle = ThemeIconArtStyle.TONAL_GRADIENT,
            glyphSaturation = 0.35f
        )
        FlowThemePreset.SUNSET_AMBER -> ThemeIconPalette(
            bgTop = Color.parseColor("#EB422111"),
            bgBottom = Color.parseColor("#F5170D08"),
            borderStart = Color.parseColor("#CCFFB74D"),
            borderEnd = Color.parseColor("#55FF7043"),
            glyphTint = Color.parseColor("#FFF8EE"),
            accentDot = Color.parseColor("#FFB74D"),
            isLightBg = false,
            artStyle = ThemeIconArtStyle.TONAL_GRADIENT,
            glyphSaturation = 0.40f
        )
        FlowThemePreset.ROSE_VELVET -> ThemeIconPalette(
            bgTop = Color.parseColor("#EB42182B"),
            bgBottom = Color.parseColor("#F5170A10"),
            borderStart = Color.parseColor("#CCF48FB1"),
            borderEnd = Color.parseColor("#55EC407A"),
            glyphTint = Color.parseColor("#FFF1F6"),
            accentDot = Color.parseColor("#F48FB1"),
            isLightBg = false,
            artStyle = ThemeIconArtStyle.TONAL_GRADIENT,
            glyphSaturation = 0.38f
        )
        FlowThemePreset.CYBER_MINT -> ThemeIconPalette(
            bgTop = Color.parseColor("#EB0F2E2A"),
            bgBottom = Color.parseColor("#F5071211"),
            borderStart = Color.parseColor("#FF2DD4BF"),
            borderEnd = Color.parseColor("#660D9488"),
            glyphTint = Color.parseColor("#CCFBF1"),
            accentDot = Color.parseColor("#2DD4BF"),
            isLightBg = false,
            artStyle = ThemeIconArtStyle.TOKYO_CYBER,
            glyphSaturation = 0.30f
        )
        else -> ThemeIconPalette(
            bgTop = Color.parseColor("#EB252C3B"),
            bgBottom = Color.parseColor("#F0131720"),
            borderStart = Color.parseColor("#99A8C7FA"),
            borderEnd = Color.parseColor("#33A8C7FA"),
            glyphTint = Color.parseColor("#F1F5F9"),
            accentDot = Color.parseColor("#A8C7FA"),
            isLightBg = false,
            artStyle = ThemeIconArtStyle.TONAL_GRADIENT,
            glyphSaturation = 0.30f
        )
    }

    private fun buildThemeShapePath(rect: RectF, sizePx: Int, artStyle: ThemeIconArtStyle): Path {
        // Tokyo Night & Cyber Mint get a signature chamfered cut-corner cyber silhouette unless user forced Circle
        if (artStyle == ThemeIconArtStyle.TOKYO_CYBER && activeIconShape != IconShapeOption.CIRCLE) {
            val cut = sizePx * 0.22f
            return Path().apply {
                moveTo(rect.left + sizePx * 0.08f, rect.top)
                lineTo(rect.right - cut, rect.top)
                lineTo(rect.right, rect.top + cut)
                lineTo(rect.right, rect.bottom - sizePx * 0.08f)
                lineTo(rect.right - sizePx * 0.08f, rect.bottom)
                lineTo(rect.left + cut, rect.bottom)
                lineTo(rect.left, rect.bottom - cut)
                lineTo(rect.left, rect.top + sizePx * 0.08f)
                close()
            }
        }
        // Nordic gets an organic soft pebble / circle silhouette by default
        if (artStyle == ThemeIconArtStyle.NORDIC_PEBBLE && activeIconShape == IconShapeOption.SQUIRCLE) {
            return Path().apply { addOval(rect, Path.Direction.CW) }
        }
        return buildShapePath(rect, sizePx)
    }

    private fun buildShapePath(rect: RectF, sizePx: Int): Path {
        val path = Path()
        when (activeIconShape) {
            IconShapeOption.CIRCLE -> path.addOval(rect, Path.Direction.CW)
            IconShapeOption.SQUIRCLE -> {
                val r = sizePx * 0.28f
                path.addRoundRect(rect, r, r, Path.Direction.CW)
            }
            IconShapeOption.ROUNDED_SQUARE -> {
                val r = sizePx * 0.18f
                path.addRoundRect(rect, r, r, Path.Direction.CW)
            }
            IconShapeOption.SYSTEM -> {
                val r = sizePx * 0.24f
                path.addRoundRect(rect, r, r, Path.Direction.CW)
            }
        }
        return path
    }

    private fun drawableToBitmap(drawable: Drawable, packageName: String, sizePx: Int): Bitmap {
        if (useThemeIcons && activeIconPackPackage.isBlank()) {
            return renderThemedCustomIcon(drawable, packageName, sizePx)
        }

        val raw = if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width == sizePx && src.height == sizePx) src
            else Bitmap.createScaledBitmap(src, sizePx, sizePx, true)
        } else {
            Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).also { bmp ->
                val c = Canvas(bmp)
                drawable.setBounds(0, 0, c.width, c.height)
                drawable.draw(c)
            }
        }

        // Pre-clip icon shape once on IO thread so LazyColumn never runs GPU clip paths during scroll!
        if (activeIconShape == IconShapeOption.SYSTEM) return raw

        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        canvas.drawPath(buildShapePath(rect, sizePx), paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(raw, 0f, 0f, paint)
        return out
    }

    /**
     * Renders a genuinely creative, theme-signature icon for every curated theme:
     * - Lucian Lab: Frosted Swiss glass + diagonal sheen + corner registration ticks
     * - Pure AMOLED: Pitch-black OLED core + glowing neon double rim
     * - Nordic Frost: Soft arctic glacier pebble + top ice specular arc
     * - Tokyo Night: Chamfered cut-corner cyber tile + violet/cyan neon border + subtle scanlines
     * - Snow White: Porcelain ceramic tile + subtle bevel + cobalt indicator pip
     * - Paper Sepia: Warm bookplate parchment + double fountain-pen frame
     */
    private fun renderThemedCustomIcon(drawable: Drawable, packageName: String, sizePx: Int): Bitmap {
        val palette = paletteFor(activeThemePreset)
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val padOuter = (sizePx * 0.03f).coerceAtLeast(1.5f)
        val rect = RectF(padOuter, padOuter, sizePx - padOuter, sizePx - padOuter)
        val shapePath = buildThemeShapePath(rect, sizePx, palette.artStyle)

        // 1. Background surface according to SmartIconStyle + Theme Art Style
        when (activeIconStyle) {
            SmartIconStyle.MONOCHROME -> {
                // Pure floating glyph with zero container box (stark minimalist)
            }
            SmartIconStyle.OUTLINE -> {
                val tintBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(36, Color.red(palette.bgTop), Color.green(palette.bgTop), Color.blue(palette.bgTop))
                    style = Paint.Style.FILL
                }
                canvas.drawPath(shapePath, tintBg)
            }
            SmartIconStyle.MATERIAL_YOU -> {
                val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                        Color.argb(235, Color.red(palette.accentDot), Color.green(palette.accentDot), Color.blue(palette.accentDot)),
                        Color.argb(215, Color.red(palette.borderStart), Color.green(palette.borderStart), Color.blue(palette.borderStart)),
                        Shader.TileMode.CLAMP
                    )
                    style = Paint.Style.FILL
                }
                canvas.drawPath(shapePath, pillPaint)
            }
            SmartIconStyle.GLASS -> {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                        palette.bgTop,
                        palette.bgBottom,
                        Shader.TileMode.CLAMP
                    )
                    style = Paint.Style.FILL
                }
                canvas.drawPath(shapePath, bgPaint)

                // Theme-specific surface artistry inside the clipped tile
                val saveBg = canvas.save()
                canvas.clipPath(shapePath)
                when (palette.artStyle) {
                    ThemeIconArtStyle.SWISS_GLASS -> {
                        // Diagonal frosted glass sheen
                        val sheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = LinearGradient(
                                0f, 0f, sizePx * 0.7f, sizePx * 0.7f,
                                Color.argb(42, 255, 255, 255),
                                Color.TRANSPARENT,
                                Shader.TileMode.CLAMP
                            )
                        }
                        canvas.drawRect(rect, sheen)
                    }
                    ThemeIconArtStyle.NORDIC_PEBBLE -> {
                        // Top arctic ice-light radial bloom
                        val bloom = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = RadialGradient(
                                sizePx * 0.5f, sizePx * 0.12f, sizePx * 0.65f,
                                Color.argb(65, 163, 228, 215),
                                Color.TRANSPARENT,
                                Shader.TileMode.CLAMP
                            )
                        }
                        canvas.drawRect(rect, bloom)
                    }
                    ThemeIconArtStyle.TOKYO_CYBER -> {
                        // Subtle cyberpunk CRT horizontal scanlines + neon corner glow
                        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = RadialGradient(
                                sizePx * 0.85f, sizePx * 0.15f, sizePx * 0.75f,
                                Color.argb(72, 255, 46, 151),
                                Color.TRANSPARENT,
                                Shader.TileMode.CLAMP
                            )
                        }
                        canvas.drawRect(rect, glow)
                        val scanPaint = Paint().apply {
                            color = Color.argb(26, 0, 240, 255)
                            strokeWidth = 1f
                        }
                        var y = padOuter + 4f
                        while (y < sizePx - padOuter) {
                            canvas.drawLine(padOuter, y, sizePx - padOuter, y, scanPaint)
                            y += 6f
                        }
                    }
                    ThemeIconArtStyle.AMOLED_NEON -> {
                        // Subtle center-bottom neon underglow inside pitch black
                        val underglow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = RadialGradient(
                                sizePx * 0.5f, sizePx * 0.92f, sizePx * 0.6f,
                                Color.argb(55, 100, 181, 246),
                                Color.TRANSPARENT,
                                Shader.TileMode.CLAMP
                            )
                        }
                        canvas.drawRect(rect, underglow)
                    }
                    ThemeIconArtStyle.SNOW_CERAMIC -> {
                        // Tactile ceramic top highlight
                        val highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = LinearGradient(
                                0f, 0f, 0f, sizePx * 0.45f,
                                Color.argb(180, 255, 255, 255),
                                Color.TRANSPARENT,
                                Shader.TileMode.CLAMP
                            )
                        }
                        canvas.drawRect(rect, highlight)
                    }
                    else -> Unit
                }
                canvas.restoreToCount(saveBg)
            }
        }

        // 2. Extract foreground glyph and style with high contrast
        val save = canvas.save()
        if (activeIconStyle != SmartIconStyle.MONOCHROME) {
            canvas.clipPath(shapePath)
        }

        val effectiveGlyphTint = when {
            activeIconStyle == SmartIconStyle.MATERIAL_YOU -> Color.parseColor("#0B1018")
            activeIconStyle == SmartIconStyle.MONOCHROME -> palette.accentDot
            else -> palette.glyphTint
        }

        val lawnVectorResId = LawniconsCatalog.resolveVectorIcon(packageName)
        val lawnDrawable: Drawable? = lawnVectorResId?.let { resId ->
            runCatching { ContextCompat.getDrawable(context, resId)?.mutate() }.getOrNull()
        }

        val monoDrawable: Drawable? = if (lawnDrawable == null &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            drawable is AdaptiveIconDrawable
        ) {
            drawable.monochrome
        } else null

        if (lawnDrawable != null) {
            // Priority 1: Crisp hand-crafted Apache-2.0 Lawnicons vector glyph!
            val pad = if (activeIconStyle == SmartIconStyle.MONOCHROME) (sizePx * 0.08f).toInt() else (sizePx * 0.21f).toInt()
            lawnDrawable.setBounds(pad, pad, sizePx - pad, sizePx - pad)
            lawnDrawable.colorFilter = PorterDuffColorFilter(effectiveGlyphTint, PorterDuff.Mode.SRC_IN)
            lawnDrawable.draw(canvas)
        } else if (monoDrawable != null) {
            // Priority 2: Official Android 13+ adaptive monochrome vector layer
            val pad = (sizePx * 0.14f).toInt()
            val monoMut = monoDrawable.mutate()
            monoMut.setBounds(pad, pad, sizePx - pad, sizePx - pad)
            monoMut.colorFilter = PorterDuffColorFilter(effectiveGlyphTint, PorterDuff.Mode.SRC_IN)
            monoMut.draw(canvas)
        } else {
            // Priority 3: Keep original app icon CRISP & readable (never muddy it with heavy tint!)
            val inset = if (drawable is AdaptiveIconDrawable) (sizePx * 0.08f).toInt() else (sizePx * 0.16f).toInt()
            if (activeIconStyle == SmartIconStyle.MONOCHROME) {
                val fgBmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val fc = Canvas(fgBmp)
                val src = if (drawable is AdaptiveIconDrawable && drawable.foreground != null) drawable.foreground else drawable
                src.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                src.draw(fc)
                val cm = ColorMatrix().apply { setSaturation(0f) }
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { colorFilter = ColorMatrixColorFilter(cm) }
                canvas.drawBitmap(fgBmp, 0f, 0f, paint)
                fgBmp.recycle()
            } else {
                drawable.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                drawable.draw(canvas)
            }
        }
        canvas.restoreToCount(save)

        // 3. Draw theme-signature borders & architectural details
        if (activeIconStyle == SmartIconStyle.GLASS || activeIconStyle == SmartIconStyle.OUTLINE) {
            val strokeW = if (activeIconStyle == SmartIconStyle.OUTLINE) {
                (sizePx * 0.048f).coerceAtLeast(2.2f)
            } else {
                (sizePx * 0.032f).coerceAtLeast(1.6f)
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                    palette.borderStart,
                    palette.borderEnd,
                    Shader.TileMode.CLAMP
                )
                style = Paint.Style.STROKE
                strokeWidth = strokeW
            }
            canvas.drawPath(shapePath, borderPaint)

            // Signature micro-details unique to each theme!
            when (palette.artStyle) {
                ThemeIconArtStyle.SWISS_GLASS -> {
                    // Precision Swiss registration accent dot in bottom-right
                    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.accentDot
                        style = Paint.Style.FILL
                    }
                    canvas.drawCircle(sizePx * 0.80f, sizePx * 0.80f, (sizePx * 0.042f).coerceAtLeast(2f), dotPaint)
                }
                ThemeIconArtStyle.AMOLED_NEON -> {
                    // Crisp inner secondary hairline ring for OLED depth
                    val innerRect = RectF(padOuter + 3f, padOuter + 3f, sizePx - padOuter - 3f, sizePx - padOuter - 3f)
                    val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(75, 255, 255, 255)
                        style = Paint.Style.STROKE
                        strokeWidth = 1f
                    }
                    canvas.drawPath(buildThemeShapePath(innerRect, sizePx, palette.artStyle), innerPaint)
                }
                ThemeIconArtStyle.SNOW_CERAMIC -> {
                    // Minimal cobalt ceramic pip at bottom-center
                    val pipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.accentDot
                        style = Paint.Style.FILL
                    }
                    canvas.drawCircle(sizePx * 0.50f, sizePx * 0.86f, (sizePx * 0.036f).coerceAtLeast(1.8f), pipPaint)
                }
                ThemeIconArtStyle.SEPIA_BOOKPLATE -> {
                    // Inner vintage bookplate double frame
                    val innerRect = RectF(padOuter + 3.5f, padOuter + 3.5f, sizePx - padOuter - 3.5f, sizePx - padOuter - 3.5f)
                    val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.borderEnd
                        style = Paint.Style.STROKE
                        strokeWidth = 1f
                    }
                    canvas.drawPath(buildThemeShapePath(innerRect, sizePx, palette.artStyle), innerPaint)
                }
                else -> Unit
            }
        }

        return out
    }
}
