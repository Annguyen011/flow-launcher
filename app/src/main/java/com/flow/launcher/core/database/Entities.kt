package com.flow.launcher.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_apps")
data class FavoriteAppEntity(
    @PrimaryKey val appKey: String,
    val sortOrder: Int
)

@Entity(tableName = "app_customizations")
data class AppCustomizationEntity(
    @PrimaryKey val appKey: String,
    val customLabel: String? = null,
    val customIconPackage: String? = null,
    val customIconDrawable: String? = null,
    val isHidden: Boolean = false,
    val isDistracting: Boolean = false,
    val launchCount: Int = 0,
    val lastLaunchedAt: Long = 0L
)

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val sortOrder: Int = 0,
    val showOnHome: Boolean = true
)

@Entity(tableName = "folder_apps", primaryKeys = ["folderId", "appKey"])
data class FolderAppEntity(
    val folderId: Long,
    val appKey: String,
    val sortOrder: Int = 0
)

@Entity(tableName = "widget_slots")
data class WidgetSlotEntity(
    @PrimaryKey val appWidgetId: Int,
    val stackId: Int = 0,
    val sortOrder: Int = 0,
    val heightDp: Int = 180
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val timestamp: Long
)

@Entity(tableName = "usage_goals")
data class UsageGoalEntity(
    @PrimaryKey val packageName: String,
    val dailyLimitMinutes: Int
)

/**
 * v2: Local time-of-day launch habit tracking (bucket 0=Morning, 1=Work/Day, 2=Evening, 3=Night)
 * Used for offline Smart Home Screen suggestions with zero cloud telemetry.
 */
@Entity(tableName = "app_time_habits", primaryKeys = ["appKey", "timeBucket"])
data class AppTimeHabitEntity(
    val appKey: String,
    val timeBucket: Int,
    val launchCount: Int = 0
)

/**
 * v2: Pinned apps in Recent App History Deck.
 */
@Entity(tableName = "pinned_recents")
data class PinnedRecentEntity(
    @PrimaryKey val appKey: String,
    val pinnedAt: Long
)
