package com.flow.launcher.data.notifications

import android.app.KeyguardManager
import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.UserManager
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
 * - Never logs notification content to Logcat.
 * - Never persists notification content to disk or transmits it off-device.
 * - Detects OTP / verification codes & private visibility & locked-device state.
 * - Separates Personal vs Work Profile notifications cleanly.
 * - Clears all state immediately when disconnected or permission is revoked.
 */
class FlowNotificationListenerService : NotificationListenerService() {

    private var activeMediaController: MediaController? = null
    private var sessionsChangedListener: MediaSessionManager.OnActiveSessionsChangedListener? = null

    private val mediaCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            val st = state?.state
            if (st == PlaybackState.STATE_STOPPED || st == PlaybackState.STATE_NONE || st == PlaybackState.STATE_ERROR) {
                refreshMediaSession()
            } else {
                pushMediaState(activeMediaController)
            }
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushMediaState(activeMediaController)
        }

        override fun onSessionDestroyed() {
            detachMediaController()
            refreshMediaSession()
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        serviceRef = WeakReference(this)
        NotificationBridge.setConnected(true)
        registerActiveSessionsListener()
        syncAllNotifications()
        refreshMediaSession()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        NotificationBridge.clearAll()
        unregisterActiveSessionsListener()
        detachMediaController()
        if (serviceRef?.get() === this) serviceRef = null
    }

    private fun registerActiveSessionsListener() {
        runCatching {
            val msm = getSystemService(MediaSessionManager::class.java) ?: return
            val comp = ComponentName(this, FlowNotificationListenerService::class.java)
            unregisterActiveSessionsListener()
            val listener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
                bindBestController(controllers.orEmpty())
            }
            msm.addOnActiveSessionsChangedListener(listener, comp)
            sessionsChangedListener = listener
        }
    }

    private fun unregisterActiveSessionsListener() {
        val listener = sessionsChangedListener ?: return
        sessionsChangedListener = null
        runCatching {
            getSystemService(MediaSessionManager::class.java)?.removeOnActiveSessionsChangedListener(listener)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // Only dismiss system status-bar notifications for hidden apps if user explicitly enabled opt-in setting!
        if (sbn != null &&
            NotificationBridge.autoDismissHiddenSystemNotifications &&
            sbn.packageName in NotificationBridge.hiddenPackages &&
            sbn.isClearable
        ) {
            runCatching { cancelNotification(sbn.key) }
        }
        syncAllNotifications()
        refreshMediaSession()
    }

    fun purgeHiddenNotifications() {
        if (!NotificationBridge.autoDismissHiddenSystemNotifications) return
        val hidden = NotificationBridge.hiddenPackages
        if (hidden.isEmpty()) return
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        for (sbn in active) {
            if (sbn.packageName in hidden && sbn.isClearable) {
                runCatching { cancelNotification(sbn.key) }
            }
        }
        syncAllNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        syncAllNotifications()
        refreshMediaSession()
    }

    private fun syncAllNotifications() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val keyguard = getSystemService(KeyguardManager::class.java)
        val deviceLocked = keyguard?.isDeviceLocked == true
        val um = getSystemService(UserManager::class.java)

        val hiddenPkgs = NotificationBridge.hiddenPackages
        val mapped = active
            .filter { sbn ->
                val flags = sbn.notification.flags
                val isGroupSummary = (flags and Notification.FLAG_GROUP_SUMMARY) != 0
                !isGroupSummary && sbn.packageName != packageName && sbn.packageName !in hiddenPkgs
            }
            .map { sbn ->
                val extras = sbn.notification.extras
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                    ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
                val replyAction = sbn.notification.actions?.firstOrNull { action ->
                    action.remoteInputs?.isNotEmpty() == true && action.actionIntent != null
                }
                val isPrivateVis = sbn.notification.visibility == Notification.VISIBILITY_PRIVATE ||
                    sbn.notification.visibility == Notification.VISIBILITY_SECRET
                val looksLikeOtp = NotificationPrivacyFilter.containsSensitiveOtp(title, text)
                val userSerial = um?.getSerialNumberForUser(sbn.user) ?: 0L

                LauncherNotification(
                    key = "${sbn.key}#$userSerial",
                    packageName = sbn.packageName,
                    title = if (deviceLocked) "" else title,
                    text = if (deviceLocked) "" else text,
                    timestamp = sbn.postTime,
                    isClearable = sbn.isClearable,
                    contentIntent = sbn.notification.contentIntent,
                    replyActionIntent = replyAction?.actionIntent,
                    remoteInput = replyAction?.remoteInputs?.firstOrNull(),
                    isSensitive = isPrivateVis || looksLikeOtp || deviceLocked
                )
            }
            .sortedByDescending { it.timestamp }
        NotificationBridge.updateNotifications(mapped)
    }

    private fun refreshMediaSession() {
        runCatching {
            val msm = getSystemService(MediaSessionManager::class.java) ?: return
            val comp = ComponentName(this, FlowNotificationListenerService::class.java)
            bindBestController(msm.getActiveSessions(comp))
        }
    }

    private fun isControllerActive(controller: MediaController): Boolean {
        val st = controller.playbackState?.state ?: return false
        return st == PlaybackState.STATE_PLAYING ||
            st == PlaybackState.STATE_PAUSED ||
            st == PlaybackState.STATE_BUFFERING ||
            st == PlaybackState.STATE_CONNECTING
    }

    private fun bindBestController(controllers: List<MediaController>) {
        val activeOnly = controllers.filter { isControllerActive(it) }
        val best = activeOnly.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: activeOnly.firstOrNull()

        if (best?.sessionToken != activeMediaController?.sessionToken) {
            detachMediaController()
            activeMediaController = best
            activeMediaController?.registerCallback(mediaCallback)
        }
        pushMediaState(activeMediaController)
    }

    private fun detachMediaController() {
        runCatching { activeMediaController?.unregisterCallback(mediaCallback) }
        activeMediaController = null
    }

    private fun pushMediaState(controller: MediaController?) {
        if (controller == null || !isControllerActive(controller)) {
            NotificationBridge.updateMediaState(MediaPlaybackState())
            return
        }
        val meta = controller.metadata
        val state = controller.playbackState
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM)
            ?: ""
        val isPlaying = state?.state == PlaybackState.STATE_PLAYING
        val durationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val positionMs = state?.position?.coerceAtLeast(0L) ?: 0L

        // Downscale album artwork to tiny 96x96 thumbnail (~18 KB) so it looks crisp with near-zero RAM
        val rawArt: Bitmap? = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val thumbArt = rawArt?.let { src ->
            runCatching {
                if (src.width <= 96 && src.height <= 96) src
                else Bitmap.createScaledBitmap(src, 96, 96, true)
            }.getOrNull()
        }

        NotificationBridge.updateMediaState(
            MediaPlaybackState(
                title = title,
                artist = artist,
                isPlaying = isPlaying,
                packageName = controller.packageName.orEmpty(),
                albumArt = thumbArt,
                positionMs = positionMs,
                durationMs = durationMs
            )
        )
    }

    fun dismissNotification(compositeKey: String) {
        val rawKey = compositeKey.substringBeforeLast('#')
        runCatching { cancelNotification(rawKey) }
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

        fun refreshLiveState() {
            getInstance()?.let { svc ->
                svc.syncAllNotifications()
                svc.refreshMediaSession()
            }
        }
    }
}

object NotificationPrivacyFilter {
    private val OTP_DIGITS = Regex("\\b\\d{4,8}\\b")
    private val SENSITIVE_KEYWORDS = listOf(
        "otp", "code", "verify", "verification", "passcode", "pin", "2fa",
        "mã xác", "xác thực", "xác nhận", "mật khẩu", "password", "banking"
    )

    fun containsSensitiveOtp(title: String, text: String): Boolean {
        val combined = "$title $text".lowercase()
        if (!OTP_DIGITS.containsMatchIn(combined)) return false
        return SENSITIVE_KEYWORDS.any { combined.contains(it) }
    }
}

object NotificationBridge {
    @Volatile
    var hiddenPackages: Set<String> = emptySet()
        private set

    @Volatile
    var autoDismissHiddenSystemNotifications: Boolean = false
        private set

    fun setHiddenConfig(packages: Set<String>, autoDismissSystem: Boolean) {
        val changed = hiddenPackages != packages || autoDismissHiddenSystemNotifications != autoDismissSystem
        if (changed) {
            hiddenPackages = packages
            autoDismissHiddenSystemNotifications = autoDismissSystem
            if (autoDismissSystem) {
                FlowNotificationListenerService.getInstance()?.purgeHiddenNotifications()
            }
        }
    }

    fun setHiddenPackages(packages: Set<String>) {
        setHiddenConfig(packages, autoDismissHiddenSystemNotifications)
    }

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

    fun clearAll() {
        _isConnected.value = false
        _notifications.value = emptyList()
        _mediaState.value = MediaPlaybackState()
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
        val granted = NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
        if (!granted) {
            NotificationBridge.clearAll()
        }
        return granted
    }

    fun createNotificationAccessIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun openNotification(notification: LauncherNotification): Boolean {
        val pi = notification.contentIntent ?: return false
        return try {
            pi.send()
            true
        } catch (_: PendingIntent.CanceledException) {
            false
        } catch (_: Throwable) {
            false
        }
    }

    fun dismissNotification(notification: LauncherNotification) {
        if (!notification.isClearable) return
        FlowNotificationListenerService.getInstance()?.dismissNotification(notification.key)
    }

    fun sendDirectReply(notification: LauncherNotification, replyText: String): Boolean {
        val actionIntent = notification.replyActionIntent ?: return false
        val remoteInput = notification.remoteInput ?: return false
        if (replyText.isBlank()) return false
        return try {
            val fillIn = Intent()
            val bundle = Bundle().apply {
                putCharSequence(remoteInput.resultKey, replyText.trim())
            }
            android.app.RemoteInput.addResultsToIntent(arrayOf(remoteInput), fillIn, bundle)
            actionIntent.send(context, 0, fillIn)
            true
        } catch (_: PendingIntent.CanceledException) {
            false
        } catch (_: Throwable) {
            false
        }
    }

    fun mediaPlayPause() = FlowNotificationListenerService.getInstance()?.mediaPlayPause()
    fun mediaNext() = FlowNotificationListenerService.getInstance()?.mediaNext()
    fun mediaPrevious() = FlowNotificationListenerService.getInstance()?.mediaPrevious()
}
