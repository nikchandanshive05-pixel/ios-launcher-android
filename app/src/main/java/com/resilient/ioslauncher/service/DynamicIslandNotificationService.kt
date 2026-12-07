package com.resilient.ioslauncher.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class IslandActivity(
    val packageName: String,
    val title: String,
    val text: String
)

class DynamicIslandNotificationService : NotificationListenerService() {

    companion object {
        private val _latestActivity = MutableStateFlow<IslandActivity?>(null)
        val latestActivity: StateFlow<IslandActivity?> = _latestActivity.asStateFlow()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val extras = sbn?.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isNotBlank() || text.isNotBlank()) {
            _latestActivity.value = IslandActivity(
                packageName = sbn.packageName,
                title = title.ifBlank { sbn.packageName },
                text = text
            )
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (_latestActivity.value?.packageName == sbn?.packageName) {
            _latestActivity.value = null
        }
    }
}
