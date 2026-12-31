package com.flow.launcher.core.platform

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import java.lang.ref.WeakReference

/**
 * Strictly optional AccessibilityService used ONLY to execute official system global actions
 * (such as GLOBAL_ACTION_LOCK_SCREEN on Android 9+ / API 28+) when triggered by a user-configured gesture.
 * Does not inspect windows, does not read screen content, and does not log any events.
 */
class FlowAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally empty: Flow Launcher does not read or process accessibility events.
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instanceRef?.get() === this) {
            instanceRef = null
        }
    }

    companion object {
        @Volatile
        private var instanceRef: WeakReference<FlowAccessibilityService>? = null

        fun isEnabled(): Boolean = instanceRef?.get() != null

        fun lockScreen(): Boolean {
            val service = instanceRef?.get() ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            } else {
                false
            }
        }

        fun expandNotifications(): Boolean {
            val service = instanceRef?.get() ?: return false
            return service.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
        }

        fun openRecents(): Boolean = openRecentsResult() == SystemActionResult.SUCCESS

        fun openRecentsResult(): SystemActionResult {
            val service = instanceRef?.get() ?: return SystemActionResult.SERVICE_NOT_CONNECTED
            val ok = runCatching { service.performGlobalAction(GLOBAL_ACTION_RECENTS) }.getOrDefault(false)
            return if (ok) SystemActionResult.SUCCESS else SystemActionResult.ACTION_REJECTED
        }
    }
}

enum class SystemActionResult {
    SUCCESS,
    SERVICE_NOT_CONNECTED,
    ACTION_REJECTED
}
