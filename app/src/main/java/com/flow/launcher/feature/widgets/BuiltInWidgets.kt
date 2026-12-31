package com.flow.launcher.feature.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import kotlinx.coroutines.delay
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
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            val delayMs = 60_000L - (nowMillis % 60_000L) + 250L
            delay(delayMs.coerceIn(1_000L, 60_000L))
        }
    }

    val locale = Locale.getDefault()
    val isVi = locale.language.equals("vi", ignoreCase = true)
    val timePattern = if (settings.use24HourClock) "HH:mm" else "hh:mm a"
    val timeText = remember(nowMillis, timePattern) {
        SimpleDateFormat(timePattern, locale).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis, locale) {
        SimpleDateFormat("EEEE, d MMM", locale).format(Date(nowMillis))
            .replaceFirstChar { it.titlecase(locale) }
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

        // Date + Battery + Weather compact line
        if (!settings.ultraMinimalMode && (settings.showDate || settings.showBatteryWidget || settings.showWeatherWidget)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(FlowSpacing.md),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (settings.showDate) {
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = flowColors.wallpaperTextSecondary
                    )
                }

                if (settings.showBatteryWidget) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (battery.isCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
                            contentDescription = null,
                            tint = flowColors.wallpaperTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "${battery.percent}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = flowColors.wallpaperTextSecondary
                        )
                    }
                }

                if (settings.showWeatherWidget) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.WbCloudy,
                            contentDescription = null,
                            tint = flowColors.wallpaperTextSecondary,
                            modifier = Modifier.size(15.dp)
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
                            style = MaterialTheme.typography.bodyMedium,
                            color = flowColors.wallpaperTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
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

        // Music widget (MediaSession)
        if (!settings.ultraMinimalMode && settings.showMusicWidget && mediaState.hasActiveMedia) {
            Spacer(modifier = Modifier.height(FlowSpacing.xs))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(flowColors.panelSurface.copy(alpha = 0.72f))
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
                AndroidView(
                    factory = { ctx ->
                        widgetHostManager.createHostView(ctx, slot.appWidgetId)
                            ?: android.widget.FrameLayout(ctx)
                    },
                    update = { view ->
                        if (view is android.appwidget.AppWidgetHostView) {
                            widgetHostManager.updateWidgetSize(view, 320, slot.heightDp)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(slot.heightDp.dp)
                )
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
