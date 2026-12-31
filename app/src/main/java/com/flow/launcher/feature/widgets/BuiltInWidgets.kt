package com.flow.launcher.feature.widgets

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.flow.launcher.R
import com.flow.launcher.core.database.WidgetSlotEntity
import com.flow.launcher.core.designsystem.FlowSpacing
import com.flow.launcher.core.designsystem.LocalFlowColors
import com.flow.launcher.core.preferences.ClockStyleOption
import com.flow.launcher.core.preferences.LauncherSettings
import com.flow.launcher.data.widgets.BuiltInWidgetsRepository
import com.flow.launcher.data.widgets.WidgetHostManager
import com.flow.launcher.domain.model.BatteryStatus
import com.flow.launcher.domain.model.CalendarEventItem
import com.flow.launcher.domain.model.MediaPlaybackState
import com.flow.launcher.domain.model.WeatherData
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FlowClockHeader(
    settings: LauncherSettings,
    battery: BatteryStatus,
    weather: WeatherData?,
    calendarEvents: List<CalendarEventItem>,
    mediaState: MediaPlaybackState,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrev: () -> Unit,
    onClockClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val flowColors = LocalFlowColors.current
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Battery-efficient: listens to system ACTION_TIME_TICK (zero background polling)
    DisposableEffect(context) {
        nowMillis = System.currentTimeMillis()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                nowMillis = System.currentTimeMillis()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    // Optional seconds ticker ONLY when showClockSeconds=true AND Activity is actively RESUMED
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(settings.showClockSeconds, lifecycleOwner) {
        if (settings.showClockSeconds) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    nowMillis = System.currentTimeMillis()
                    delay(1_000L)
                }
            }
        }
    }

    val locale = Locale.getDefault()
    val isVi = locale.language.equals("vi", ignoreCase = true)
    val timePattern = when {
        settings.use24HourClock && settings.showClockSeconds -> "HH:mm:ss"
        settings.use24HourClock -> "HH:mm"
        settings.showClockSeconds -> "hh:mm:ss a"
        else -> "hh:mm a"
    }
    val timeText = remember(nowMillis, timePattern) {
        SimpleDateFormat(timePattern, locale).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis, locale) {
        SimpleDateFormat("EEE, d MMM", locale).format(Date(nowMillis)).uppercase(locale)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = FlowSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(FlowSpacing.xs)
    ) {
        if (settings.showClock) {
            when (settings.clockStyle) {
                ClockStyleOption.ANALOG -> {
                    AnalogClockCanvas(
                        timeMillis = nowMillis,
                        modifier = Modifier
                            .size(96.dp)
                            .clickable(onClick = onClockClick)
                    )
                }
                ClockStyleOption.DIGITAL_BOLD -> {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = flowColors.wallpaperTextPrimary,
                        modifier = Modifier.clickable(onClick = onClockClick)
                    )
                }
                ClockStyleOption.DIGITAL_MINIMAL -> {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.displayLarge,
                        color = flowColors.wallpaperTextPrimary,
                        modifier = Modifier.clickable(onClick = onClockClick)
                    )
                }
            }
        }

        // Lucian.lab Editorial Date + Battery + Weather compact status line
        if (!settings.ultraMinimalMode && (settings.showDate || settings.showBatteryWidget || settings.showWeatherWidget)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(FlowSpacing.sm),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (settings.showDate) {
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = flowColors.wallpaperTextSecondary
                    )
                }

                if (settings.showBatteryWidget) {
                    if (settings.showDate) {
                        Text("·", color = flowColors.wallpaperTextSecondary.copy(alpha = 0.5f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (battery.isCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
                            contentDescription = null,
                            tint = flowColors.wallpaperTextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "${battery.percent}%",
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                            color = flowColors.wallpaperTextSecondary
                        )
                    }
                }

                if (settings.showWeatherWidget) {
                    Text("·", color = flowColors.wallpaperTextSecondary.copy(alpha = 0.5f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.WbCloudy,
                            contentDescription = null,
                            tint = flowColors.wallpaperTextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        val weatherText = if (weather != null) {
                            val label = BuiltInWidgetsRepository.weatherCodeLabel(weather.weatherCode, isVi)
                            "${weather.temperatureC.toInt()}° $label"
                        } else {
                            stringResource(R.string.weather_unavailable)
                        }
                        Text(
                            text = weatherText,
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.6.sp),
                            color = flowColors.wallpaperTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Lucian.lab Hardware Telemetry Pill (RAM, Storage, Battery Temp, Network)
        if (!settings.ultraMinimalMode && settings.showSystemStatsBar &&
            (settings.showRamStat || settings.showStorageStat || settings.showBatteryTempStat || settings.showNetworkStat)
        ) {
            SystemTelemetryStrip(
                showRam = settings.showRamStat,
                showStorage = settings.showStorageStat,
                showTemp = settings.showBatteryTempStat,
                showNetwork = settings.showNetworkStat,
                isVi = isVi
            )
        }

        // Calendar widget
        if (!settings.ultraMinimalMode && settings.showCalendarWidget && calendarEvents.isNotEmpty()) {
            Spacer(modifier = Modifier.height(FlowSpacing.xs))
            val event = calendarEvents.first()
            val timeFmt = SimpleDateFormat(if (settings.use24HourClock) "HH:mm" else "hh:mm a", locale)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(FlowSpacing.sm))
                Text(
                    text = if (event.isAllDay) event.title else "${timeFmt.format(Date(event.startMillis))} · ${event.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = flowColors.wallpaperTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Music widget (Lucian.lab hairline glass pill)
        if (!settings.ultraMinimalMode && settings.showMusicWidget && mediaState.hasActiveMedia) {
            Spacer(modifier = Modifier.height(FlowSpacing.xs))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(flowColors.panelSurface.copy(alpha = 0.56f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                    .padding(horizontal = FlowSpacing.md, vertical = FlowSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mediaState.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (mediaState.artist.isNotBlank()) {
                        Text(
                            text = mediaState.artist,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onMediaPrev, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous")
                }
                IconButton(onClick = onMediaPlayPause, modifier = Modifier.size(40.dp)) {
                    Icon(
                        if (mediaState.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = "Play/Pause"
                    )
                }
                IconButton(onClick = onMediaNext, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.SkipNext, contentDescription = "Next")
                }
            }
        }
    }
}

@Composable
private fun AnalogClockCanvas(
    timeMillis: Long,
    modifier: Modifier = Modifier
) {
    val primary = LocalFlowColors.current.wallpaperTextPrimary
    val accent = MaterialTheme.colorScheme.primary
    val cal = remember(timeMillis) { Calendar.getInstance().apply { timeInMillis = timeMillis } }
    val hour = cal.get(Calendar.HOUR)
    val minute = cal.get(Calendar.MINUTE)

    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(
            color = primary.copy(alpha = 0.28f),
            radius = radius - 2f,
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
        )

        val hourAngle = ((hour + minute / 60f) * 30f - 90f) * (PI / 180.0)
        val minAngle = (minute * 6f - 90f) * (PI / 180.0)

        drawLine(
            color = primary,
            start = center,
            end = Offset(
                x = center.x + (radius * 0.52f * cos(hourAngle)).toFloat(),
                y = center.y + (radius * 0.52f * sin(hourAngle)).toFloat()
            ),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )

        drawLine(
            color = accent,
            start = center,
            end = Offset(
                x = center.x + (radius * 0.76f * cos(minAngle)).toFloat(),
                y = center.y + (radius * 0.76f * sin(minAngle)).toFloat()
            ),
            strokeWidth = 4f,
            cap = StrokeCap.Round
        )

        drawCircle(color = primary, radius = 5f, center = center)
    }
}

private data class DeviceTelemetry(
    val ramText: String = "",
    val storageText: String = "",
    val tempText: String = "",
    val netText: String = ""
)

private fun readDeviceTelemetry(context: Context, isVi: Boolean): DeviceTelemetry {
    // 1. RAM (ActivityManager)
    val ramText = runCatching {
        val am = context.getSystemService(ActivityManager::class.java)
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        val totalGb = mi.totalMem / (1024.0 * 1024.0 * 1024.0)
        val usedGb = (mi.totalMem - mi.availMem).coerceAtLeast(0L) / (1024.0 * 1024.0 * 1024.0)
        String.format(Locale.US, "RAM %.1f/%.1fG", usedGb, totalGb)
    }.getOrDefault("")

    // 2. Internal Storage (StatFs)
    val storageText = runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val totalGb = stat.totalBytes / (1024.0 * 1024.0 * 1024.0)
        val freeGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
        if (isVi) String.format(Locale.US, "TRỐNG %.1f/%.0fG", freeGb, totalGb)
        else String.format(Locale.US, "FREE %.1f/%.0fG", freeGb, totalGb)
    }.getOrDefault("")

    // 3. Battery Temperature
    val tempText = runCatching {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val tenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        if (tenths > 0) String.format(Locale.US, "%.0f°C", tenths / 10.0) else ""
    }.getOrDefault("")

    // 4. Network State
    val netText = runCatching {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
        when {
            caps == null -> if (isVi) "Ngoại tuyến" else "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "4G/5G"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "LAN"
            else -> if (isVi) "Mạng" else "Online"
        }
    }.getOrDefault("")

    return DeviceTelemetry(ramText, storageText, tempText, netText)
}

@Composable
private fun SystemTelemetryStrip(
    showRam: Boolean,
    showStorage: Boolean,
    showTemp: Boolean,
    showNetwork: Boolean,
    isVi: Boolean
) {
    val context = LocalContext.current
    val flowColors = LocalFlowColors.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var telemetry by remember { mutableStateOf(DeviceTelemetry("", "", "", "")) }
    var manualRefreshTick by remember { mutableLongStateOf(0L) }

    // Runs ONLY on Dispatchers.IO and ONLY while RESUMED (0% CPU/battery when screen is off or backgrounded)
    LaunchedEffect(isVi, lifecycleOwner, manualRefreshTick) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                telemetry = withContext(Dispatchers.IO) { readDeviceTelemetry(context, isVi) }
                delay(15_000L)
            }
        }
    }

    val parts = buildList {
        if (showRam && telemetry.ramText.isNotEmpty()) add(telemetry.ramText)
        if (showStorage && telemetry.storageText.isNotEmpty()) add(telemetry.storageText)
        if (showTemp && telemetry.tempText.isNotEmpty()) add(telemetry.tempText)
        if (showNetwork && telemetry.netText.isNotEmpty()) add(telemetry.netText)
    }
    if (parts.isEmpty()) return

    val pillShape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .padding(top = 4.dp)
            .clip(pillShape)
            .background(flowColors.panelSurface.copy(alpha = 0.44f))
            .border(0.6.dp, Color.White.copy(alpha = 0.14f), pillShape)
            .clickable { manualRefreshTick++ }
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = parts.joinToString("  ·  "),
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 0.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = flowColors.wallpaperTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Swipeable AppWidget Stack backed by real Android AppWidgetHostView.
 */
@Composable
fun AppWidgetStackView(
    slots: List<WidgetSlotEntity>,
    widgetHostManager: WidgetHostManager,
    onRemoveWidget: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (slots.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { slots.size })

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = FlowSpacing.lg)
    ) {
        HorizontalPager(
            state = pagerState,
            key = { idx -> slots.getOrNull(idx)?.appWidgetId ?: idx },
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val slot = slots[page]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(slot.heightDp.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.25f))
            ) {
                var widgetLoadFailed by remember(slot.appWidgetId) { mutableStateOf(false) }
                if (widgetLoadFailed) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(slot.heightDp.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Widget unavailable · Tap × to remove",
                            style = MaterialTheme.typography.labelMedium,
                            color = LocalFlowColors.current.wallpaperTextSecondary
                        )
                    }
                } else {
                    AndroidView(
                        factory = { ctx ->
                            val hostView = widgetHostManager.createHostView(ctx, slot.appWidgetId)
                            if (hostView == null) {
                                widgetLoadFailed = true
                                android.widget.FrameLayout(ctx)
                            } else {
                                hostView.tag = slot.heightDp
                                widgetHostManager.updateWidgetSize(hostView, 320, slot.heightDp)
                                hostView
                            }
                        },
                        update = { view ->
                            if (view is android.appwidget.AppWidgetHostView && view.tag != slot.heightDp) {
                                view.tag = slot.heightDp
                                widgetHostManager.updateWidgetSize(view, 320, slot.heightDp)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(slot.heightDp.dp)
                    )
                }
                IconButton(
                    onClick = { onRemoveWidget(slot.appWidgetId) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Remove widget",
                        tint = LocalFlowColors.current.wallpaperTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (slots.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = FlowSpacing.xs),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(slots.size) { idx ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (idx == pagerState.currentPage) 7.dp else 5.dp)
                            .clip(CircleShape)
                            .background(
                                if (idx == pagerState.currentPage) MaterialTheme.colorScheme.primary
                                else LocalFlowColors.current.wallpaperTextSecondary.copy(alpha = 0.4f)
                            )
                    )
                }
            }
        }
    }
}
