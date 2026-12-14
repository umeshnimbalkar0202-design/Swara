package com.example.services

import android.app.Notification
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NotificationBrief(
    val key: String,
    val appName: String,
    val title: String,
    val text: String,
    val postTime: Long
)

class SwaraNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
        refreshNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
        _activeBriefs.value = emptyList()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshNotifications()
    }

    private fun refreshNotifications() {
        try {
            val pm = packageManager
            val list = activeNotifications
                ?.filter { !it.isOngoing && it.packageName != packageName }
                ?.take(12)
                ?.mapNotNull { sbn ->
                    val extras = sbn.notification?.extras ?: return@mapNotNull null
                    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                    val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                    if (title.isBlank() && text.isBlank()) return@mapNotNull null
                    val appLabel = try {
                        val appInfo = pm.getApplicationInfo(sbn.packageName, 0)
                        pm.getApplicationLabel(appInfo).toString()
                    } catch (_: Exception) {
                        sbn.packageName
                    }
                    NotificationBrief(
                        key = sbn.key,
                        appName = appLabel,
                        title = title,
                        text = text,
                        postTime = sbn.postTime
                    )
                }
                .orEmpty()
            _activeBriefs.value = list
        } catch (_: Exception) {
            _activeBriefs.value = emptyList()
        }
    }

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _activeBriefs = MutableStateFlow<List<NotificationBrief>>(emptyList())
        val activeBriefs: StateFlow<List<NotificationBrief>> = _activeBriefs.asStateFlow()

        fun isEnabledInSettings(context: Context): Boolean {
            return NotificationManagerCompat.getEnabledListenerPackages(context)
                .contains(context.packageName)
        }
    }
}
