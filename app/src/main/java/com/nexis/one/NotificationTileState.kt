package com.nexis.one

import android.service.notification.StatusBarNotification
import androidx.compose.runtime.mutableStateMapOf

/** In-memory notification counts; private notification text is never persisted or displayed. */
internal object NotificationTileState {
    val counts = mutableStateMapOf<String, Int>()

    fun replaceActiveNotifications(notifications: List<StatusBarNotification>) {
        val next = notifications.asSequence()
            .filter { it.packageName != "com.nexis.one" && !it.isOngoing }
            .groupingBy { it.packageName }
            .eachCount()
        counts.keys.toList().forEach { if (it !in next) counts.remove(it) }
        next.forEach { (packageName, count) -> counts[packageName] = count }
    }

    fun clear() = counts.clear()
}
