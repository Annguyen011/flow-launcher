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
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.UserHandle
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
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
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
            clear()
        } else if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            bitmapCache.trimToSize(64)
            composeCache.trimToSize(64)
        }
    }

    fun clear() {
        bitmapCache.evictAll()
        composeCache.evictAll()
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

            val bmp = drawable?.let { drawableToBitmap(it, targetSizePx) }
            if (bmp != null) {
                bitmapCache.put(cacheKey, bmp)
                composeCache.put(cacheKey, bmp.asImageBitmap())
            }
            bmp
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

    private data class ThemeIconPalette(
        val bgColor: Int,
        val borderColor: Int,
        val glyphTint: Int,
        val isLightBg: Boolean
    )

    private fun paletteFor(preset: FlowThemePreset): ThemeIconPalette = when (preset) {
        FlowThemePreset.LUCIAN_LAB -> ThemeIconPalette(
            bgColor = Color.parseColor("#E6141821"),
            borderColor = Color.parseColor("#5590CAF9"),
            glyphTint = Color.parseColor("#F1F5F9"),
            isLightBg = false
        )
        FlowThemePreset.PURE_BLACK -> ThemeIconPalette(
            bgColor = Color.parseColor("#F008090C"),
            borderColor = Color.parseColor("#6664B5F6"),
            glyphTint = Color.parseColor("#E0F2FE"),
            isLightBg = false
        )
        FlowThemePreset.NORDIC -> ThemeIconPalette(
            bgColor = Color.parseColor("#E61C2432"),
            borderColor = Color.parseColor("#5988C0D0"),
            glyphTint = Color.parseColor("#DCEFF5"),
            isLightBg = false
        )
        FlowThemePreset.TOKYO_NIGHT -> ThemeIconPalette(
            bgColor = Color.parseColor("#E6181B30"),
            borderColor = Color.parseColor("#6B9D7CD8"),
            glyphTint = Color.parseColor("#E9DDFF"),
            isLightBg = false
        )
        FlowThemePreset.SNOW_WHITE, FlowThemePreset.PAPER_SEPIA -> ThemeIconPalette(
            bgColor = Color.parseColor("#F2FFFFFF"),
            borderColor = Color.parseColor("#330F172A"),
            glyphTint = Color.parseColor("#1E293B"),
            isLightBg = true
        )
        else -> ThemeIconPalette(
            bgColor = Color.parseColor("#E6141821"),
            borderColor = Color.parseColor("#5590CAF9"),
            glyphTint = Color.parseColor("#F1F5F9"),
            isLightBg = false
        )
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

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (useThemeIcons && activeIconPackPackage.isBlank()) {
            return renderThemedCustomIcon(drawable, sizePx)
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
     * Renders a unified, crisp custom-themed icon matching the active theme palette
     * (themed surface + subtle hairline border + monochrome/tinted app glyph).
     * Runs once on IO thread so LazyColumn scrolling stays 60fps with zero GPU overhead.
     */
    private fun renderThemedCustomIcon(drawable: Drawable, sizePx: Int): Bitmap {
        val palette = paletteFor(activeThemePreset)
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val rect = RectF(1f, 1f, sizePx - 1f, sizePx - 1f)
        val shapePath = buildShapePath(rect, sizePx)

        // 1. Draw themed custom icon background according to SmartIconStyle
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when (activeIconStyle) {
                SmartIconStyle.GLASS -> palette.bgColor
                SmartIconStyle.MONOCHROME -> Color.TRANSPARENT
                SmartIconStyle.OUTLINE -> Color.argb(38, Color.red(palette.bgColor), Color.green(palette.bgColor), Color.blue(palette.bgColor))
                SmartIconStyle.MATERIAL_YOU -> Color.argb(235, Color.red(palette.borderColor), Color.green(palette.borderColor), Color.blue(palette.borderColor))
            }
            style = Paint.Style.FILL
        }
        if (activeIconStyle != SmartIconStyle.MONOCHROME) {
            canvas.drawPath(shapePath, bgPaint)
        }

        // 2. Extract best foreground glyph layer (Android 13+ monochrome > Adaptive foreground > legacy)
        val save = canvas.save()
        canvas.clipPath(shapePath)

        val monoDrawable: Drawable? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            drawable is AdaptiveIconDrawable
        ) {
            drawable.monochrome
        } else null

        if (monoDrawable != null) {
            val glyphBmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val gc = Canvas(glyphBmp)
            val pad = (sizePx * 0.10f).toInt()
            monoDrawable.setBounds(pad, pad, sizePx - pad, sizePx - pad)
            monoDrawable.draw(gc)

            val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = PorterDuffColorFilter(palette.glyphTint, PorterDuff.Mode.SRC_IN)
            }
            canvas.drawBitmap(glyphBmp, 0f, 0f, tintPaint)
            glyphBmp.recycle()
        } else {
            val fgDrawable: Drawable = if (drawable is AdaptiveIconDrawable && drawable.foreground != null) {
                drawable.foreground
            } else {
                drawable
            }
            val fgBmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val fc = Canvas(fgBmp)
            val inset = if (drawable is AdaptiveIconDrawable) (sizePx * 0.04f).toInt() else (sizePx * 0.18f).toInt()
            fgDrawable.setBounds(inset, inset, sizePx - inset, sizePx - inset)
            fgDrawable.draw(fc)

            // Elegant duotone-monochrome filter preserving icon clarity and contrast
            val r = Color.red(palette.glyphTint) / 255f
            val g = Color.green(palette.glyphTint) / 255f
            val b = Color.blue(palette.glyphTint) / 255f
            val cm = ColorMatrix().apply { setSaturation(0.18f) }
            val tintMatrix = if (palette.isLightBg) {
                ColorMatrix(
                    floatArrayOf(
                        r * 0.75f, 0f, 0f, 0f, 15f,
                        0f, g * 0.75f, 0f, 0f, 15f,
                        0f, 0f, b * 0.75f, 0f, 20f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            } else {
                ColorMatrix(
                    floatArrayOf(
                        r * 0.92f, 0f, 0f, 0f, 38f,
                        0f, g * 0.92f, 0f, 0f, 40f,
                        0f, 0f, b * 0.95f, 0f, 46f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            cm.postConcat(tintMatrix)
            val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(cm)
            }
            canvas.drawBitmap(fgBmp, 0f, 0f, glyphPaint)
            fgBmp.recycle()
        }
        canvas.restoreToCount(save)

        // 3. Draw border according to SmartIconStyle
        if (activeIconStyle == SmartIconStyle.GLASS || activeIconStyle == SmartIconStyle.OUTLINE) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (activeIconStyle == SmartIconStyle.OUTLINE) palette.glyphTint else palette.borderColor
                style = Paint.Style.STROKE
                strokeWidth = if (activeIconStyle == SmartIconStyle.OUTLINE) {
                    (sizePx * 0.045f).coerceAtLeast(2f)
                } else {
                    (sizePx * 0.028f).coerceAtLeast(1.5f)
                }
            }
            canvas.drawPath(shapePath, borderPaint)
        }

        return out
    }
}
