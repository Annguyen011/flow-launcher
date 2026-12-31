package com.flow.launcher.data.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.Bundle
import com.flow.launcher.core.database.WidgetSlotDao
import com.flow.launcher.core.database.WidgetSlotEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WidgetHostManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val widgetSlotDao: WidgetSlotDao
) {
    companion object {
        const val APPWIDGET_HOST_ID = 0x464C4F57 // "FLOW"
    }

    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
    val appWidgetHost: AppWidgetHost = AppWidgetHost(context, APPWIDGET_HOST_ID)

    val widgetSlots: Flow<List<WidgetSlotEntity>> = widgetSlotDao.observeAll()

    fun startListening() {
        runCatching { appWidgetHost.startListening() }
    }

    fun stopListening() {
        runCatching { appWidgetHost.stopListening() }
    }

    fun getInstalledProviders(): List<AppWidgetProviderInfo> {
        return runCatching { appWidgetManager.installedProviders }
            .getOrDefault(emptyList())
            .sortedBy { it.loadLabel(context.packageManager).lowercase() }
    }

    fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteWidgetId(appWidgetId: Int) {
        runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
    }

    fun tryBindWidget(appWidgetId: Int, info: AppWidgetProviderInfo): Boolean {
        return runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, info.profile, info.provider, null)
        }.getOrDefault(false)
    }

    fun createHostView(hostContext: Context, appWidgetId: Int): AppWidgetHostView? {
        val info = appWidgetManager.getAppWidgetInfo(appWidgetId) ?: return null
        return runCatching {
            appWidgetHost.createView(hostContext, appWidgetId, info).apply {
                setAppWidget(appWidgetId, info)
            }
        }.getOrNull()
    }

    fun updateWidgetSize(view: AppWidgetHostView, widthDp: Int, heightDp: Int) {
        runCatching {
            val options = Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
            }
            view.updateAppWidgetOptions(options)
        }
    }

    suspend fun saveWidgetSlot(appWidgetId: Int, stackId: Int = 0, heightDp: Int = 180) {
        val existing = widgetSlotDao.getAll().filter { it.stackId == stackId }
        widgetSlotDao.upsert(
            WidgetSlotEntity(
                appWidgetId = appWidgetId,
                stackId = stackId,
                sortOrder = existing.size,
                heightDp = heightDp.coerceIn(96, 480)
            )
        )
    }

    suspend fun resizeWidgetSlot(appWidgetId: Int, heightDp: Int) {
        widgetSlotDao.updateHeight(appWidgetId, heightDp.coerceIn(96, 480))
    }

    suspend fun removeWidgetSlot(appWidgetId: Int) {
        widgetSlotDao.delete(appWidgetId)
        deleteWidgetId(appWidgetId)
    }
}
