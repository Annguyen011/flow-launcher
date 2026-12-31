package com.flow.launcher.core.platform

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Observes system wallpaper brightness hints (API 27+) so Flow Launcher can automatically
 * adapt text legibility and scrim contrast over the user's wallpaper.
 */
@Singleton
class WallpaperContrastHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val _isWallpaperDark = MutableStateFlow(true)
    val isWallpaperDark: StateFlow<Boolean> = _isWallpaperDark.asStateFlow()

    fun refresh() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            val colors = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            if (colors != null) {
                updateFromColors(colors)
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O_MR1)
    private fun updateFromColors(colors: WallpaperColors) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val supportsDarkText = (colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
            _isWallpaperDark.value = !supportsDarkText
        } else {
            val primary = colors.primaryColor
            val luminance = 0.299 * primary.red() + 0.587 * primary.green() + 0.114 * primary.blue()
            _isWallpaperDark.value = luminance < 0.6
        }
    }
}
