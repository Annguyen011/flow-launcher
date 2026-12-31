package com.flow.launcher.data.apps

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import com.flow.launcher.core.common.AppKey
import com.flow.launcher.core.database.AppCustomizationDao
import com.flow.launcher.core.database.AppCustomizationEntity
import com.flow.launcher.core.database.FavoriteAppEntity
import com.flow.launcher.core.database.FavoriteDao
import com.flow.launcher.core.database.FolderAppEntity
import com.flow.launcher.core.database.FolderDao
import com.flow.launcher.core.database.FolderEntity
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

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
    private val iconCache: AppIconCache
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val myUserHandle = Process.myUserHandle()

    private val rawInstalledApps = MutableStateFlow<List<RawInstalledApp>>(emptyList())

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

    private val launcherCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            iconCache.clear()
            refreshInstalledApps()
        }

        override fun onPackageAdded(packageName: String?, user: UserHandle?) {
            refreshInstalledApps()
        }

        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            iconCache.clear()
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
            val loaded = queryAllLaunchableApps()
            rawInstalledApps.value = loaded
            // Warm icon cache in background so A-Z scrubbing and LazyColumn scrolling hit 100% RAM cache
            loaded.forEach { raw ->
                if (iconCache.getCached(raw.key.id) == null) {
                    iconCache.loadIcon(
                        cacheKey = raw.key.id,
                        componentName = raw.key.toComponentName(),
                        userHandle = raw.userHandle
                    )
                }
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
                // Don't list Flow Launcher itself inside its own app list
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

    fun launchApp(app: AppItem, sourceBounds: Rect? = null): Boolean {
        val launched = runCatching {
            launcherApps?.startMainActivity(
                app.key.toComponentName(),
                app.userHandle,
                sourceBounds,
                null
            )
            true
        }.getOrElse {
            // Fallback to package launch intent
            runCatching {
                val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    true
                } else false
            }.getOrDefault(false)
        }

        if (launched) {
            scope.launch {
                val existing = customizationDao.get(app.id) ?: AppCustomizationEntity(appKey = app.id)
                customizationDao.upsert(
                    existing.copy(
                        launchCount = existing.launchCount + 1,
                        lastLaunchedAt = System.currentTimeMillis()
                    )
                )
            }
        }
        return launched
    }

    fun openAppInfo(app: AppItem) {
        runCatching {
            launcherApps?.startAppDetailsActivity(
                app.key.toComponentName(),
                app.userHandle,
                null,
                null
            )
        }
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
        }
    }

    suspend fun setAppDistracting(appKey: String, distracting: Boolean) {
        val existing = customizationDao.get(appKey) ?: AppCustomizationEntity(appKey = appKey)
        customizationDao.upsert(existing.copy(isDistracting = distracting))
    }

    suspend fun dismissRecentApp(appKey: String) {
        val existing = customizationDao.get(appKey) ?: return
        customizationDao.upsert(existing.copy(lastLaunchedAt = 0L))
    }

    suspend fun clearAllRecentApps() {
        val all = customizationDao.getAll()
        val updated = all.filter { it.lastLaunchedAt > 0L }.map { it.copy(lastLaunchedAt = 0L) }
        if (updated.isNotEmpty()) {
            customizationDao.upsertAll(updated)
        }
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
}
