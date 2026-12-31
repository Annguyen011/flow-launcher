package com.flow.launcher

import android.app.Application
import com.flow.launcher.core.platform.AppIconCache
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class FlowLauncherApp : Application() {

    @Inject
    lateinit var iconCache: AppIconCache

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (::iconCache.isInitialized) {
            iconCache.onTrimMemory(level)
        }
    }
}
