package com.malayalam.launcher.data

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.malayalam.launcher.model.AppBadgeCount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LauncherNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        refreshCounts()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        refreshCounts()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        refreshCounts()
    }

    private fun refreshCounts() {
        try {
            val active = activeNotifications ?: return
            val map = mutableMapOf<String, Int>()
            for (sbn in active) {
                val flags = sbn.notification?.flags ?: 0
                val isGroupSummary = (flags and Notification.FLAG_GROUP_SUMMARY) != 0
                if (isGroupSummary || sbn.isOngoing) continue
                val pkg = sbn.packageName ?: continue
                val count = if (sbn.notification.number > 1) sbn.notification.number else 1
                map[pkg] = (map[pkg] ?: 0) + count
            }
            _unreadBadges.value = map.map { AppBadgeCount(it.key, it.value) }
        } catch (_: Exception) {
        }
    }

    companion object {
        private val _unreadBadges = MutableStateFlow<List<AppBadgeCount>>(emptyList())
        val unreadBadges: StateFlow<List<AppBadgeCount>> = _unreadBadges.asStateFlow()

        fun isPermissionGranted(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val cn = ComponentName(context, LauncherNotificationListener::class.java)
            return flat.contains(cn.flattenToString()) || flat.contains(cn.flattenToShortString())
        }
    }
}
