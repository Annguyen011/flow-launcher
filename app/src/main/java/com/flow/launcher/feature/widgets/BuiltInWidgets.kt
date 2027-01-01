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
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeviceThermostat
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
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
    onClockLongClick: () -> Unit = {},
    onWeatherClick: () -> Unit = {},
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
            .padding(start = FlowSpacing.md, end = FlowSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(FlowSpacing.xs)
    ) {
        if (settings.showClock) {
            when (settings.clockStyle) {
                ClockStyleOption.ANALOG -> {
                    AnalogClockCanvas(
                        timeMillis = nowMillis,
                        modifier = Modifier
                            .size(96.dp)
                            .combinedClickable(onClick = onClockClick, onLongClick = onClockLongClick)
                    )
                }
                ClockStyleOption.DIGITAL_BOLD -> {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = flowColors.wallpaperTextPrimary,
                        modifier = Modifier.combinedClickable(onClick = onClockClick, onLongClick = onClockLongClick)
                    )
                }
                ClockStyleOption.DIGITAL_MINIMAL -> {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.displayLarge,
                        color = flowColors.wallpaperTextPrimary,
                        modifier = Modifier.combinedClickable(onClick = onClockClick, onLongClick = onClockLongClick)
                    )
                }
            }
        }

        // Date + Dynamic Proportional Battery status line (battery fill accurately matches %!)
        if (!settings.ultraMinimalMode && (settings.showDate || settings.showBatteryWidget)) {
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
                    val batteryAccent = when {
                        battery.isCharging -> Color(0xFF34D399)
                        battery.percent <= 15 -> Color(0xFFF87171)
                        battery.percent <= 30 -> Color(0xFFFBBF24)
                        else -> flowColors.wallpaperTextPrimary
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        DynamicBatteryIcon(
                            percent = battery.percent,
                            isCharging = battery.isCharging,
                            tint = batteryAccent
                        )
                        Text(
                            text = "${battery.percent}%",
                            style = MaterialTheme.typography.labelMedium.copy(
                                letterSpacing = 0.6.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = batteryAccent
                        )
                    }
                }
            }
        }

        // High-legibility Weather Glance Pill: bright sun/rain icon + bold temp + condition + H/L range
        if (!settings.ultraMinimalMode && settings.showWeatherWidget) {
            Spacer(modifier = Modifier.height(2.dp))
            WeatherGlancePill(
                weather = weather,
                isVi = isVi,
                onClick = onWeatherClick
            )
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

        // Sleek Live Now Playing Media Card (Album art + animated equalizer + progress bar + 1-tap open app)
        if (!settings.ultraMinimalMode && settings.showMusicWidget && mediaState.hasActiveMedia) {
            Spacer(modifier = Modifier.height(FlowSpacing.xs))
            LiveMediaPlayerCard(
                mediaState = mediaState,
                onPlayPause = onMediaPlayPause,
                onNext = onMediaNext,
                onPrev = onMediaPrev,
                onOpenMediaApp = {
                    val pkg = mediaState.packageName
                    if (pkg.isNotBlank()) {
                        runCatching {
                            context.packageManager.getLaunchIntentForPackage(pkg)?.let { intent ->
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(intent)
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun LiveMediaPlayerCard(
    mediaState: MediaPlaybackState,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onOpenMediaApp: () -> Unit
) {
    val flowColors = LocalFlowColors.current
    val accent = MaterialTheme.colorScheme.primary
    val artBitmap = remember(mediaState.albumArt) { mediaState.albumArt?.asImageBitmap() }
    val cardShape = RoundedCornerShape(22.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        flowColors.panelSurface.copy(alpha = 0.78f),
                        accent.copy(alpha = 0.16f)
                    )
                )
            )
            .border(0.85.dp, accent.copy(alpha = 0.32f), cardShape)
            .clickable(onClick = onOpenMediaApp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 6.dp, top = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Album Art / Music emblem
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                if (artBitmap != null) {
                    Image(
                        bitmap = artBitmap,
                        contentDescription = mediaState.title,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.Low,
                        modifier = Modifier.size(46.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.MusicNote,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (mediaState.isPlaying) {
                        MiniEqualizerBars(color = accent)
                    }
                    Text(
                        text = mediaState.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = flowColors.wallpaperTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (mediaState.artist.isNotBlank()) {
                    Text(
                        text = mediaState.artist,
                        style = MaterialTheme.typography.labelSmall,
                        color = flowColors.wallpaperTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(onClick = onPrev, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Outlined.SkipPrevious,
                    contentDescription = "Previous",
                    tint = flowColors.wallpaperTextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .clickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (mediaState.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onNext, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Outlined.SkipNext,
                    contentDescription = "Next",
                    tint = flowColors.wallpaperTextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Sleek bottom progress bar (when duration is known)
        if (mediaState.durationMs > 0L) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(mediaState.progressFraction.coerceAtLeast(0.03f))
                        .height(2.5.dp)
                        .background(accent)
                )
            }
        }
    }
}

@Composable
private fun MiniEqualizerBars(color: Color) {
    val transition = rememberInfiniteTransition(label = "eq")
    val bar1 by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "eq1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(340), RepeatMode.Reverse),
        label = "eq2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(480), RepeatMode.Reverse),
        label = "eq3"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(12.dp)
    ) {
        listOf(bar1, bar2, bar3).forEach { frac ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((12f * frac).dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(color)
            )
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
    val netText: String = "",
    val netType: Int = 0 // 0 = offline, 1 = wifi, 2 = cellular/other
)

private fun readDeviceTelemetry(context: Context, isVi: Boolean): DeviceTelemetry {
    // 1. RAM (compact: "2.4/4G")
    val ramText = runCatching {
        val am = context.getSystemService(ActivityManager::class.java)
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        val totalGb = mi.totalMem / (1024.0 * 1024.0 * 1024.0)
        val usedGb = (mi.totalMem - mi.availMem).coerceAtLeast(0L) / (1024.0 * 1024.0 * 1024.0)
        String.format(Locale.US, "%.1f/%.0fG", usedGb, totalGb)
    }.getOrDefault("")

    // 2. Internal Storage Free (compact: "18.2G")
    val storageText = runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val freeGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
        String.format(Locale.US, "%.1fG", freeGb)
    }.getOrDefault("")

    // 3. Battery Temperature ("34°C")
    val tempText = runCatching {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val tenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        if (tenths > 0) String.format(Locale.US, "%.0f°C", tenths / 10.0) else ""
    }.getOrDefault("")

    // 4. Network State
    var netType = 0
    val netText = runCatching {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
        when {
            caps == null -> {
                netType = 0
                if (isVi) "Offline" else "Offline"
            }
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> {
                netType = 1
                "Wi-Fi"
            }
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> {
                netType = 2
                "4G/5G"
            }
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> {
                netType = 1
                "LAN"
            }
            else -> {
                netType = 2
                "Online"
            }
        }
    }.getOrDefault("")

    return DeviceTelemetry(ramText, storageText, tempText, netText, netType)
}

@OptIn(ExperimentalLayoutApi::class)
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
    var telemetry by remember { mutableStateOf(DeviceTelemetry()) }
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

    val chips = buildList<Pair<ImageVector, String>> {
        if (showRam && telemetry.ramText.isNotEmpty()) add(Icons.Outlined.Memory to telemetry.ramText)
        if (showStorage && telemetry.storageText.isNotEmpty()) add(Icons.Outlined.Storage to telemetry.storageText)
        if (showTemp && telemetry.tempText.isNotEmpty()) add(Icons.Outlined.DeviceThermostat to telemetry.tempText)
        if (showNetwork && telemetry.netText.isNotEmpty()) {
            val netIcon = when (telemetry.netType) {
                1 -> Icons.Outlined.Wifi
                2 -> Icons.Outlined.SignalCellularAlt
                else -> Icons.Outlined.WifiOff
            }
            add(netIcon to telemetry.netText)
        }
    }
    if (chips.isEmpty()) return

    val chipShape = RoundedCornerShape(12.dp)
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        chips.forEach { (icon, text) ->
            Row(
                modifier = Modifier
                    .clip(chipShape)
                    .background(flowColors.panelSurface.copy(alpha = 0.48f))
                    .border(0.6.dp, Color.White.copy(alpha = 0.14f), chipShape)
                    .clickable { manualRefreshTick++ }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.3.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = flowColors.wallpaperTextPrimary.copy(alpha = 0.9f),
                    maxLines = 1
                )
            }
        }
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

/**
 * Dynamic proportional battery icon whose inner fill width accurately reflects 0%..100%,
 * with a clean lightning indicator when charging.
 */
@Composable
private fun DynamicBatteryIcon(
    percent: Int,
    isCharging: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val fraction = (percent.coerceIn(0, 100)) / 100f
    Canvas(modifier = modifier.size(width = 24.dp, height = 13.dp)) {
        val strokePx = 1.4.dp.toPx()
        val capW = 2.2.dp.toPx()
        val capH = size.height * 0.44f
        val bodyW = size.width - capW - 1.dp.toPx()
        val bodyH = size.height - strokePx
        val radius = 3.dp.toPx()

        // Outer battery shell
        drawRoundRect(
            color = tint.copy(alpha = 0.85f),
            topLeft = Offset(strokePx / 2f, strokePx / 2f),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = strokePx)
        )

        // Positive terminal cap on right
        drawRoundRect(
            color = tint.copy(alpha = 0.85f),
            topLeft = Offset(bodyW + strokePx + 0.5f, (size.height - capH) / 2f),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
        )

        // Proportional inner charge bar matching exact battery %
        val pad = strokePx + 1.4.dp.toPx()
        val maxFillW = (bodyW - pad * 1.6f).coerceAtLeast(0f)
        val fillW = (maxFillW * fraction).coerceAtLeast(if (percent > 0) 2.dp.toPx() else 0f)
        if (fillW > 0f) {
            drawRoundRect(
                color = tint,
                topLeft = Offset(pad, pad),
                size = Size(fillW, (size.height - pad * 2f).coerceAtLeast(2f)),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )
        }

        // Crisp lightning bolt overlay when charging
        if (isCharging) {
            val cx = bodyW * 0.52f
            val cy = size.height * 0.5f
            val bolt = Path().apply {
                moveTo(cx + 1.2.dp.toPx(), cy - 3.6.dp.toPx())
                lineTo(cx - 2.2.dp.toPx(), cy + 0.4.dp.toPx())
                lineTo(cx + 0.2.dp.toPx(), cy + 0.4.dp.toPx())
                lineTo(cx - 1.2.dp.toPx(), cy + 3.6.dp.toPx())
                lineTo(cx + 2.2.dp.toPx(), cy - 0.4.dp.toPx())
                lineTo(cx - 0.2.dp.toPx(), cy - 0.4.dp.toPx())
                close()
            }
            drawPath(path = bolt, color = Color.White)
        }
    }
}

/**
 * High-legibility Weather Glance Pill:
 * Displays vivid color-coded sun / cloud / rain / storm icon + bold temperature + condition + H/L range.
 * 1-tap refreshes weather immediately.
 */
@Composable
private fun WeatherGlancePill(
    weather: WeatherData?,
    isVi: Boolean,
    onClick: () -> Unit
) {
    val flowColors = LocalFlowColors.current
    val pillShape = RoundedCornerShape(16.dp)

    Row(
        modifier = Modifier
            .clip(pillShape)
            .background(flowColors.panelSurface.copy(alpha = 0.46f))
            .border(0.75.dp, Color.White.copy(alpha = 0.16f), pillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        WeatherConditionIcon(
            weatherCode = weather?.weatherCode ?: -1,
            modifier = Modifier.size(26.dp)
        )

        if (weather != null) {
            Text(
                text = "${weather.temperatureC.roundToInt()}°",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                ),
                color = flowColors.wallpaperTextPrimary
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = BuiltInWidgetsRepository.weatherCodeLabel(weather.weatherCode, isVi),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = flowColors.wallpaperTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "↑${weather.tempMaxC.roundToInt()}°  ↓${weather.tempMinC.roundToInt()}° · ${weather.city}",
                    style = MaterialTheme.typography.labelSmall,
                    color = flowColors.wallpaperTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Text(
                text = if (isVi) "Chạm để cập nhật thời tiết" else "Tap to load weather",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = flowColors.wallpaperTextPrimary.copy(alpha = 0.9f)
            )
        }
    }
}

/**
 * Custom color-coded vector weather icon making Sun, Clouds, Rain, Showers, Fog, and Storm
 * unmistakably recognizable at a single glance on any wallpaper.
 */
@Composable
private fun WeatherConditionIcon(
    weatherCode: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sunColor = Color(0xFFFBBF24)
        val cloudColor = Color(0xFFE2E8F0)
        val rainColor = Color(0xFF38BDF8)
        val boltColor = Color(0xFFF59E0B)
        val snowColor = Color(0xFFBAE6FD)

        fun drawSun(cx: Float, cy: Float, r: Float, withRays: Boolean) {
            drawCircle(color = sunColor, radius = r, center = Offset(cx, cy))
            if (withRays) {
                val rayInner = r * 1.32f
                val rayOuter = r * 1.72f
                for (i in 0 until 8) {
                    val angle = i * (PI / 4.0)
                    val sx = cx + cos(angle).toFloat() * rayInner
                    val sy = cy + sin(angle).toFloat() * rayInner
                    val ex = cx + cos(angle).toFloat() * rayOuter
                    val ey = cy + sin(angle).toFloat() * rayOuter
                    drawLine(
                        color = sunColor,
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = 1.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        fun drawCloud(topOffsetY: Float, color: Color = cloudColor) {
            drawCircle(color = color, radius = w * 0.22f, center = Offset(w * 0.42f, topOffsetY + h * 0.22f))
            drawCircle(color = color, radius = w * 0.17f, center = Offset(w * 0.66f, topOffsetY + h * 0.28f))
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.16f, topOffsetY + h * 0.25f),
                size = Size(w * 0.68f, h * 0.24f),
                cornerRadius = CornerRadius(h * 0.14f, h * 0.14f)
            )
        }

        when (weatherCode) {
            0 -> {
                // Bright clear sun
                drawSun(w * 0.5f, h * 0.5f, w * 0.23f, withRays = true)
            }
            1, 2 -> {
                // Sun peeking behind crisp white cloud
                drawSun(w * 0.64f, h * 0.34f, w * 0.18f, withRays = true)
                drawCloud(topOffsetY = h * 0.26f)
            }
            45, 48 -> {
                // Fog / mist lines beneath cloud
                drawCloud(topOffsetY = h * 0.12f, color = Color(0xFFCBD5E1))
                repeat(2) { i ->
                    val y = h * (0.72f + i * 0.14f)
                    drawLine(
                        color = Color(0xFFCBD5E1).copy(alpha = 0.85f),
                        start = Offset(w * 0.18f, y),
                        end = Offset(w * 0.82f, y),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            in 51..67, in 80..82 -> {
                // Cloud + crisp sky-blue raindrops
                drawCloud(topOffsetY = h * 0.08f, color = Color(0xFFCBD5E1))
                val dropStroke = 2.dp.toPx()
                listOf(0.30f, 0.50f, 0.70f).forEachIndexed { idx, xFrac ->
                    val yTop = h * (0.64f + if (idx == 1) 0.05f else 0f)
                    drawLine(
                        color = rainColor,
                        start = Offset(w * xFrac, yTop),
                        end = Offset(w * (xFrac - 0.06f), yTop + h * 0.20f),
                        strokeWidth = dropStroke,
                        cap = StrokeCap.Round
                    )
                }
            }
            in 95..99 -> {
                // Thunderstorm cloud + amber lightning bolt + rain
                drawCloud(topOffsetY = h * 0.06f, color = Color(0xFF94A3B8))
                val bolt = Path().apply {
                    moveTo(w * 0.54f, h * 0.54f)
                    lineTo(w * 0.40f, h * 0.74f)
                    lineTo(w * 0.52f, h * 0.74f)
                    lineTo(w * 0.44f, h * 0.94f)
                    lineTo(w * 0.64f, h * 0.68f)
                    lineTo(w * 0.52f, h * 0.68f)
                    close()
                }
                drawPath(path = bolt, color = boltColor)
            }
            in 71..77, 85, 86 -> {
                // Cloud + snow dots
                drawCloud(topOffsetY = h * 0.08f, color = Color(0xFFE2E8F0))
                listOf(0.30f, 0.50f, 0.70f).forEachIndexed { idx, xFrac ->
                    drawCircle(
                        color = snowColor,
                        radius = 2.2.dp.toPx(),
                        center = Offset(w * xFrac, h * (0.76f + if (idx == 1) 0.08f else 0f))
                    )
                }
            }
            else -> {
                // Clean overcast cloud
                drawCloud(topOffsetY = h * 0.24f)
            }
        }
    }
}
