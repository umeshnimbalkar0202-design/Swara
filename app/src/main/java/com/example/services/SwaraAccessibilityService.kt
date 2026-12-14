package com.example.services

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

enum class SwaraGlobalNavAction {
    HOME,
    BACK,
    RECENTS,
    NOTIFICATIONS,
    QUICK_SETTINGS,
    LOCK_SCREEN
}

class SwaraAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
        _isConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Least-privilege: we do not inspect window content or record user input.
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        super.onDestroy()
        instanceRef = null
        _isConnected.value = false
    }

    fun executeGlobalNavigation(action: SwaraGlobalNavAction): Boolean {
        val code = when (action) {
            SwaraGlobalNavAction.HOME -> GLOBAL_ACTION_HOME
            SwaraGlobalNavAction.BACK -> GLOBAL_ACTION_BACK
            SwaraGlobalNavAction.RECENTS -> GLOBAL_ACTION_RECENTS
            SwaraGlobalNavAction.NOTIFICATIONS -> GLOBAL_ACTION_NOTIFICATIONS
            SwaraGlobalNavAction.QUICK_SETTINGS -> GLOBAL_ACTION_QUICK_SETTINGS
            SwaraGlobalNavAction.LOCK_SCREEN -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    GLOBAL_ACTION_LOCK_SCREEN
                } else {
                    return false
                }
            }
        }
        return performGlobalAction(code)
    }

    companion object {
        private var instanceRef: WeakReference<SwaraAccessibilityService>? = null
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        fun getActiveInstance(): SwaraAccessibilityService? = instanceRef?.get()

        fun isEnabledInSettings(context: Context): Boolean {
            val expected = ComponentName(context, SwaraAccessibilityService::class.java)
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            return enabledServices.split(':').any { component ->
                ComponentName.unflattenFromString(component) == expected
            }
        }
    }
}
