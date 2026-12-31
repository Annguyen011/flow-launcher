package com.flow.launcher.data.notifications

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.flow.launcher.domain.model.LauncherNotification
import com.flow.launcher.domain.model.MediaPlaybackState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Privacy-first NotificationListenerService:
 * - Never logs notification content.
 * - Never transmits notification content off-device.
 * - Supports badges, grouped previews, open, dismiss, and direct RemoteInput reply.
 * - Also bridges active MediaSession controls when Notification Access is granted.
 */
class FlowNotificationListenerService : NotificationListenerService() {

    private var activeMediaController: MediaController? = null

    private val mediaCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushMediaState(activeMediaController)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushMediaState(activeMediaController)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        serviceRef = WeakReference(this)
        NotificationBridge.setConnected(true)
        syncAllNotifications()
        refreshMediaSession()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        NotificationBridge.setConnected(false)
        NotificationBridge.updateNotifications(emptyList())
        detachMediaController()
        if (serviceRef?.get() === this) serviceRef = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        syncAllNotifications()
        refreshMediaSession()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        syncAllNotifications()
        refreshMediaSession()
    }

    private fun syncAllNotifications() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val mapped = active
            .filter { sbn ->
                val flags = sbn.notification.flags
                val isGroupSummary = (flags and Notification.FLAG_GROUP_SUMMARY) != 0
                !isGroupSummary && sbn.packageName != packageName
            }
            .map { sbn ->
                val extras = sbn.notification.extras
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                    ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
                val replyAction = sbn.notification.actions?.firstOrNull { action ->
                    action.remoteInputs?.isNotEmpty() == true && action.actionIntent != null
                }
                val isSensitive = sbn.notification.visibility == Notification.VISIBILITY_PRIVATE ||
                    sbn.notification.visibility == Notification.VISIBILITY_SECRET

                LauncherNotification(
                    key = sbn.key,
                    packageName = sbn.packageName,
                    title = title,
                    text = text,
                    timestamp = sbn.postTime,
                    isClearable = sbn.isClearable,
                    contentIntent = sbn.notification.contentIntent,
                    replyActionIntent = replyAction?.actionIntent,
                    remoteInput = replyAction?.remoteInputs?.firstOrNull(),
                    isSensitive = isSensitive
                )
            }
            .sortedByDescending { it.timestamp }
        NotificationBridge.updateNotifications(mapped)
    }

    private fun refreshMediaSession() {
        runCatching {
            val msm = getSystemService(MediaSessionManager::class.java) ?: return
            val comp = ComponentName(this, FlowNotificationListenerService::class.java)
            val controllers = msm.getActiveSessions(comp)
            val best = controllers.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: controllers.firstOrNull()

            if (best?.sessionToken != activeMediaController?.sessionToken) {
                detachMediaController()
                activeMediaController = best
                activeMediaController?.registerCallback(mediaCallback)
            }
            pushMediaState(activeMediaController)
        }
    }

    private fun detachMediaController() {
        runCatching { activeMediaController?.unregisterCallback(mediaCallback) }
        activeMediaController = null
    }

    private fun pushMediaState(controller: MediaController?) {
        if (controller == null) {
            NotificationBridge.updateMediaState(MediaPlaybackState())
            return
        }
        val meta = controller.metadata
        val state = controller.playbackState
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
        val isPlaying = state?.state == PlaybackState.STATE_PLAYING
        NotificationBridge.updateMediaState(
            MediaPlaybackState(
                title = title,
                artist = artist,
                isPlaying = isPlaying,
                packageName = controller.packageName.orEmpty()
            )
        )
    }

    fun dismissNotification(key: String) {
        runCatching { cancelNotification(key) }
    }

    fun mediaPlayPause() {
        val ctrl = activeMediaController ?: return
        val isPlaying = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
        if (isPlaying) ctrl.transportControls.pause() else ctrl.transportControls.play()
    }

    fun mediaNext() {
        activeMediaController?.transportControls?.skipToNext()
    }

    fun mediaPrevious() {
        activeMediaController?.transportControls?.skipToPrevious()
    }

    companion object {
        @Volatile
        private var serviceRef: WeakReference<FlowNotificationListenerService>? = null

        fun getInstance(): FlowNotificationListenerService? = serviceRef?.get()
    }
}

object NotificationBridge {
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _notifications = MutableStateFlow<List<LauncherNotification>>(emptyList())
    val notifications: StateFlow<List<LauncherNotification>> = _notifications.asStateFlow()

    private val _mediaState = MutableStateFlow(MediaPlaybackState())
    val mediaState: StateFlow<MediaPlaybackState> = _mediaState.asStateFlow()

    fun setConnected(connected: Boolean) {
        _isConnected.value = connected
    }

    fun updateNotifications(list: List<LauncherNotification>) {
        _notifications.value = list
    }

    fun updateMediaState(state: MediaPlaybackState) {
        _mediaState.value = state
    }
}

@Singleton
class NotificationRepository @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context
) {
    val notifications: StateFlow<List<LauncherNotification>> = NotificationBridge.notifications
    val mediaState: StateFlow<MediaPlaybackState> = NotificationBridge.mediaState
    val isListenerConnected: StateFlow<Boolean> = NotificationBridge.isConnected

    fun hasNotificationAccess(): Boolean {
        return NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
    }

    fun createNotificationAccessIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun openNotification(notification: LauncherNotification): Boolean {
        return runCatching {
            notification.contentIntent?.send()
            true
        }.getOrDefault(false)
    }

    fun dismissNotification(notification: LauncherNotification) {
        if (!notification.isClearable) return
        FlowNotificationListenerService.getInstance()?.dismissNotification(notification.key)
    }

    fun sendDirectReply(notification: LauncherNotification, replyText: String): Boolean {
        val actionIntent = notification.replyActionIntent ?: return false
        val remoteInput = notification.remoteInput ?: return false
        if (replyText.isBlank()) return false
        return runCatching {
            val fillIn = Intent()
            val bundle = Bundle().apply {
                putCharSequence(remoteInput.resultKey, replyText.trim())
            }
            android.app.RemoteInput.addResultsToIntent(arrayOf(remoteInput), fillIn, bundle)
            actionIntent.send(context, 0, fillIn)
            true
        }.getOrDefault(false)
    }

    fun mediaPlayPause() = FlowNotificationListenerService.getInstance()?.mediaPlayPause()
    fun mediaNext() = FlowNotificationListenerService.getInstance()?.mediaNext()
    fun mediaPrevious() = FlowNotificationListenerService.getInstance()?.mediaPrevious()
}
