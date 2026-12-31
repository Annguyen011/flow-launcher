package com.flow.launcher.data.apps

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Rect
import android.net.Uri
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import com.flow.launcher.core.common.AppKey
import com.flow.launcher.core.database.AppCustomizationDao
import com.flow.launcher.core.database.AppCustomizationEntity
import com.flow.launcher.core.database.AppTimeHabitDao
import com.flow.launcher.core.database.FavoriteAppEntity
import com.flow.launcher.core.database.FavoriteDao
import com.flow.launcher.core.database.FolderAppEntity
import com.flow.launcher.core.database.FolderDao
import com.flow.launcher.core.database.FolderEntity
import com.flow.launcher.core.database.PinnedRecentDao
import com.flow.launcher.core.database.PinnedRecentEntity
import com.flow.launcher.core.platform.AppIconCache
import com.flow.launcher.domain.model.AppItem
import com.flow.launcher.domain.model.AppShortcutItem
import com.flow.launcher.domain.model.FolderModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

sealed interface LaunchResult {
    data object Success : LaunchResult
    data class Failure(val reason: String) : LaunchResult
}

private data class RawInstalledApp(
    val key: AppKey,
    val userHandle: UserHandle,
    val label: String,
    val isWorkProfile: Boolean
)

@Singleton
class AppRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val favoriteDao: FavoriteDao,
    private val customizationDao: AppCustomizationDao,
    private val folderDao: FolderDao,
    private val habitDao: AppTimeHabitDao,
    private val pinnedRecentDao: PinnedRecentDao,
    private val iconCache: AppIconCache
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val myUserHandle = Process.myUserHandle()

    private val rawInstalledApps = MutableStateFlow<List<RawInstalledApp>>(emptyList())
    private val _isLoadingApps = MutableStateFlow(true)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    val allApps: StateFlow<List<AppItem>> = combine(
        rawInstalledApps,
        favoriteDao.observeAll(),
        customizationDao.observeAll()
    ) { installed, favorites, customizations ->
        val favMap = favorites.associateBy { it.appKey }
        val custMap = customizations.associateBy { it.appKey }

        installed.map { raw ->
            val fav = favMap[raw.key.id]
            val cust = custMap[raw.key.id]
            AppItem(
                key = raw.key,
                userHandle = raw.userHandle,
                originalLabel = raw.label,
                customLabel = cust?.customLabel,
                customIconPackage = cust?.customIconPackage,
                customIconDrawable = cust?.customIconDrawable,
                isFavorite = fav != null,
                favoriteOrder = fav?.sortOrder ?: Int.MAX_VALUE,
                isHidden = cust?.isHidden ?: false,
                isDistracting = cust?.isDistracting ?: false,
                launchCount = cust?.launchCount ?: 0,
                lastLaunchedAt = cust?.lastLaunchedAt ?: 0L,
                isWorkProfile = raw.isWorkProfile
            )
        }.sortedBy { it.displayLabel.lowercase() }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    val folders: Flow<List<FolderModel>> = combine(
        folderDao.observeFolders(),
        folderDao.observeFolderApps()
    ) { folderEntities, folderApps ->
        val grouped = folderApps.groupBy { it.folderId }
        folderEntities.map { folder ->
            FolderModel(
                id = folder.id,
                name = folder.name,
                sortOrder = folder.sortOrder,
                showOnHome = folder.showOnHome,
                appKeys = grouped[folder.id].orEmpty()
                    .sortedBy { it.sortOrder }
                    .map { it.appKey }
            )
        }
    }

    val pinnedRecentKeys: Flow<Set<String>> = pinnedRecentDao.observeAll()
        .map { list -> list.map { it.appKey }.toSet() }

    fun observeSmartHabitKeysForNow(): Flow<List<String>> =
        habitDao.observeAll().map { all ->
            val bucket = currentTimeBucket()
            all.filter { it.timeBucket == bucket }
                .sortedByDescending { it.launchCount }
                .take(8)
                .map { it.appKey }
        }

    private val launcherCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            iconCache.evictPackage(packageName)
            refreshInstalledApps()
        }

        override fun onPackageAdded(packageName: String?, user: UserHandle?) {
            refreshInstalledApps()
        }

        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            iconCache.evictPackage(packageName)
            refreshInstalledApps()
        }

        override fun onPackagesAvailable(
            packageNames: Array<out String>?,
            user: UserHandle?,
            replacing: Boolean
        ) {
            refreshInstalledApps()
        }

        override fun onPackagesUnavailable(
            packageNames: Array<out String>?,
            user: UserHandle?,
            replacing: Boolean
        ) {
            refreshInstalledApps()
        }
    }

    init {
        runCatching { launcherApps?.registerCallback(launcherCallback) }
        refreshInstalledApps()
    }

    fun refreshInstalledApps() {
        scope.launch {
            _isLoadingApps.value = true
            try {
                val loaded = queryAllLaunchableApps()
                // Preserve previous valid snapshot if LauncherApps transiently returns empty due to system error
                if (loaded.isNotEmpty() || rawInstalledApps.value.isEmpty()) {
                    rawInstalledApps.value = loaded
                }
                // Light background icon warmup only for uncached top apps
                rawInstalledApps.value.take(120).forEach { raw ->
                    if (iconCache.getCachedBitmap(raw.key.id) == null) {
                        iconCache.loadBitmap(
                            cacheKey = raw.key.id,
                            componentName = raw.key.toComponentName(),
                            userHandle = raw.userHandle
                        )
                    }
                }
            } finally {
                _isLoadingApps.value = false
            }
        }
    }

    private fun queryAllLaunchableApps(): List<RawInstalledApp> {
        val la = launcherApps ?: return emptyList()
        val um = userManager ?: return emptyList()
        val profiles = runCatching { um.userProfiles }.getOrDefault(listOf(myUserHandle))
        val result = ArrayList<RawInstalledApp>(160)
        val selfPkg = context.packageName

        for (profile in profiles) {
            val serial = um.getSerialNumberForUser(profile)
            val isWork = profile != myUserHandle
            val activities: List<LauncherActivityInfo> = runCatching {
                la.getActivityList(null, profile)
            }.getOrDefault(emptyList())

            for (info in activities) {
                val comp = info.componentName
                if (comp.packageName == selfPkg) continue
                val label = info.label?.toString()?.trim().orEmpty().ifBlank { comp.packageName }
                result.add(
                    RawInstalledApp(
                        key = AppKey(comp.packageName, comp.className, serial),
                        userHandle = profile,
                        label = label,
                        isWorkProfile = isWork
                    )
                )
            }
        }
        return result
    }

    /**
     * Safely launches an app honoring exact UserHandle (never crosses Work -> Personal Profile),
     * handling SecurityException / ActivityNotFoundException / uninstalled / disabled apps,
     * and atomically incrementing launch stats ONLY when launch actually succeeds.
     */
    fun launchApp(app: AppItem, sourceBounds: Rect? = null): LaunchResult {
        val la = launcherApps
        val comp = app.key.toComponentName()

        val result: LaunchResult = if (la != null) {
            try {
                if (!la.isActivityEnabled(comp, app.userHandle)) {
                    LaunchResult.Failure("App is disabled or unavailable.")
                } else {
                    la.startMainActivity(comp, app.userHandle, sourceBounds, null)
                    LaunchResult.Success
                }
            } catch (e: SecurityException) {
                LaunchResult.Failure("Permission denied launching ${app.displayLabel}.")
            } catch (e: ActivityNotFoundException) {
                refreshInstalledApps()
                LaunchResult.Failure("${app.displayLabel} is no longer installed.")
            } catch (t: Throwable) {
                LaunchResult.Failure("Could not open ${app.displayLabel}.")
            }
        } else {
            // Never fallback to personal package launch if app belongs to a Work Profile!
            if (app.isWorkProfile) {
                LaunchResult.Failure("Work profile launcher service unavailable.")
            } else {
                try {
                    val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                    if (intent != null) {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                        LaunchResult.Success
                    } else {
                        LaunchResult.Failure("${app.displayLabel} cannot be launched.")
                    }
                } catch (e: SecurityException) {
                    LaunchResult.Failure("Permission denied launching ${app.displayLabel}.")
                } catch (e: ActivityNotFoundException) {
                    LaunchResult.Failure("${app.displayLabel} is not installed.")
                }
            }
        }

        if (result is LaunchResult.Success && !app.isHidden) {
            val now = System.currentTimeMillis()
            val bucket = currentTimeBucket()
            scope.launch {
                // Atomic SQL increment — eliminates read-modify-write race conditions
                // Hidden apps are intentionally launched zero-trace (never recorded in Recents or Habits)
                customizationDao.recordSuccessfulLaunch(app.id, now)
                habitDao.recordHabit(app.id, bucket)
            }
        }
        return result
    }

    /**
     * Opens official Android App Info / Force Stop screen for [app].
     * Uses LauncherApps.startAppDetailsActivity() first (Work-Profile aware),
     * falling back to Settings.ACTION_APPLICATION_DETAILS_SETTINGS only for personal profile apps.
     */
    fun openAppInfo(app: AppItem): Boolean {
        val la = launcherApps
        if (la != null) {
            val viaLauncherApps = runCatching {
                la.startAppDetailsActivity(
                    app.key.toComponentName(),
                    app.userHandle,
                    null,
                    null
                )
                true
            }.getOrDefault(false)
            if (viaLauncherApps) return true
        }
        if (app.isWorkProfile) return false
        return runCatching {
            val intent = Intent(
                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${app.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun requestUninstall(app: AppItem) {
        runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:${app.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    suspend fun getAppShortcuts(app: AppItem): List<AppShortcutItem> = withContext(Dispatchers.IO) {
        val la = launcherApps ?: return@withContext emptyList()
        if (!la.hasShortcutHostPermission()) return@withContext emptyList()
        val query = LauncherApps.ShortcutQuery().apply {
            setPackage(app.packageName)
            setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )
        }
        runCatching {
            val list: List<ShortcutInfo> = la.getShortcuts(query, app.userHandle).orEmpty()
            list.take(5).map { s ->
                AppShortcutItem(
                    id = s.id,
                    packageName = s.`package`,
                    shortLabel = s.shortLabel?.toString().orEmpty().ifBlank { s.id },
                    longLabel = s.longLabel?.toString().orEmpty(),
                    userHandle = app.userHandle
                )
            }
        }.getOrDefault(emptyList())
    }

    fun launchShortcut(shortcut: AppShortcutItem) {
        runCatching {
            launcherApps?.startShortcut(
                shortcut.packageName,
                shortcut.id,
                null,
                null,
                shortcut.userHandle
            )
        }
    }

    suspend fun toggleFavorite(app: AppItem) {
        if (app.isFavorite) {
            favoriteDao.delete(app.id)
        } else {
            val nextOrder = favoriteDao.nextSortOrder()
            favoriteDao.upsert(FavoriteAppEntity(appKey = app.id, sortOrder = nextOrder))
        }
    }

    suspend fun reorderFavorites(orderedAppKeys: List<String>) {
        val entities = orderedAppKeys.mapIndexed { index, key ->
            FavoriteAppEntity(appKey = key, sortOrder = index)
        }
        favoriteDao.clearAll()
        favoriteDao.upsertAll(entities)
    }

    suspend fun renameApp(appKey: String, customLabel: String?) {
        val existing = customizationDao.get(appKey) ?: AppCustomizationEntity(appKey = appKey)
        customizationDao.upsert(
            existing.copy(customLabel = customLabel?.trim()?.takeIf { it.isNotEmpty() })
        )
    }

    suspend fun setAppHidden(appKey: String, hidden: Boolean) {
        val existing = customizationDao.get(appKey) ?: AppCustomizationEntity(appKey = appKey)
        customizationDao.upsert(existing.copy(isHidden = hidden))
        if (hidden) {
            favoriteDao.delete(appKey)
            pinnedRecentDao.unpin(appKey)
            customizationDao.clearLastLaunchedAt(appKey)
        }
    }

    suspend fun setAppDistracting(appKey: String, distracting: Boolean) {
        val existing = customizationDao.get(appKey) ?: AppCustomizationEntity(appKey = appKey)
        customizationDao.upsert(existing.copy(isDistracting = distracting))
    }

    /**
     * Removes an app from Flow's Recent History atomically (never overwrites launchCount).
     * Optionally also removes its pin if [alsoUnpin] is true.
     */
    suspend fun dismissRecentApp(appKey: String, alsoUnpin: Boolean = true) {
        customizationDao.clearLastLaunchedAt(appKey)
        if (alsoUnpin) {
            pinnedRecentDao.unpin(appKey)
        }
    }

    /**
     * Clears Flow's Recent History atomically.
     * Preserves pinned entries unless [includePinned] is true.
     */
    suspend fun clearAllRecentApps(includePinned: Boolean = false) {
        customizationDao.clearAllLastLaunchedAt()
        if (includePinned) {
            pinnedRecentDao.clearAll()
        }
    }

    suspend fun togglePinRecent(appKey: String, currentlyPinned: Boolean) {
        if (currentlyPinned) pinnedRecentDao.unpin(appKey)
        else pinnedRecentDao.pin(PinnedRecentEntity(appKey, System.currentTimeMillis()))
    }

    suspend fun createFolder(name: String, showOnHome: Boolean = true): Long {
        val existing = folderDao.getFolders()
        return folderDao.upsertFolder(
            FolderEntity(
                name = name.trim().ifBlank { "Folder" },
                sortOrder = existing.size,
                showOnHome = showOnHome
            )
        )
    }

    suspend fun renameFolder(folderId: Long, newName: String) {
        val folder = folderDao.getFolders().firstOrNull { it.id == folderId } ?: return
        folderDao.upsertFolder(folder.copy(name = newName.trim().ifBlank { folder.name }))
    }

    suspend fun deleteFolder(folderId: Long) {
        folderDao.deleteFolderWithApps(folderId)
    }

    suspend fun addAppToFolder(folderId: Long, appKey: String) {
        val existing = folderDao.getFolderApps().filter { it.folderId == folderId }
        folderDao.addAppToFolder(
            FolderAppEntity(folderId = folderId, appKey = appKey, sortOrder = existing.size)
        )
    }

    suspend fun removeAppFromFolder(folderId: Long, appKey: String) {
        folderDao.removeAppFromFolder(folderId, appKey)
    }

    companion object {
        /** 0 = Morning (5-10), 1 = Work/Day (11-17), 2 = Evening (18-21), 3 = Night (22-4) */
        fun currentTimeBucket(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): Int = when (hourOfDay) {
            in 5..10 -> 0
            in 11..17 -> 1
            in 18..21 -> 2
            else -> 3
        }
    }
}
