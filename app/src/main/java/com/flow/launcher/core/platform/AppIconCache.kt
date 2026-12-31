package com.flow.launcher.core.platform

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.UserHandle
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.flow.launcher.core.preferences.IconShapeOption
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
    // 240 icons at 72x72 ARGB_8888 = ~4.8MB max: fits every installed app in RAM for 0ms scroll jank
    private val maxEntries = 240
    private val cache = object : LruCache<String, ImageBitmap>(maxEntries) {}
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

    fun getCached(key: String): ImageBitmap? = cache.get(key)

    fun setIconShape(shape: IconShapeOption) {
        if (activeIconShape != shape) {
            activeIconShape = shape
            cache.evictAll()
        }
    }

    fun clear() {
        cache.evictAll()
    }

    suspend fun setIconPack(packageName: String) = withContext(Dispatchers.IO) {
        if (activeIconPackPackage == packageName) return@withContext
        activeIconPackPackage = packageName
        cache.evictAll()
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

    suspend fun loadIcon(
        cacheKey: String,
        componentName: ComponentName,
        userHandle: UserHandle,
        customIconPackage: String? = null,
        customIconDrawable: String? = null,
        targetSizePx: Int = 72
    ): ImageBitmap? {
        cache.get(cacheKey)?.let { return it }

        return withContext(iconDispatcher) {
            cache.get(cacheKey)?.let { return@withContext it }

            val drawable: Drawable? = loadCustomDrawable(customIconPackage, customIconDrawable)
                ?: loadFromActiveIconPack(componentName)
                ?: loadFromLauncherApps(componentName, userHandle)

            val bitmap = drawable?.let { drawableToBitmap(it, targetSizePx) }?.asImageBitmap()
            if (bitmap != null) {
                cache.put(cacheKey, bitmap)
            }
            bitmap
        }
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

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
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
            IconShapeOption.SYSTEM -> path.addRect(rect, Path.Direction.CW)
        }
        canvas.drawPath(path, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(raw, 0f, 0f, paint)
        return out
    }
}
