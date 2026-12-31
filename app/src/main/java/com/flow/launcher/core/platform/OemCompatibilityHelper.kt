package com.flow.launcher.core.platform

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowManager

enum class OemFamily {
    OPPO_REALME,
    TRANSSION_ITEL,
    XIAOMI,
    SAMSUNG,
    VIVO,
    GENERIC
}

data class DeviceDiagnostics(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val sdkInt: Int,
    val totalRamMb: Int,
    val isLowRamTier: Boolean,
    val refreshRateHz: Int,
    val oemFamily: OemFamily,
    val isIgnoringBatteryOptimizations: Boolean
)

/**
 * Universal OEM compatibility & low-end/90Hz performance helper.
 * Tuned specifically for OPPO (ColorOS / Android 9+), itel P55s / Tecno / Infinix (Transsion itelOS/HiOS 90Hz),
 * Xiaomi (MIUI/HyperOS), Samsung (One UI), Realme, and Vivo — using 100% public, Google Play-compliant APIs.
 */
object OemCompatibilityHelper {

    fun detectOemFamily(manufacturer: String = Build.MANUFACTURER, brand: String = Build.BRAND): OemFamily {
        val m = "${manufacturer.lowercase()} ${brand.lowercase()}"
        return when {
            m.contains("itel") || m.contains("tecno") || m.contains("infinix") || m.contains("transsion") ->
                OemFamily.TRANSSION_ITEL
            m.contains("oppo") || m.contains("realme") || m.contains("oneplus") ->
                OemFamily.OPPO_REALME
            m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") ->
                OemFamily.XIAOMI
            m.contains("samsung") ->
                OemFamily.SAMSUNG
            m.contains("vivo") || m.contains("iqoo") ->
                OemFamily.VIVO
            else -> OemFamily.GENERIC
        }
    }

    fun collectDiagnostics(context: Context): DeviceDiagnostics {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamMb = (memInfo.totalMem / (1024L * 1024L)).toInt().coerceAtLeast(0)
        val isLowRam = (am?.isLowRamDevice == true) || (totalRamMb in 1..4300)

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val ignoringBattery = pm?.isIgnoringBatteryOptimizations(context.packageName) == true

        val refreshHz = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display?.refreshRate?.toInt() ?: 60
            } else {
                @Suppress("DEPRECATION")
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                @Suppress("DEPRECATION")
                wm?.defaultDisplay?.refreshRate?.toInt() ?: 60
            }
        }.getOrDefault(60)

        return DeviceDiagnostics(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            totalRamMb = totalRamMb,
            isLowRamTier = isLowRam,
            refreshRateHz = refreshHz,
            oemFamily = detectOemFamily(),
            isIgnoringBatteryOptimizations = ignoringBattery
        )
    }

    fun oemOptimizationTip(family: OemFamily, isVi: Boolean): String = when (family) {
        OemFamily.TRANSSION_ITEL -> if (isVi) {
            "itelOS / Transsion (itel P55s): Mở cài đặt Pin → Không hạn chế & cho phép Tự khởi chạy trong Phone Master để giữ mượt 90Hz."
        } else {
            "itelOS / Transsion: Set Battery to Unrestricted & allow Auto-Start in Phone Master for smooth 90Hz stability."
        }
        OemFamily.OPPO_REALME -> if (isVi) {
            "OPPO / ColorOS: Bật 'Cho phép chạy nền' và tắt 'Tối ưu hóa pin' để không bị tải lại màn hình chính."
        } else {
            "OPPO / ColorOS: Allow background activity and disable battery optimization to prevent launcher reloads."
        }
        OemFamily.XIAOMI -> if (isVi) {
            "Xiaomi / HyperOS: Bật Tự khởi chạy (Autostart) và đặt Tiết kiệm pin = Không hạn chế."
        } else {
            "Xiaomi / HyperOS: Enable Autostart and set Battery Saver to No restrictions."
        }
        OemFamily.SAMSUNG -> if (isVi) {
            "Samsung One UI: Đặt Pin → Không giới hạn để Flow Launcher phản hồi tức thì."
        } else {
            "Samsung One UI: Set Battery to Unrestricted for instant Home responsiveness."
        }
        OemFamily.VIVO -> if (isVi) {
            "Vivo FuntouchOS: Bật tiêu thụ điện nền cao cho Flow Launcher để tránh bị đóng nền."
        } else {
            "Vivo FuntouchOS: Allow high background power usage for Flow Launcher."
        }
        OemFamily.GENERIC -> if (isVi) {
            "Tắt tối ưu hóa pin cho Flow Launcher để giữ bộ nhớ đệm icon và mở ứng dụng tức thì."
        } else {
            "Disable battery optimization for Flow Launcher to keep icons cached and launches instant."
        }
    }

    /**
     * Opens official Android Battery Optimization Settings (100% Google Play compliant).
     */
    fun openBatteryOptimizationSettings(context: Context) {
        val opened = runCatching {
            context.startActivity(
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        }.getOrDefault(false)

        if (!opened) {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    /**
     * Enables smooth 90Hz/120Hz display mode on Android 11+ devices (e.g. itel P55s 90Hz)
     * when Battery Saver is off, and configures edge-to-edge notch/punch-hole cutout rendering.
     */
    fun configureWindowForDevice(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            activity.window.attributes = activity.window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pm = activity.getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (pm?.isPowerSaveMode == true) return
            runCatching {
                val display = activity.display ?: return
                val current = display.mode
                val bestMode = display.supportedModes
                    .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
                    .maxByOrNull { it.refreshRate }
                if (bestMode != null && bestMode.refreshRate > current.refreshRate) {
                    activity.window.attributes = activity.window.attributes.apply {
                        preferredDisplayModeId = bestMode.modeId
                    }
                }
            }
        }
    }
}
