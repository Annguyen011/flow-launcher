package com.flow.launcher.data.settings

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.flow.launcher.core.common.AppKey
import com.flow.launcher.core.database.AppCustomizationDao
import com.flow.launcher.core.database.AppCustomizationEntity
import com.flow.launcher.core.database.FavoriteAppEntity
import com.flow.launcher.core.database.FavoriteDao
import com.flow.launcher.core.database.FlowDatabase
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
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

enum class RestoreMode {
    REPLACE,
    MERGE
}

data class BackupPreview(
    val schemaVersion: Int,
    val exportedAtMillis: Long,
    val favoritesCount: Int,
    val foldersCount: Int,
    val goalsCount: Int,
    val rawJson: String
)

sealed interface RestoreResult {
    data class Success(
        val favoritesCount: Int,
        val foldersCount: Int,
        val skippedInvalidKeys: Int = 0
    ) : RestoreResult

    data class Failure(val reason: String) : RestoreResult
}

@Singleton
class BackupRestoreManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: FlowDatabase,
    private val settingsRepository: SettingsRepository,
    private val favoriteDao: FavoriteDao,
    private val customizationDao: AppCustomizationDao,
    private val folderDao: FolderDao,
    private val usageGoalDao: UsageGoalDao
) {
    companion object {
        const val MAX_BACKUP_BYTES = 1_500_000 // 1.5 MB strict streaming cap
        const val MAX_FAVORITES = 200
        const val MAX_CUSTOMIZATIONS = 600
        const val MAX_FOLDERS = 50
        const val MAX_USAGE_GOALS = 200

        /**
         * Reads at most [maxBytes] from [input] without buffering unbounded content into RAM.
         * Returns null if stream exceeds [maxBytes].
         */
        fun readBoundedUtf8(input: InputStream, maxBytes: Int = MAX_BACKUP_BYTES): String? {
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > maxBytes) return null
                out.write(buf, 0, read)
            }
            return out.toString(Charsets.UTF_8.name())
        }
    }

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
        // Security: never export Stealth Vault PIN hash in backups
        val settings = settingsRepository.getCurrent().copy(hiddenVaultPinHash = "")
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
        val goals = usageGoalDao.getAll().map {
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

    suspend fun previewFromUri(uri: Uri): Result<BackupPreview> = withContext(Dispatchers.IO) {
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                readBoundedUtf8(stream, MAX_BACKUP_BYTES)
            }
        }.getOrNull() ?: return@withContext Result.failure(
            IllegalArgumentException("Backup file is unreadable or exceeds 1.5 MB limit.")
        )
        previewFromJson(raw)
    }

    fun previewFromJson(rawJson: String): Result<BackupPreview> {
        if (rawJson.toByteArray(Charsets.UTF_8).size > MAX_BACKUP_BYTES) {
            return Result.failure(IllegalArgumentException("Backup file exceeds 1.5 MB limit."))
        }
        val payload = runCatching { json.decodeFromString<BackupPayload>(rawJson) }.getOrElse {
            return Result.failure(IllegalArgumentException("Invalid backup JSON format."))
        }
        if (payload.schemaVersion <= 0 || payload.schemaVersion > BackupPayload.CURRENT_SCHEMA_VERSION) {
            return Result.failure(
                IllegalArgumentException("Unsupported backup schema version: ${payload.schemaVersion}")
            )
        }
        return Result.success(
            BackupPreview(
                schemaVersion = payload.schemaVersion,
                exportedAtMillis = payload.exportedAtMillis,
                favoritesCount = payload.favorites.size,
                foldersCount = payload.folders.size,
                goalsCount = payload.usageGoals.size,
                rawJson = rawJson
            )
        )
    }

    suspend fun importFromUri(
        uri: Uri,
        mode: RestoreMode = RestoreMode.REPLACE,
        installedAppKeys: Set<String> = emptySet()
    ): RestoreResult = withContext(Dispatchers.IO) {
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                readBoundedUtf8(stream, MAX_BACKUP_BYTES)
            }
        }.getOrNull() ?: return@withContext RestoreResult.Failure(
            "Unable to read file or file exceeds 1.5 MB size limit."
        )
        importFromJson(raw, mode, installedAppKeys)
    }

    /**
     * Atomically restores Room + DataStore with automatic pre-restore safety snapshot & rollback on failure.
     */
    suspend fun importFromJson(
        rawJson: String,
        mode: RestoreMode = RestoreMode.REPLACE,
        installedAppKeys: Set<String> = emptySet()
    ): RestoreResult = withContext(Dispatchers.IO) {
        if (rawJson.toByteArray(Charsets.UTF_8).size > MAX_BACKUP_BYTES) {
            return@withContext RestoreResult.Failure("Backup file is too large (max 1.5 MB).")
        }
        val payload = runCatching { json.decodeFromString<BackupPayload>(rawJson) }.getOrElse {
            return@withContext RestoreResult.Failure("Invalid backup JSON format.")
        }
        if (payload.schemaVersion <= 0 || payload.schemaVersion > BackupPayload.CURRENT_SCHEMA_VERSION) {
            return@withContext RestoreResult.Failure(
                "Unsupported backup schema version: ${payload.schemaVersion}"
            )
        }

        // Cross-device user profile serial remapping helper
        val componentToLocalKey = installedAppKeys.mapNotNull { id ->
            AppKey.parse(id)?.let { "${it.packageName}/${it.className}" to id }
        }.toMap()

        fun resolveKey(rawKey: String): String? {
            val parsed = AppKey.parse(rawKey) ?: return null
            if (installedAppKeys.isEmpty() || rawKey in installedAppKeys) return rawKey
            return componentToLocalKey["${parsed.packageName}/${parsed.className}"] ?: rawKey
        }

        var skippedInvalid = 0
        val validFavorites = payload.favorites.take(MAX_FAVORITES).mapNotNull { fav ->
            val resolved = resolveKey(fav.appKey)
            if (resolved == null) {
                skippedInvalid++
                null
            } else resolved
        }.distinct()

        val validCustomizations = payload.customizations.take(MAX_CUSTOMIZATIONS).mapNotNull { c ->
            val resolved = resolveKey(c.appKey)
            if (resolved == null) {
                skippedInvalid++
                null
            } else {
                AppCustomizationEntity(
                    appKey = resolved,
                    customLabel = c.customLabel?.trim()?.take(60)?.takeIf { it.isNotEmpty() },
                    isHidden = c.isHidden,
                    isDistracting = c.isDistracting
                )
            }
        }

        val validFolders = payload.folders.take(MAX_FOLDERS).map { f ->
            f.copy(
                name = f.name.trim().take(40).ifBlank { "Folder" },
                appKeys = f.appKeys.mapNotNull { resolveKey(it) }.distinct()
            )
        }

        val validGoals = payload.usageGoals.take(MAX_USAGE_GOALS).filter {
            it.packageName.isNotBlank() && it.dailyLimitMinutes in 1..1440
        }.map { UsageGoalEntity(it.packageName.trim(), it.dailyLimitMinutes) }

        val sanitizedSettings = payload.settings.sanitized().copy(onboardingCompleted = true)

        // Save automatic pre-restore safety backup on internal storage
        val previousSettings = settingsRepository.getCurrent()
        runCatching {
            val safety = buildBackupPayload()
            File(context.filesDir, "pre_restore_safety_backup.json")
                .writeText(json.encodeToString(safety), Charsets.UTF_8)
        }

        return@withContext try {
            // Single atomic Room transaction — prevents partial restore on error!
            database.withTransaction {
                if (mode == RestoreMode.REPLACE) {
                    favoriteDao.clearAll()
                    customizationDao.clearAll()
                    folderDao.clearFolderApps()
                    folderDao.clearFolders()
                    usageGoalDao.clearAll()
                }

                val favStartOrder = if (mode == RestoreMode.MERGE) favoriteDao.nextSortOrder() else 0
                favoriteDao.upsertAll(
                    validFavorites.mapIndexed { idx, key ->
                        FavoriteAppEntity(appKey = key, sortOrder = favStartOrder + idx)
                    }
                )

                customizationDao.upsertAll(validCustomizations)

                val existingFolderOffset = if (mode == RestoreMode.MERGE) folderDao.getFolders().size else 0
                for ((index, folder) in validFolders.withIndex()) {
                    val newId = folderDao.upsertFolder(
                        FolderEntity(
                            name = folder.name,
                            sortOrder = existingFolderOffset + index,
                            showOnHome = folder.showOnHome
                        )
                    )
                    folder.appKeys.forEachIndexed { appIdx, key ->
                        folderDao.addAppToFolder(FolderAppEntity(newId, key, appIdx))
                    }
                }

                usageGoalDao.upsertAll(validGoals)
            }

            settingsRepository.replaceAll(sanitizedSettings)

            RestoreResult.Success(
                favoritesCount = validFavorites.size,
                foldersCount = validFolders.size,
                skippedInvalidKeys = skippedInvalid
            )
        } catch (t: Throwable) {
            // Roll back DataStore if it had changed
            runCatching { settingsRepository.replaceAll(previousSettings) }
            RestoreResult.Failure("Restore aborted safely: ${t.message ?: "database error"}")
        }
    }
}
