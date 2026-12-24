package com.example.util

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Manages optional Automatic Do Not Disturb (DND) during active focus sessions.
 * Always saves and restores the user's previous interruption filter.
 */
object DndHelper {
    private var previousFilter: Int? = null
    private var activatedByApp = false

    fun hasPolicyAccess(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return manager.isNotificationPolicyAccessGranted
    }

    fun openPolicySettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun setFocusDnd(context: Context, enable: Boolean) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (!manager.isNotificationPolicyAccessGranted) return

        runCatching {
            if (enable) {
                if (!activatedByApp) {
                    previousFilter = manager.currentInterruptionFilter
                    activatedByApp = true
                }
                if (manager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_PRIORITY) {
                    manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                }
            } else if (activatedByApp) {
                val restoreTo = previousFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
                manager.setInterruptionFilter(restoreTo)
                activatedByApp = false
                previousFilter = null
            }
        }
    }
}
