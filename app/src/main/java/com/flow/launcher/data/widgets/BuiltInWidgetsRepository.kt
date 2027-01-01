package com.flow.launcher.data.widgets

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.PowerManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.flow.launcher.domain.model.BatteryStatus
import com.flow.launcher.domain.model.CalendarEventItem
import com.flow.launcher.domain.model.WeatherData
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

enum class WeatherLoadStatus {
    IDLE,
    LOADING,
    LOADED,
    OFFLINE_CACHED,
    ERROR
}

@Serializable
private data class OpenMeteoResponse(
    val current: OpenMeteoCurrent? = null,
    val daily: OpenMeteoDaily? = null
)

@Serializable
private data class OpenMeteoCurrent(
    val temperature_2m: Double = 0.0,
    val weather_code: Int = 0
)

@Serializable
private data class OpenMeteoDaily(
    val temperature_2m_max: List<Double> = emptyList(),
    val temperature_2m_min: List<Double> = emptyList()
)

@Serializable
private data class GeocodingResponse(
    val results: List<GeocodingResult> = emptyList()
)

@Serializable
data class GeocodingResult(
    val name: String,
    val country: String? = null,
    val latitude: Double,
    val longitude: Double
)

@Serializable
private data class CachedWeather(
    val city: String,
    val temperatureC: Double,
    val tempMinC: Double,
    val tempMaxC: Double,
    val weatherCode: Int,
    val updatedAtMillis: Long
)

@Singleton
class BuiltInWidgetsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val prefs = context.getSharedPreferences("flow_weather_cache", Context.MODE_PRIVATE)
    private val weatherMutex = Mutex()

    private val _batteryStatus = MutableStateFlow(readCurrentBattery())
    val batteryStatus: StateFlow<BatteryStatus> = _batteryStatus.asStateFlow()

    private val _calendarEvents = MutableStateFlow<List<CalendarEventItem>>(emptyList())
    val calendarEvents: StateFlow<List<CalendarEventItem>> = _calendarEvents.asStateFlow()

    private val _weather = MutableStateFlow<WeatherData?>(loadCachedWeather())
    val weather: StateFlow<WeatherData?> = _weather.asStateFlow()

    private val _weatherStatus = MutableStateFlow(
        if (_weather.value != null) WeatherLoadStatus.OFFLINE_CACHED else WeatherLoadStatus.IDLE
    )
    val weatherStatus: StateFlow<WeatherLoadStatus> = _weatherStatus.asStateFlow()

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val batteryIntent = if (intent?.action == Intent.ACTION_BATTERY_CHANGED) intent else null
            _batteryStatus.value = readCurrentBattery(batteryIntent)
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        }
        runCatching {
            ContextCompat.registerReceiver(
                context,
                batteryReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
        }
    }

    /**
     * Immediately refreshes battery level & charging state from Android's BatteryManager + sticky broadcast.
     * Prevents stale or mismatched percentages after doze/sleep on OEM devices (itelOS, ColorOS, MIUI).
     */
    fun refreshBattery() {
        _batteryStatus.value = readCurrentBattery(null)
    }

    private fun readCurrentBattery(intent: Intent? = null): BatteryStatus {
        val batteryIntent = if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
            intent
        } else {
            runCatching {
                context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            }.getOrNull()
        }

        val bm = context.getSystemService(BatteryManager::class.java)
        val propPct = runCatching {
            bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        }.getOrNull()?.takeIf { it in 0..100 }

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val intentPct = if (level >= 0 && scale > 0) {
            kotlin.math.round((level * 100f) / scale.toFloat()).toInt().coerceIn(0, 100)
        } else null

        // Prefer BatteryManager capacity (matches Android status bar exactly), fall back to sticky broadcast
        val pct = propPct ?: intentPct ?: _batteryStatus.value.percent
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            plugged != 0 ||
            (bm?.isCharging == true)
        val pm = context.getSystemService(PowerManager::class.java)
        val powerSave = pm?.isPowerSaveMode == true
        return BatteryStatus(percent = pct, isCharging = charging, isPowerSaveMode = powerSave)
    }

    fun hasCalendarPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    suspend fun refreshCalendarEvents() = withContext(Dispatchers.IO) {
        if (!hasCalendarPermission()) {
            _calendarEvents.value = emptyList()
            return@withContext
        }
        val now = System.currentTimeMillis()
        val endOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis

        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, now)
        ContentUris.appendId(builder, endOfDay)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_LOCATION
        )

        val events = ArrayList<CalendarEventItem>()
        runCatching {
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                while (cursor.moveToNext() && events.size < 5) {
                    val id = cursor.getLong(0)
                    val title = cursor.getString(1).orEmpty().ifBlank { "(No title)" }
                    val begin = cursor.getLong(2)
                    val end = cursor.getLong(3)
                    val allDay = cursor.getInt(4) == 1
                    val location = cursor.getString(5)
                    events.add(CalendarEventItem(id, title, begin, end, allDay, location))
                }
            }
        }
        _calendarEvents.value = events
    }

    /**
     * Fetches current & daily high/low weather from Open-Meteo (attribution: Weather data by Open-Meteo.com).
     * Uses in-flight mutex deduplication, strict coordinate validation, try/finally disconnect, and local caching.
     */
    suspend fun refreshWeather(city: String, lat: Double, lon: Double, force: Boolean = false) =
        withContext(Dispatchers.IO) {
            if (!isValidCoordinates(lat, lon)) {
                _weatherStatus.value = WeatherLoadStatus.ERROR
                return@withContext
            }
            weatherMutex.withLock {
                val current = _weather.value
                val cacheAgeMs = System.currentTimeMillis() - (current?.updatedAtMillis ?: 0L)
                if (!force && current != null && current.city == city && cacheAgeMs < 30 * 60 * 1000L) {
                    _weatherStatus.value = WeatherLoadStatus.LOADED
                    return@withLock
                }

                _weatherStatus.value = WeatherLoadStatus.LOADING
                var conn: HttpURLConnection? = null
                try {
                    val urlStr =
                        "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                            "&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min" +
                            "&timezone=auto&forecast_days=1"
                    conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 6000
                        readTimeout = 6000
                        requestMethod = "GET"
                    }
                    if (conn.responseCode == 200) {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        val parsed = json.decodeFromString<OpenMeteoResponse>(body)
                        val temp = parsed.current?.temperature_2m
                        if (temp != null) {
                            val code = parsed.current.weather_code
                            val maxT = parsed.daily?.temperature_2m_max?.firstOrNull() ?: temp
                            val minT = parsed.daily?.temperature_2m_min?.firstOrNull() ?: temp
                            val data = WeatherData(
                                city = city,
                                temperatureC = temp,
                                tempMinC = minT,
                                tempMaxC = maxT,
                                weatherCode = code,
                                updatedAtMillis = System.currentTimeMillis()
                            )
                            _weather.value = data
                            saveCachedWeather(data)
                            _weatherStatus.value = WeatherLoadStatus.LOADED
                        } else {
                            _weatherStatus.value = WeatherLoadStatus.ERROR
                        }
                    } else {
                        _weatherStatus.value = if (_weather.value != null) WeatherLoadStatus.OFFLINE_CACHED else WeatherLoadStatus.ERROR
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    _weatherStatus.value = if (_weather.value != null) WeatherLoadStatus.OFFLINE_CACHED else WeatherLoadStatus.ERROR
                } finally {
                    conn?.disconnect()
                }
            }
        }

    suspend fun searchCity(query: String): List<GeocodingResult> = withContext(Dispatchers.IO) {
        if (query.trim().length < 2) return@withContext emptyList()
        var conn: HttpURLConnection? = null
        try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val urlStr = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=5&language=en&format=json"
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
            }
            if (conn.responseCode == 200) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                json.decodeFromString<GeocodingResponse>(body).results
                    .filter { isValidCoordinates(it.latitude, it.longitude) }
            } else emptyList()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            emptyList()
        } finally {
            conn?.disconnect()
        }
    }

    private fun saveCachedWeather(data: WeatherData) {
        val cached = CachedWeather(
            city = data.city,
            temperatureC = data.temperatureC,
            tempMinC = data.tempMinC,
            tempMaxC = data.tempMaxC,
            weatherCode = data.weatherCode,
            updatedAtMillis = data.updatedAtMillis
        )
        prefs.edit().putString("weather", json.encodeToString(cached)).apply()
    }

    private fun loadCachedWeather(): WeatherData? {
        val raw = prefs.getString("weather", null) ?: return null
        return runCatching {
            val c = json.decodeFromString<CachedWeather>(raw)
            WeatherData(c.city, c.temperatureC, c.tempMinC, c.tempMaxC, c.weatherCode, c.updatedAtMillis)
        }.getOrNull()
    }

    companion object {
        const val WEATHER_ATTRIBUTION = "Weather data by Open-Meteo.com"

        fun isValidCoordinates(lat: Double, lon: Double): Boolean =
            lat.isFinite() && lon.isFinite() && lat in -90.0..90.0 && lon in -180.0..180.0

        fun weatherCodeLabel(code: Int, isVietnamese: Boolean): String = when (code) {
            0 -> if (isVietnamese) "Nắng đẹp" else "Clear"
            1 -> if (isVietnamese) "Nắng nhẹ" else "Mostly clear"
            2 -> if (isVietnamese) "Ít mây" else "Partly cloudy"
            3 -> if (isVietnamese) "Nhiều mây" else "Overcast"
            45, 48 -> if (isVietnamese) "Sương mù" else "Foggy"
            51, 53, 55 -> if (isVietnamese) "Mưa phùn" else "Drizzle"
            56, 57, 66, 67 -> if (isVietnamese) "Mưa lạnh" else "Freezing rain"
            61, 63 -> if (isVietnamese) "Có mưa" else "Rain"
            65 -> if (isVietnamese) "Mưa to" else "Heavy rain"
            71, 73, 75, 77, 85, 86 -> if (isVietnamese) "Có tuyết" else "Snow"
            80, 81, 82 -> if (isVietnamese) "Mưa rào" else "Showers"
            95, 96, 99 -> if (isVietnamese) "Mưa dông" else "Thunderstorm"
            else -> if (isVietnamese) "Có mây" else "Cloudy"
        }
    }
}
