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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UsageGoalEntity)

    @Query("DELETE FROM usage_goals WHERE packageName = :packageName")
    suspend fun delete(packageName: String)
}
