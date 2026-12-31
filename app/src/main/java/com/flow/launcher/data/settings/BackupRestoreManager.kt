package com.flow.launcher.data.settings

import android.content.Context
import android.net.Uri
import com.flow.launcher.core.database.AppCustomizationDao
import com.flow.launcher.core.database.AppCustomizationEntity
import com.flow.launcher.core.database.FavoriteAppEntity
import com.flow.launcher.core.database.FavoriteDao
import com.flow.launcher.core.database.FolderAppEntity
import com.flow.launcher.core.database.FolderDao
import com.flow.launcher.core.database.FolderEntity
import com.flow.launcher.core.database.UsageGoalDao
import com.flow.launcher.core.database.UsageGoalEntity
import com.flow.launcher.core.preferences.SettingsRepository
import com.flow.launcher.domain.model.BackupCustomization
import com.flow.launcher.domain.model.BackupFavorite
import com.flow.launcher.domain.model.BackupFolder
import com.flow.launcher.domain.model.BackupPayload
import com.flow.launcher.domain.model.BackupUsageGoal
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

sealed interface RestoreResult {
    data class Success(val favoritesCount: Int, val foldersCount: Int) : RestoreResult
    data class Failure(val reason: String) : RestoreResult
}

@Singleton
class BackupRestoreManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val favoriteDao: FavoriteDao,
    private val customizationDao: AppCustomizationDao,
    private val folderDao: FolderDao,
    private val usageGoalDao: UsageGoalDao
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /**
     * Exports launcher configuration, favorites, folders, and goals to JSON via Storage Access Framework.
     * Explicitly excludes notification content, credentials, and sensitive runtime data.
     */
    suspend fun exportToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildBackupPayload()
            val text = json.encodeToString(payload)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Cannot open output stream")
        }
    }

    suspend fun buildBackupPayload(): BackupPayload {
        val settings = settingsRepository.getCurrent()
        val favorites = favoriteDao.getAll().map { BackupFavorite(it.appKey, it.sortOrder) }
        val customizations = customizationDao.getAll().map {
            BackupCustomization(
                appKey = it.appKey,
                customLabel = it.customLabel,
                isHidden = it.isHidden,
                isDistracting = it.isDistracting
            )
        }
        val folderAppsByFolder = folderDao.getFolderApps().groupBy { it.folderId }
        val folders = folderDao.getFolders().map { f ->
            BackupFolder(
                name = f.name,
                sortOrder = f.sortOrder,
                showOnHome = f.showOnHome,
                appKeys = folderAppsByFolder[f.id].orEmpty().sortedBy { it.sortOrder }.map { it.appKey }
            )
        }
        val goals = usageGoalDao.observeAll().first().map {
            BackupUsageGoal(it.packageName, it.dailyLimitMinutes)
        }
        return BackupPayload(
            schemaVersion = BackupPayload.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = System.currentTimeMillis(),
            settings = settings,
            favorites = favorites,
            customizations = customizations,
            folders = folders,
            usageGoals = goals
        )
    }

    suspend fun importFromUri(uri: Uri): RestoreResult = withContext(Dispatchers.IO) {
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull() ?: return@withContext RestoreResult.Failure("Unable to read selected file.")

        importFromJson(raw)
    }

    suspend fun importFromJson(rawJson: String): RestoreResult = withContext(Dispatchers.IO) {
        if (rawJson.length > 2 * 1024 * 1024) {
            return@withContext RestoreResult.Failure("Backup file is too large.")
        }
        val payload = runCatching { json.decodeFromString<BackupPayload>(rawJson) }.getOrElse {
            return@withContext RestoreResult.Failure("Invalid backup JSON format.")
        }
        if (payload.schemaVersion <= 0 || payload.schemaVersion > BackupPayload.CURRENT_SCHEMA_VERSION) {
            return@withContext RestoreResult.Failure(
                "Unsupported backup schema version: ${payload.schemaVersion}"
            )
        }

        settingsRepository.replaceAll(payload.settings.copy(onboardingCompleted = true))

        favoriteDao.clearAll()
        favoriteDao.upsertAll(
            payload.favorites.mapIndexed { idx, fav ->
                FavoriteAppEntity(appKey = fav.appKey, sortOrder = idx)
            }
        )

        customizationDao.clearAll()
        customizationDao.upsertAll(
            payload.customizations.map { c ->
                AppCustomizationEntity(
                    appKey = c.appKey,
                    customLabel = c.customLabel,
                    isHidden = c.isHidden,
                    isDistracting = c.isDistracting
                )
            }
        )

        folderDao.clearFolderApps()
        folderDao.clearFolders()
        for ((index, folder) in payload.folders.withIndex()) {
            val newId = folderDao.upsertFolder(
                FolderEntity(
                    name = folder.name.take(40).ifBlank { "Folder" },
                    sortOrder = index,
                    showOnHome = folder.showOnHome
                )
            )
            folder.appKeys.forEachIndexed { appIdx, key ->
                folderDao.addAppToFolder(FolderAppEntity(newId, key, appIdx))
            }
        }

        for (goal in payload.usageGoals) {
            if (goal.dailyLimitMinutes > 0) {
                usageGoalDao.upsert(UsageGoalEntity(goal.packageName, goal.dailyLimitMinutes))
            }
        }

        RestoreResult.Success(
            favoritesCount = payload.favorites.size,
            foldersCount = payload.folders.size
        )
    }
}
