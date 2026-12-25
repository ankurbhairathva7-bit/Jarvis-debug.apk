package com.jarvis.assistant.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CapturedNotification(
    val packageName: String,
    val title: String,
    val text: String,
    val postTime: Long
)

/**
 * Only active if the user explicitly enables Notification Access in Android Settings.
 * Keeps a small rolling in-memory list of recent non-sensitive notifications.
 */
class JarvisNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
        refreshActive()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
        _recent.value = emptyList()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return
        val pkg = sbn.packageName.orEmpty()
        if (com.jarvis.assistant.tools.BlockedApps.isBlocked(pkg)) return
        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return
        val entry = CapturedNotification(pkg, title, text, sbn.postTime)
        _recent.value = (listOf(entry) + _recent.value.filterNot {
            it.packageName == pkg && it.title == title && it.text == text
        }).take(20)
    }

    private fun refreshActive() {
        val items = runCatching {
            activeNotifications.orEmpty()
                .filterNot { com.jarvis.assistant.tools.BlockedApps.isBlocked(it.packageName) }
                .mapNotNull { sbn ->
                    val extras = sbn.notification?.extras ?: return@mapNotNull null
                    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
                    val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
                    if (title.isBlank() && text.isBlank()) null
                    else CapturedNotification(sbn.packageName.orEmpty(), title, text, sbn.postTime)
                }
                .take(20)
        }.getOrDefault(emptyList())
        _recent.value = items
    }

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _recent = MutableStateFlow<List<CapturedNotification>>(emptyList())
        val recent: StateFlow<List<CapturedNotification>> = _recent.asStateFlow()
    }
}
