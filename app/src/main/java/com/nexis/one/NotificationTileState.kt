package com.nexis.one

import android.app.Notification
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.mutableStateMapOf

/** Notification previews stay in memory only; no notification text is persisted. */
internal data class NotificationTileContent(
    val title: String,
    val text: String
)

internal object NotificationTileState {
    val counts = mutableStateMapOf<String, Int>()
    val contents = mutableStateMapOf<String, NotificationTileContent>()

    fun replaceActiveNotifications(notifications: List<StatusBarNotification>) {
        val active = notifications
            .filter { it.packageName != "com.nexis.one" && !it.isOngoing }

        val nextCounts = active.groupingBy { it.packageName }.eachCount()
        counts.keys.toList().forEach { if (it !in nextCounts) counts.remove(it) }
        nextCounts.forEach { (packageName, count) -> counts[packageName] = count }

        val latestByPackage = active
            .groupBy { it.packageName }
            .mapValues { (_, entries) -> entries.maxByOrNull { it.postTime }!! }

        contents.keys.toList().forEach { if (it !in latestByPackage) contents.remove(it) }
        latestByPackage.forEach { (packageName, sbn) ->
            val extras = sbn.notification.extras
            fun readable(value: CharSequence?): String =
                value?.toString()?.trim().orEmpty().take(240)

            val title = readable(
                extras.getCharSequence(Notification.EXTRA_TITLE)
                    ?: extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            )
            val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                ?.map { readable(it) }
                ?.filter { it.isNotBlank() }
                ?.joinToString(" • ")
                .orEmpty()
            val body = readable(
                extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                    ?: extras.getCharSequence(Notification.EXTRA_TEXT)
            ).ifBlank { lines.ifBlank { readable(extras.getCharSequence(Notification.EXTRA_SUB_TEXT)) } }

            contents[packageName] = NotificationTileContent(
                title = title.ifBlank { sbn.packageName },
                text = body.ifBlank { "New notification" }
            )
        }
    }

    fun clear() {
        counts.clear()
        contents.clear()
    }
}
