package com.nexis.one

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NexisNotificationListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        refreshActiveNotifications()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        refreshActiveNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        refreshActiveNotifications()
    }

    override fun onListenerDisconnected() {
        NotificationTileState.clear()
        super.onListenerDisconnected()
    }

    private fun refreshActiveNotifications() {
        val active = runCatching { activeNotifications?.toList().orEmpty() }.getOrDefault(emptyList())
        NotificationTileState.replaceActiveNotifications(active)
    }
}
