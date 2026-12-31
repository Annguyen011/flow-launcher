package com.flow.launcher.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorite_apps ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<FavoriteAppEntity>>

    @Query("SELECT * FROM favorite_apps ORDER BY sortOrder ASC")
    suspend fun getAll(): List<FavoriteAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FavoriteAppEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<FavoriteAppEntity>)

    @Query("DELETE FROM favorite_apps WHERE appKey = :appKey")
    suspend fun delete(appKey: String)

    @Query("DELETE FROM favorite_apps")
    suspend fun clearAll()

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM favorite_apps")
    suspend fun nextSortOrder(): Int
}

@Dao
interface AppCustomizationDao {
    @Query("SELECT * FROM app_customizations")
    fun observeAll(): Flow<List<AppCustomizationEntity>>

    @Query("SELECT * FROM app_customizations")
    suspend fun getAll(): List<AppCustomizationEntity>

    @Query("SELECT * FROM app_customizations WHERE appKey = :appKey")
    suspend fun get(appKey: String): AppCustomizationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AppCustomizationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AppCustomizationEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(entity: AppCustomizationEntity): Long

    /**
     * Atomic launch count increment to avoid read-modify-write race conditions.
     */
    @Query(
        "UPDATE app_customizations SET launchCount = launchCount + 1, lastLaunchedAt = :timestamp WHERE appKey = :appKey"
    )
    suspend fun incrementLaunchCount(appKey: String, timestamp: Long)

    @Transaction
    suspend fun recordSuccessfulLaunch(appKey: String, timestamp: Long) {
        insertIfAbsent(AppCustomizationEntity(appKey = appKey))
        incrementLaunchCount(appKey, timestamp)
    }

    @Query("UPDATE app_customizations SET lastLaunchedAt = 0 WHERE appKey = :appKey")
    suspend fun clearLastLaunchedAt(appKey: String)

    @Query("UPDATE app_customizations SET lastLaunchedAt = 0 WHERE lastLaunchedAt > 0")
    suspend fun clearAllLastLaunchedAt()

    @Query("DELETE FROM app_customizations")
    suspend fun clearAll()
}

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY sortOrder ASC")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY sortOrder ASC")
    suspend fun getFolders(): List<FolderEntity>

    @Query("SELECT * FROM folder_apps ORDER BY sortOrder ASC")
    fun observeFolderApps(): Flow<List<FolderAppEntity>>

    @Query("SELECT * FROM folder_apps ORDER BY sortOrder ASC")
    suspend fun getFolderApps(): List<FolderAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: FolderEntity): Long

    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: Long)

    @Query("DELETE FROM folder_apps WHERE folderId = :folderId")
    suspend fun deleteAppsInFolder(folderId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addAppToFolder(entity: FolderAppEntity)

    @Query("DELETE FROM folder_apps WHERE folderId = :folderId AND appKey = :appKey")
    suspend fun removeAppFromFolder(folderId: Long, appKey: String)

    @Query("DELETE FROM folders")
    suspend fun clearFolders()

    @Query("DELETE FROM folder_apps")
    suspend fun clearFolderApps()

    @Transaction
    suspend fun deleteFolderWithApps(folderId: Long) {
        deleteAppsInFolder(folderId)
        deleteFolder(folderId)
    }
}

@Dao
interface WidgetSlotDao {
    @Query("SELECT * FROM widget_slots ORDER BY stackId ASC, sortOrder ASC")
    fun observeAll(): Flow<List<WidgetSlotEntity>>

    @Query("SELECT * FROM widget_slots ORDER BY stackId ASC, sortOrder ASC")
    suspend fun getAll(): List<WidgetSlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WidgetSlotEntity)

    @Query("DELETE FROM widget_slots WHERE appWidgetId = :appWidgetId")
    suspend fun delete(appWidgetId: Int)

    @Query("UPDATE widget_slots SET heightDp = :heightDp WHERE appWidgetId = :appWidgetId")
    suspend fun updateHeight(appWidgetId: Int, heightDp: Int)
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY timestamp DESC LIMIT 12")
    fun observeRecent(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE `query` = :query")
    suspend fun delete(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()
}

@Dao
interface UsageGoalDao {
    @Query("SELECT * FROM usage_goals")
    fun observeAll(): Flow<List<UsageGoalEntity>>

    @Query("SELECT * FROM usage_goals")
    suspend fun getAll(): List<UsageGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UsageGoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<UsageGoalEntity>)

    @Query("DELETE FROM usage_goals WHERE packageName = :packageName")
    suspend fun delete(packageName: String)

    @Query("DELETE FROM usage_goals")
    suspend fun clearAll()
}

@Dao
interface AppTimeHabitDao {
    @Query("SELECT * FROM app_time_habits")
    fun observeAll(): Flow<List<AppTimeHabitEntity>>

    @Query("SELECT * FROM app_time_habits WHERE timeBucket = :bucket ORDER BY launchCount DESC LIMIT 6")
    fun observeTopForBucket(bucket: Int): Flow<List<AppTimeHabitEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(entity: AppTimeHabitEntity): Long

    @Query("UPDATE app_time_habits SET launchCount = launchCount + 1 WHERE appKey = :appKey AND timeBucket = :bucket")
    suspend fun increment(appKey: String, bucket: Int)

    @Transaction
    suspend fun recordHabit(appKey: String, bucket: Int) {
        insertIfAbsent(AppTimeHabitEntity(appKey = appKey, timeBucket = bucket, launchCount = 0))
        increment(appKey, bucket)
    }
}

@Dao
interface PinnedRecentDao {
    @Query("SELECT * FROM pinned_recents ORDER BY pinnedAt DESC")
    fun observeAll(): Flow<List<PinnedRecentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun pin(entity: PinnedRecentEntity)

    @Query("DELETE FROM pinned_recents WHERE appKey = :appKey")
    suspend fun unpin(appKey: String)

    @Query("DELETE FROM pinned_recents")
    suspend fun clearAll()
}
