package com.flow.launcher.domain.model

import android.app.PendingIntent
import android.app.RemoteInput
import android.graphics.Bitmap
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import com.flow.launcher.core.common.AppKey
import com.flow.launcher.core.common.VietnameseTextUtils
import com.flow.launcher.core.preferences.LauncherSettings
import kotlinx.serialization.Serializable

@Immutable
data class AppItem(
    val key: AppKey,
    val userHandle: UserHandle,
    val originalLabel: String,
    val customLabel: String? = null,
    val customIconPackage: String? = null,
    val customIconDrawable: String? = null,
    val isFavorite: Boolean = false,
    val favoriteOrder: Int = Int.MAX_VALUE,
    val isHidden: Boolean = false,
    val isDistracting: Boolean = false,
    val launchCount: Int = 0,
    val lastLaunchedAt: Long = 0L,
    val isWorkProfile: Boolean = false
) {
    val id: String = key.id
    val packageName: String = key.packageName
    val displayLabel: String = customLabel?.takeIf { it.isNotBlank() } ?: originalLabel
    val alphabetBucket: Char = VietnameseTextUtils.alphabetBucket(displayLabel)
}

@Immutable
data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val shortLabel: String,
    val longLabel: String,
    val userHandle: UserHandle
)

@Immutable
data class FolderModel(
    val id: Long,
    val name: String,
    val sortOrder: Int,
    val showOnHome: Boolean,
    val appKeys: List<String>
)

@Immutable
data class LauncherNotification(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val timestamp: Long,
    val isClearable: Boolean,
    val contentIntent: PendingIntent?,
    val replyActionIntent: PendingIntent?,
    val remoteInput: RemoteInput?,
    val isSensitive: Boolean = false
) {
    val canDirectReply: Boolean get() = replyActionIntent != null && remoteInput != null
}

@Immutable
data class CalendarEventItem(
    val id: Long,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val isAllDay: Boolean,
    val location: String?
)

@Immutable
data class WeatherData(
    val city: String,
    val temperatureC: Double,
    val tempMinC: Double,
    val tempMaxC: Double,
    val weatherCode: Int,
    val updatedAtMillis: Long
)

@Immutable
data class BatteryStatus(
    val percent: Int = 100,
    val isCharging: Boolean = false,
    val isPowerSaveMode: Boolean = false
)

@Immutable
data class MediaPlaybackState(
    val title: String = "",
    val artist: String = "",
    val isPlaying: Boolean = false,
    val packageName: String = "",
    val albumArt: Bitmap? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
) {
    val hasActiveMedia: Boolean get() = title.isNotBlank()
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

@Immutable
data class AppUsageSummary(
    val packageName: String,
    val label: String,
    val totalMinutesToday: Int,
    val dailyGoalMinutes: Int? = null
) {
    val isOverGoal: Boolean
        get() = dailyGoalMinutes != null && dailyGoalMinutes > 0 && totalMinutesToday >= dailyGoalMinutes
}

@Serializable
data class BackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val settings: LauncherSettings,
    val favorites: List<BackupFavorite> = emptyList(),
    val customizations: List<BackupCustomization> = emptyList(),
    val folders: List<BackupFolder> = emptyList(),
    val usageGoals: List<BackupUsageGoal> = emptyList()
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@Serializable
data class BackupFavorite(val appKey: String, val sortOrder: Int)

@Serializable
data class BackupCustomization(
    val appKey: String,
    val customLabel: String? = null,
    val isHidden: Boolean = false,
    val isDistracting: Boolean = false
)

@Serializable
data class BackupFolder(
    val name: String,
    val sortOrder: Int,
    val showOnHome: Boolean,
    val appKeys: List<String>
)

@Serializable
data class BackupUsageGoal(
    val packageName: String,
    val dailyLimitMinutes: Int
)
