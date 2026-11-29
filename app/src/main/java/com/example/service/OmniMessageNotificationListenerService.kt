package com.example.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class IncomingMessageAlert(
    val id: String,
    val sourceApp: String,
    val sender: String,
    val messageBody: String,
    val timestampMillis: Long
)

object OmniIncomingMessageBus {
    private val _alerts = MutableStateFlow<List<IncomingMessageAlert>>(emptyList())
    val alerts: StateFlow<List<IncomingMessageAlert>> = _alerts.asStateFlow()

    fun publish(alert: IncomingMessageAlert) {
        if (alert.messageBody.isBlank()) return
        val updated = buildList {
            add(alert)
            addAll(_alerts.value.filterNot { it.id == alert.id })
        }.take(8)
        _alerts.value = updated
    }

    fun dismiss(id: String) {
        _alerts.value = _alerts.value.filterNot { it.id == id }
    }
}

/**
 * Play-Store-compliant notification listener that surfaces incoming SMS and messaging
 * notifications for on-device translation only after the user explicitly enables
 * Notification Access in Android System Settings.
 */
class OmniMessageNotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBarNotification = sbn ?: return
        val pkg = statusBarNotification.packageName ?: return
        if (pkg == applicationContext.packageName) return

        val notification = statusBarNotification.notification ?: return
        val isMessagingCategory = notification.category == Notification.CATEGORY_MESSAGE ||
            pkg.contains("messaging", ignoreCase = true) ||
            pkg.contains("sms", ignoreCase = true) ||
            pkg.contains("mms", ignoreCase = true) ||
            pkg.contains("whatsapp", ignoreCase = true)
        if (!isMessagingCategory) return

        val extras = notification.extras ?: return
        val sender = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val body = (
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT)
            )?.toString()?.trim().orEmpty()

        if (body.isBlank()) return

        OmniIncomingMessageBus.publish(
            IncomingMessageAlert(
                id = "${pkg}_${statusBarNotification.id}_${statusBarNotification.postTime}",
                sourceApp = pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() },
                sender = sender.ifBlank { "Message" },
                messageBody = body.take(360),
                timestampMillis = statusBarNotification.postTime
            )
        )
    }
}
