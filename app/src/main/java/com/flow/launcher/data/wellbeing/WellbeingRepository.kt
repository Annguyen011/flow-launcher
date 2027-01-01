package com.flow.launcher.data.wellbeing

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import com.flow.launcher.core.database.UsageGoalDao
import com.flow.launcher.core.database.UsageGoalEntity
import com.flow.launcher.domain.model.AppItem
import com.flow.launcher.domain.model.AppUsageSummary
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

data class SystemRecentSnapshot(
    val activePackagesLastUsedMs: Map<String, Long> = emptyMap(),
    val closedPackagesAtMs: Map<String, Long> = emptyMap(),
    val stoppedPackages: Set<String> = emptySet(),
    val bootTimeMs: Long = 0L,
    val returnedDirectlyFromSystemRecents: Boolean = false,
    val systemRecentsTimestampMs: Long = 0L,
    val hasUsageAccess: Boolean = false
)

@Singleton
class WellbeingRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val usageGoalDao: UsageGoalDao
) {
    val usageGoals: Flow<List<UsageGoalEntity>> = usageGoalDao.observeAll()

    @Volatile
    private var cachedDayStamp: String = ""

    @Volatile
    private var lastLoadedAtMs: Long = 0L

    @Volatile
    private var cachedUsage: List<AppUsageSummary> = emptyList()

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun createUsageAccessSettingsIntent(): Intent =
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    suspend fun setDailyGoal(packageName: String, limitMinutes: Int) {
        if (limitMinutes <= 0) {
            usageGoalDao.delete(packageName)
        } else {
            usageGoalDao.upsert(UsageGoalEntity(packageName, limitMinutes))
        }
        lastLoadedAtMs = 0L // invalidate TTL cache
    }

    /**
     * Loads today's app usage with a 5-minute TTL cache and automatic day/timezone rollover detection.
     * Note: Android UsageStatsManager provides OS-level usage statistics only when granted by the user;
     * Flow Launcher never claims to block or terminate system apps.
     */
    suspend fun loadTodayUsage(
        installedApps: List<AppItem>,
        forceRefresh: Boolean = false
    ): List<AppUsageSummary> = withContext(Dispatchers.IO) {
        if (!hasUsageStatsPermission()) {
            cachedUsage = emptyList()
            return@withContext emptyList()
        }

        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        val todayStamp = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}-${TimeZone.getDefault().id}"
        val ttlValid = !forceRefresh &&
            cachedDayStamp == todayStamp &&
            (now - lastLoadedAtMs) < 5 * 60 * 1000L &&
            cachedUsage.isNotEmpty()
        if (ttlValid) return@withContext cachedUsage

        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return@withContext emptyList()
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val stats = runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDay, now)
        }.getOrDefault(emptyList())

        val labelByPkg = installedApps.associate { it.packageName to it.displayLabel }
        val goalByPkg = usageGoalDao.observeAll().first().associate { it.packageName to it.dailyLimitMinutes }

        val totalsByPkg = HashMap<String, Long>()
        for (s in stats) {
            if (s.totalTimeInForeground <= 0L) continue
            totalsByPkg[s.packageName] = (totalsByPkg[s.packageName] ?: 0L) + s.totalTimeInForeground
        }

        val result = totalsByPkg.entries
            .filter { it.key in labelByPkg }
            .map { (pkg, ms) ->
                val mins = (ms / 60_000L).toInt()
                AppUsageSummary(
                    packageName = pkg,
                    label = labelByPkg[pkg] ?: pkg,
                    totalMinutesToday = mins,
                    dailyGoalMinutes = goalByPkg[pkg]
                )
            }
            .filter { it.totalMinutesToday > 0 || it.dailyGoalMinutes != null }
            .sortedByDescending { it.totalMinutesToday }

        cachedDayStamp = todayStamp
        lastLoadedAtMs = now
        cachedUsage = result
        result
    }

    /**
     * Synchronizes Flow Launcher's recent apps state with real Android OS signals:
     * 1. Boot timestamp (SystemClock.elapsedRealtime) — prunes pre-reboot ghost entries (zero permissions).
     * 2. ApplicationInfo.FLAG_STOPPED — detects force-stopped / OEM-frozen apps (zero permissions).
     * 3. UsageStatsManager.queryEvents() (when Usage Access is granted) — syncs apps opened outside Flow,
     *    filters out OEM/Transsion/itelOS Recents launcher packages, and detects direct return from System Recents.
     */
    suspend fun querySystemRecentSnapshot(
        candidatePackagesToCheckStopped: Set<String>
    ): SystemRecentSnapshot = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val now = System.currentTimeMillis()
        val bootTimeMs = (now - SystemClock.elapsedRealtime()).coerceAtLeast(0L)

        // Dynamically discover all installed HOME launcher packages (covers Transsion/itelOS, OPPO, Xiaomi, Samsung, Pixel)
        val homeLauncherPackages = runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(homeIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(homeIntent, 0)
            }
            resolved.mapNotNull { it.activityInfo?.packageName }.toSet()
        }.getOrDefault(emptySet())

        val systemRecentsPackages = homeLauncherPackages + setOf(
            "com.android.systemui",
            "com.transsion.hilauncher",
            "com.transsion.XOSLauncher",
            "com.transsion.launcher",
            "com.transsion.os.launcher",
            "com.itel.launcher",
            "com.android.launcher3"
        ) - context.packageName

        val stopped = HashSet<String>()
        for (pkg in candidatePackagesToCheckStopped) {
            if (pkg.isBlank() || pkg == context.packageName) continue
            val isStopped = runCatching {
                val info = pm.getApplicationInfo(pkg, 0)
                (info.flags and ApplicationInfo.FLAG_STOPPED) != 0
            }.getOrDefault(false)
            if (isStopped) stopped.add(pkg)
        }

        val hasAccess = hasUsageStatsPermission()
        if (!hasAccess) {
            return@withContext SystemRecentSnapshot(
                stoppedPackages = stopped,
                bootTimeMs = bootTimeMs,
                hasUsageAccess = false
            )
        }

        val usm = context.getSystemService(UsageStatsManager::class.java)
            ?: return@withContext SystemRecentSnapshot(
                stoppedPackages = stopped,
                bootTimeMs = bootTimeMs,
                hasUsageAccess = false
            )

        // Only scan events since last boot (capped at 6 hours) so pre-reboot apps never resurface
        val windowStart = maxOf(bootTimeMs, now - 6L * 60L * 60L * 1000L)
        val events = runCatching { usm.queryEvents(windowStart, now) }.getOrNull()
            ?: return@withContext SystemRecentSnapshot(
                stoppedPackages = stopped,
                bootTimeMs = bootTimeMs,
                hasUsageAccess = true
            )

        val lastResumedMs = HashMap<String, Long>()
        var lastNonSelfForegroundPkg: String? = null
        var lastNonSelfForegroundTs = 0L
        val event = UsageEvents.Event()

        while (events.hasNextEvent()) {
            if (!events.getNextEvent(event)) break
            val pkg = event.packageName ?: continue
            if (pkg == context.packageName) continue

            @Suppress("DEPRECATION")
            val isResumed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }

            if (isResumed) {
                if (event.timeStamp >= lastNonSelfForegroundTs) {
                    lastNonSelfForegroundPkg = pkg
                    lastNonSelfForegroundTs = event.timeStamp
                }
                if (pkg !in systemRecentsPackages) {
                    lastResumedMs[pkg] = event.timeStamp
                }
            }
        }

        // Detect if the user came straight back to Flow from Android/itelOS System Recents
        val returnedFromSystemRecents = lastNonSelfForegroundPkg != null &&
            lastNonSelfForegroundPkg in systemRecentsPackages &&
            (now - lastNonSelfForegroundTs) <= 12_000L

        // Also check FLAG_STOPPED for any recently-seen packages from UsageEvents
        for (pkg in lastResumedMs.keys) {
            if (pkg in stopped) continue
            val isStopped = runCatching {
                val info = pm.getApplicationInfo(pkg, 0)
                (info.flags and ApplicationInfo.FLAG_STOPPED) != 0
            }.getOrDefault(false)
            if (isStopped) stopped.add(pkg)
        }

        val activeLastUsed = HashMap<String, Long>()
        for ((pkg, resumedTs) in lastResumedMs) {
            if (pkg in stopped) continue
            if (resumedTs < bootTimeMs) continue
            activeLastUsed[pkg] = resumedTs
        }

        SystemRecentSnapshot(
            activePackagesLastUsedMs = activeLastUsed,
            closedPackagesAtMs = emptyMap(),
            stoppedPackages = stopped,
            bootTimeMs = bootTimeMs,
            returnedDirectlyFromSystemRecents = returnedFromSystemRecents,
            systemRecentsTimestampMs = if (returnedFromSystemRecents) lastNonSelfForegroundTs else 0L,
            hasUsageAccess = true
        )
    }
}
