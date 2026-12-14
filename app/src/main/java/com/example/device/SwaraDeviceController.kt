package com.example.device

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.services.SwaraAccessibilityService
import com.example.services.SwaraGlobalNavAction
import com.example.services.SwaraNotificationListenerService

data class InstalledAppInfo(
    val label: String,
    val packageName: String
)

enum class MediaCommand {
    PLAY_PAUSE,
    NEXT,
    PREVIOUS
}

enum class SystemPanel {
    SETTINGS,
    WIFI,
    BLUETOOTH,
    LOCATION,
    SOUND,
    APPS,
    ASSISTANT,
    ACCESSIBILITY,
    NOTIFICATION_ACCESS,
    APP_PERMISSIONS
}

sealed class ActionExecutionResult {
    data class Success(val message: String) : ActionExecutionResult()
    data class RequiresConfirmation(
        val title: String,
        val description: String,
        val pendingAction: PendingSensitiveAction
    ) : ActionExecutionResult()
    data class Restricted(val explanation: String, val fallbackAction: (() -> Unit)? = null) :
        ActionExecutionResult()
    data class Error(val message: String) : ActionExecutionResult()
}

sealed class PendingSensitiveAction {
    data class DialNumber(val number: String, val displayLabel: String) : PendingSensitiveAction()
    data class ShareContent(val text: String) : PendingSensitiveAction()
    data class EmailDraft(val to: String, val subject: String, val body: String) :
        PendingSensitiveAction()
}

class SwaraDeviceController(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun getInstalledLauncherApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        return resolveInfos
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                if (label.isBlank()) return@mapNotNull null
                InstalledAppInfo(label = label, packageName = pkg)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun launchAppByPackage(packageName: String, label: String? = null): ActionExecutionResult {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return ActionExecutionResult.Error("Unable to find a launchable screen for ${label ?: packageName}.")
        return startSafeActivity(launchIntent, "Opened ${label ?: packageName}.")
    }

    fun launchAppByName(query: String): ActionExecutionResult {
        val cleaned = query.trim().lowercase()
            .replace("open ", "")
            .replace("launch ", "")
            .replace("kholo", "")
            .trim()
        if (cleaned.isBlank()) {
            return ActionExecutionResult.Error("Please tell me which app to open.")
        }

        // Fast built-in system intents for common core apps even if OEM package name varies
        when (cleaned) {
            "camera" -> return openCamera()
            "settings", "setting" -> return openSystemPanel(SystemPanel.SETTINGS)
            "dialer", "phone" -> return openDialer(null)
            "contacts", "contact" -> return openContacts()
            "maps", "google maps", "map" -> return openMaps(null)
            "youtube", "yt" -> return openYouTube(null)
            "browser", "chrome", "internet" -> return openBrowserOrSearch("https://www.google.com")
        }

        val apps = getInstalledLauncherApps()
        val exact = apps.firstOrNull { it.label.equals(cleaned, ignoreCase = true) }
        val startsWith = apps.firstOrNull { it.label.lowercase().startsWith(cleaned) }
        val contains = apps.firstOrNull { it.label.lowercase().contains(cleaned) }
        val alias = apps.firstOrNull { app ->
            val l = app.label.lowercase()
            (cleaned == "wa" && l.contains("whatsapp")) ||
                (cleaned == "insta" && l.contains("instagram")) ||
                (cleaned == "yt" && l.contains("youtube")) ||
                (cleaned == "calc" && l.contains("calculator"))
        }

        val match = exact ?: startsWith ?: contains ?: alias
        return if (match != null) {
            launchAppByPackage(match.packageName, match.label)
        } else {
            ActionExecutionResult.Error(
                "I couldn't find \"$query\" among your launchable apps. You can check the Apps Launcher drawer to see all available apps."
            )
        }
    }

    fun openSystemPanel(panel: SystemPanel): ActionExecutionResult {
        val intent = when (panel) {
            SystemPanel.SETTINGS -> Intent(Settings.ACTION_SETTINGS)
            SystemPanel.WIFI -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent(Settings.Panel.ACTION_WIFI)
            } else {
                Intent(Settings.ACTION_WIFI_SETTINGS)
            }
            SystemPanel.BLUETOOTH -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            SystemPanel.LOCATION -> Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            SystemPanel.SOUND -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent(Settings.Panel.ACTION_VOLUME)
            } else {
                Intent(Settings.ACTION_SOUND_SETTINGS)
            }
            SystemPanel.APPS -> Intent(Settings.ACTION_APPLICATION_SETTINGS)
            SystemPanel.ASSISTANT -> Intent(Settings.ACTION_VOICE_INPUT_SETTINGS)
            SystemPanel.ACCESSIBILITY -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            SystemPanel.NOTIFICATION_ACCESS -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            SystemPanel.APP_PERMISSIONS -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
        val label = panel.name.lowercase().replace('_', ' ')
        return startSafeActivity(intent, "Opened Android $label settings.")
    }

    fun openCamera(): ActionExecutionResult {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        return startSafeActivity(intent, "Camera launched.")
    }

    fun openDialer(number: String?, confirmed: Boolean = false): ActionExecutionResult {
        val trimmed = number?.trim().orEmpty()
        if (trimmed.isNotEmpty() && !confirmed) {
            return ActionExecutionResult.RequiresConfirmation(
                title = "Confirm Dialer Action",
                description = "SWARA will open your phone dialer pre-filled with $trimmed. You stay in full control before placing the call.",
                pendingAction = PendingSensitiveAction.DialNumber(trimmed, trimmed)
            )
        }
        val intent = if (trimmed.isNotEmpty()) {
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(trimmed)}"))
        } else {
            Intent(Intent.ACTION_DIAL)
        }
        return startSafeActivity(
            intent,
            if (trimmed.isNotEmpty()) "Dialer opened with $trimmed." else "Phone dialer opened."
        )
    }

    fun openContacts(): ActionExecutionResult {
        val intent = Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)
        return startSafeActivity(intent, "Contacts opened.")
    }

    fun lookupContactPhone(nameQuery: String): String? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
        val args = arrayOf("%${nameQuery.trim()}%")
        return try {
            context.contentResolver.query(uri, projection, selection, args, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(1)
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun openMaps(query: String?): ActionExecutionResult {
        val uri = if (query.isNullOrBlank()) {
            Uri.parse("geo:0,0")
        } else {
            Uri.parse("geo:0,0?q=${Uri.encode(query.trim())}")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri)
        return startSafeActivity(
            intent,
            if (query.isNullOrBlank()) "Maps opened." else "Searching Maps for \"$query\"."
        )
    }

    fun openYouTube(query: String?): ActionExecutionResult {
        if (query.isNullOrBlank()) {
            val ytLaunch = context.packageManager.getLaunchIntentForPackage("com.google.android.youtube")
            if (ytLaunch != null) {
                return startSafeActivity(ytLaunch, "YouTube launched.")
            }
            return openBrowserOrSearch("https://m.youtube.com")
        }
        val url = "https://www.youtube.com/results?search_query=${Uri.encode(query.trim())}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        return startSafeActivity(intent, "Searching YouTube for \"$query\".")
    }

    fun openBrowserOrSearch(queryOrUrl: String): ActionExecutionResult {
        val trimmed = queryOrUrl.trim()
        val url = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://www.google.com/search?q=${Uri.encode(trimmed)}"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        return startSafeActivity(intent, "Opened browser for \"$trimmed\".")
    }

    fun setAlarm(hour: Int, minute: Int, label: String): ActionExecutionResult {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "SWARA Alarm" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        val formatted = String.format("%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        return startSafeActivity(intent, "Alarm configured for $formatted ($label).")
    }

    fun setTimer(seconds: Int, label: String): ActionExecutionResult {
        val safeSeconds = seconds.coerceAtLeast(1)
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, safeSeconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "SWARA Timer" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return startSafeActivity(intent, "Timer configured for ${safeSeconds}s ($label).")
    }

    fun createCalendarEvent(title: String, notes: String = ""): ActionExecutionResult {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            if (notes.isNotBlank()) {
                putExtra(CalendarContract.Events.DESCRIPTION, notes)
            }
        }
        return startSafeActivity(intent, "Opened Calendar event composer for \"$title\".")
    }

    fun requestShareText(text: String, confirmed: Boolean = false): ActionExecutionResult {
        if (!confirmed) {
            return ActionExecutionResult.RequiresConfirmation(
                title = "Confirm Share Action",
                description = "Do you want SWARA to open the Android share sheet with this message?",
                pendingAction = PendingSensitiveAction.ShareContent(text)
            )
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, "Share via SWARA")
        return startSafeActivity(chooser, "Android share sheet opened.")
    }

    fun requestEmailDraft(to: String, subject: String, body: String, confirmed: Boolean = false): ActionExecutionResult {
        if (!confirmed) {
            return ActionExecutionResult.RequiresConfirmation(
                title = "Confirm Email Draft",
                description = "SWARA will open your email app to review and send this draft.",
                pendingAction = PendingSensitiveAction.EmailDraft(to, subject, body)
            )
        }
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            if (to.isNotBlank()) putExtra(Intent.EXTRA_EMAIL, arrayOf(to))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        return startSafeActivity(intent, "Email composer opened.")
    }

    fun controlMedia(command: MediaCommand): ActionExecutionResult {
        val keyCode = when (command) {
            MediaCommand.PLAY_PAUSE -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
            MediaCommand.NEXT -> KeyEvent.KEYCODE_MEDIA_NEXT
            MediaCommand.PREVIOUS -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
        }
        return try {
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            val label = when (command) {
                MediaCommand.PLAY_PAUSE -> "Toggled media playback."
                MediaCommand.NEXT -> "Skipped to next track."
                MediaCommand.PREVIOUS -> "Returned to previous track."
            }
            ActionExecutionResult.Success(label)
        } catch (e: Exception) {
            ActionExecutionResult.Error(e.localizedMessage ?: "Unable to dispatch media command.")
        }
    }

    fun setStreamVolume(streamType: Int, level: Int): ActionExecutionResult {
        return try {
            val max = audioManager.getStreamMaxVolume(streamType)
            val target = level.coerceIn(0, max)
            audioManager.setStreamVolume(streamType, target, AudioManager.FLAG_SHOW_UI)
            ActionExecutionResult.Success("Audio level updated to $target / $max.")
        } catch (_: SecurityException) {
            ActionExecutionResult.Restricted(
                explanation = "Android's Do Not Disturb policy blocked modifying ringtone volume. Opening Sound Settings instead.",
                fallbackAction = { openSystemPanel(SystemPanel.SOUND) }
            )
        } catch (e: Exception) {
            ActionExecutionResult.Error(e.localizedMessage ?: "Audio adjustment failed.")
        }
    }

    fun showSwaraNotification(title: String, body: String): ActionExecutionResult {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return ActionExecutionResult.Restricted(
                explanation = "Notification permission (POST_NOTIFICATIONS) is required on Android 13+ to display local reminders."
            )
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "swara_reminders_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                context.getString(R.string.swara_notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.swara_notification_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        manager.notify((System.currentTimeMillis() % 100_000).toInt(), notification)
        return ActionExecutionResult.Success("Reminder notification displayed.")
    }

    fun performAccessibilityAction(action: SwaraGlobalNavAction): ActionExecutionResult {
        val service = SwaraAccessibilityService.getActiveInstance()
            ?: return ActionExecutionResult.Restricted(
                explanation = "SWARA's optional Accessibility module is not enabled. Enable it in the Permissions Hub if you want voice-triggered system navigation.",
                fallbackAction = { openSystemPanel(SystemPanel.ACCESSIBILITY) }
            )
        return if (service.executeGlobalNavigation(action)) {
            ActionExecutionResult.Success("Executed system navigation: ${action.name.lowercase().replace('_', ' ')}.")
        } else {
            ActionExecutionResult.Restricted(
                explanation = "This accessibility navigation action is not supported on this Android version."
            )
        }
    }

    fun getNotificationBriefing(): ActionExecutionResult {
        if (!SwaraNotificationListenerService.isEnabledInSettings(context)) {
            return ActionExecutionResult.Restricted(
                explanation = "Notification Access is disabled. Enable SWARA Notification Briefing in Permissions Hub to read active notification summaries.",
                fallbackAction = { openSystemPanel(SystemPanel.NOTIFICATION_ACCESS) }
            )
        }
        val briefs = SwaraNotificationListenerService.activeBriefs.value
        if (briefs.isEmpty()) {
            return ActionExecutionResult.Success("All clear, Creator. You have no pending notifications right now.")
        }
        val summary = briefs.take(5).joinToString("\n") {
            "• ${it.appName}: ${it.title}${if (it.text.isNotBlank()) " — ${it.text}" else ""}"
        }
        return ActionExecutionResult.Success("Active notifications (${briefs.size}):\n$summary")
    }

    fun createDefaultAssistantRoleIntent(activity: Activity): Intent? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = activity.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_ASSISTANT) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_ASSISTANT)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT)
            }
        }
        return null
    }

    fun isDefaultAssistantHeld(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_ASSISTANT)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_ASSISTANT)
            }
        }
        return false
    }

    private fun startSafeActivity(intent: Intent, successMessage: String): ActionExecutionResult {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionExecutionResult.Success(successMessage)
        } catch (_: ActivityNotFoundException) {
            ActionExecutionResult.Error("No compatible app is installed on this device to handle that action.")
        } catch (e: SecurityException) {
            ActionExecutionResult.Restricted(
                explanation = e.localizedMessage ?: "Android security policy restricted launching that action directly."
            )
        } catch (e: Exception) {
            ActionExecutionResult.Error(e.localizedMessage ?: "Unable to launch Android action.")
        }
    }
}
