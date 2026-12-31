package com.flow.launcher.data.wellbeing

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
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
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WellbeingRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val usageGoalDao: UsageGoalDao
) {
    val usageGoals: Flow<List<UsageGoalEntity>> = usageGoalDao.observeAll()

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
    }

    suspend fun loadTodayUsage(installedApps: List<AppItem>): List<AppUsageSummary> =
        withContext(Dispatchers.IO) {
            if (!hasUsageStatsPermission()) return@withContext emptyList()
            val usm = context.getSystemService(UsageStatsManager::class.java) ?: return@withContext emptyList()
            val now = System.currentTimeMillis()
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

            totalsByPkg.entries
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
        }
}
