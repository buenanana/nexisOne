package com.nexis.one

import android.app.Notification
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.mutableStateMapOf

/** Notification previews stay in memory only; no notification text is persisted. */
internal data class NotificationTileContent(
    val title: String?,
    val text: String
)

internal object NotificationTileState {
    val counts = mutableStateMapOf<String, Int>()
    val contents = mutableStateMapOf<String, NotificationTileContent>()

    fun replaceActiveNotifications(notifications: List<StatusBarNotification>) {
        val active = notifications.filter {
            it.packageName != "com.nexis.one" && !it.isOngoing
        }

        val nextCounts = active.groupingBy { it.packageName }.eachCount()
        counts.keys.toList().forEach { if (it !in nextCounts) counts.remove(it) }
        nextCounts.forEach { (packageName, count) -> counts[packageName] = count }

        val latestByPackage = active
            .groupBy { it.packageName }
            .mapValues { (_, entries) -> entries.maxByOrNull { it.postTime }!! }

        contents.keys.toList().forEach { if (it !in latestByPackage) contents.remove(it) }
        latestByPackage.forEach { (packageName, sbn) ->
            val notification = sbn.notification
            val extras = notification.extras

            fun readable(value: CharSequence?): String =
                value?.toString()
                    ?.replace(Regex("\\s+"), " ")
                    ?.trim()
                    ?.take(400)
                    .orEmpty()

            // Secret notifications still activate the tile, but never expose their text.
            if (notification.visibility == Notification.VISIBILITY_SECRET) {
                contents[packageName] = NotificationTileContent(
                    title = null,
                    text = "Content hidden"
                )
                return@forEach
            }

            val title = readable(
                extras.getCharSequence(Notification.EXTRA_TITLE)
                    ?: extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            ).takeIf { it.isNotBlank() }

            val inboxLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                ?.map(::readable)
                ?.filter { it.isNotBlank() }
                ?.takeLast(2)
                ?.joinToString(" • ")
                .orEmpty()

            val body = readable(extras.getCharSequence(Notification.EXTRA_BIG_TEXT))
                .ifBlank { inboxLines }
                .ifBlank { readable(extras.getCharSequence(Notification.EXTRA_TEXT)) }
                .ifBlank { readable(extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)) }
                .ifBlank { readable(extras.getCharSequence(Notification.EXTRA_SUB_TEXT)) }
                .ifBlank { readable(notification.tickerText) }
                .ifBlank { "Open app to view" }

            contents[packageName] = NotificationTileContent(
                title = title,
                text = if (title.equals(body, ignoreCase = true)) "Open app to view" else body
            )
        }
    }

    fun clear() {
        counts.clear()
        contents.clear()
    }
}
