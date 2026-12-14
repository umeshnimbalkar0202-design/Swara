package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.media.AudioManager
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.SwaraActionDirective
import com.example.ai.SwaraAiBrain
import com.example.data.local.ChatMessageEntity
import com.example.data.local.CustomCommandEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.OwnerPreferencesStore
import com.example.data.local.ReminderEntity
import com.example.data.local.SwaraDatabase
import com.example.data.local.SwaraSettings
import com.example.data.repository.SwaraVaultRepository
import com.example.device.ActionExecutionResult
import com.example.device.DeviceTelemetry
import com.example.device.DeviceTelemetryManager
import com.example.device.InstalledAppInfo
import com.example.device.MediaCommand
import com.example.device.PendingSensitiveAction
import com.example.device.SwaraDeviceController
import com.example.device.SystemPanel
import com.example.security.BiometricCapability
import com.example.security.OwnerSecurityManager
import com.example.services.NotificationBrief
import com.example.services.SwaraAccessibilityService
import com.example.services.SwaraGlobalNavAction
import com.example.services.SwaraNotificationListenerService
import com.example.voice.SwaraVoiceEngine
import com.example.voice.VoiceOption
import com.example.voice.VoicePhase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "SwaraViewModel"

enum class SwaraAssistantStatus {
    IDLE,
    WAKE_STANDBY,
    LISTENING,
    THINKING,
    SPEAKING,
    OFFLINE,
    DISABLED
}

sealed interface OwnerAuthState {
    data object Loading : OwnerAuthState
    data object NeedsRegistration : OwnerAuthState
    data class Locked(
        val ownerName: String,
        val biometricEnabled: Boolean,
        val errorMessage: String? = null
    ) : OwnerAuthState
    data object Unlocked : OwnerAuthState
}

data class ConfirmationRequest(
    val title: String,
    val description: String,
    val action: PendingSensitiveAction
)

class SwaraViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsStore = OwnerPreferencesStore(application)
    private val database = SwaraDatabase.getInstance(application)
    private val vaultRepo = SwaraVaultRepository(
        memoryDao = database.memoryDao(),
        chatMessageDao = database.chatMessageDao(),
        reminderDao = database.reminderDao(),
        customCommandDao = database.customCommandDao()
    )
    private val aiBrain = SwaraAiBrain()
    val deviceController = SwaraDeviceController(application)
    val telemetryManager = DeviceTelemetryManager(application)
    val voiceEngine = SwaraVoiceEngine(application)

    val settings: StateFlow<SwaraSettings> = prefsStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SwaraSettings()
    )

    val telemetry: StateFlow<DeviceTelemetry> = telemetryManager.telemetry
    val voicePhase: StateFlow<VoicePhase> = voiceEngine.phase
    val voiceRms: StateFlow<Float> = voiceEngine.rmsLevel
    val partialTranscript: StateFlow<String> = voiceEngine.partialText
    val availableVoices: StateFlow<List<VoiceOption>> = voiceEngine.availableVoices

    val memories: StateFlow<List<MemoryEntity>> = vaultRepo.memories.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val chatMessages: StateFlow<List<ChatMessageEntity>> = vaultRepo.messages.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val reminders: StateFlow<List<ReminderEntity>> = vaultRepo.reminders.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val customCommands: StateFlow<List<CustomCommandEntity>> = vaultRepo.customCommands.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val activeNotifications: StateFlow<List<NotificationBrief>> =
        SwaraNotificationListenerService.activeBriefs

    private val _authState = MutableStateFlow<OwnerAuthState>(OwnerAuthState.Loading)
    val authState: StateFlow<OwnerAuthState> = _authState.asStateFlow()

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _statusNotice = MutableStateFlow<String?>(null)
    val statusNotice: StateFlow<String?> = _statusNotice.asStateFlow()

    private val _confirmationRequest = MutableStateFlow<ConfirmationRequest?>(null)
    val confirmationRequest: StateFlow<ConfirmationRequest?> = _confirmationRequest.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private var inactivityJob: Job? = null
    private var aiJob: Job? = null
    private var backgroundedAtMillis: Long = 0L

    init {
        telemetryManager.start()
        loadInstalledApps()
        viewModelScope.launch {
            val initial = prefsStore.settingsFlow.first()
            _authState.value = if (!initial.isOwnerRegistered) {
                OwnerAuthState.NeedsRegistration
            } else {
                OwnerAuthState.Locked(
                    ownerName = initial.ownerName,
                    biometricEnabled = initial.biometricEnabled
                )
            }
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                deviceController.getInstalledLauncherApps()
            }
            _installedApps.value = apps
        }
    }

    fun biometricCapability(): BiometricCapability =
        OwnerSecurityManager.checkBiometricOrCredentialAvailability(getApplication())

    fun registerOwner(ownerName: String, pin: String, enableBiometrics: Boolean) {
        if (pin.length !in 4..8 || !pin.all { it.isDigit() }) {
            _statusNotice.value = "Please choose a numeric PIN between 4 and 8 digits."
            return
        }
        viewModelScope.launch {
            val hashed = withContext(Dispatchers.Default) {
                OwnerSecurityManager.hashPin(pin)
            }
            prefsStore.registerOwner(
                ownerName = ownerName,
                pinHash = hashed.hashBase64,
                pinSalt = hashed.saltBase64,
                biometricEnabled = enableBiometrics
            )
            _authState.value = OwnerAuthState.Unlocked
            resetInactivityTimer()
            if (vaultRepo.getRecentMessages(1).isEmpty()) {
                vaultRepo.addMessage(
                    ChatMessageEntity(
                        role = "assistant",
                        content = "Hello, ${ownerName.ifBlank { "Creator" }}. I'm SWARA. I'm always ready for you. My local memory vault and owner security shield are now online.",
                        emotionalTone = "Warm"
                    )
                )
            }
        }
    }

    fun unlockWithPin(pin: String) {
        val currentSettings = settings.value
        viewModelScope.launch {
            val valid = withContext(Dispatchers.Default) {
                OwnerSecurityManager.verifyPin(pin, currentSettings.pinHash, currentSettings.pinSalt)
            }
            if (valid) {
                _authState.value = OwnerAuthState.Unlocked
                resetInactivityTimer()
                if (currentSettings.wakePhraseEnabled && !currentSettings.emergencyDisabled) {
                    armWakePhraseStandby()
                }
            } else {
                _authState.value = OwnerAuthState.Locked(
                    ownerName = currentSettings.ownerName,
                    biometricEnabled = currentSettings.biometricEnabled,
                    errorMessage = "Incorrect PIN. Access denied."
                )
            }
        }
    }

    fun unlockWithBiometricSuccess() {
        _authState.value = OwnerAuthState.Unlocked
        resetInactivityTimer()
        val s = settings.value
        if (s.wakePhraseEnabled && !s.emergencyDisabled) {
            armWakePhraseStandby()
        }
    }

    fun reportBiometricError(message: String) {
        val current = _authState.value
        if (current is OwnerAuthState.Locked) {
            _authState.value = current.copy(errorMessage = message)
        } else {
            _statusNotice.value = message
        }
    }

    fun lockNow() {
        inactivityJob?.cancel()
        voiceEngine.stopListening()
        voiceEngine.stopSpeaking()
        aiJob?.cancel()
        val s = settings.value
        if (s.isOwnerRegistered) {
            _authState.value = OwnerAuthState.Locked(
                ownerName = s.ownerName,
                biometricEnabled = s.biometricEnabled
            )
        }
    }

    fun onAppForegrounded() {
        telemetryManager.refreshAll()
        val s = settings.value
        if (_authState.value is OwnerAuthState.Unlocked && s.autoLockMinutes > 0 && backgroundedAtMillis > 0L) {
            val elapsed = System.currentTimeMillis() - backgroundedAtMillis
            if (elapsed >= s.autoLockMinutes * 60_000L) {
                lockNow()
                return
            }
        }
        backgroundedAtMillis = 0L
        if (_authState.value is OwnerAuthState.Unlocked) {
            resetInactivityTimer()
        }
    }

    fun onAppBackgrounded() {
        backgroundedAtMillis = System.currentTimeMillis()
        // Never secretly listen when app is backgrounded
        if (voicePhase.value == VoicePhase.LISTENING || voicePhase.value == VoicePhase.WAKE_STANDBY) {
            voiceEngine.stopListening()
        }
    }

    fun resetInactivityTimer() {
        inactivityJob?.cancel()
        val minutes = settings.value.autoLockMinutes
        if (minutes <= 0 || _authState.value !is OwnerAuthState.Unlocked) return
        inactivityJob = viewModelScope.launch {
            delay(minutes * 60_000L)
            lockNow()
        }
    }

    fun verifyPinSync(pin: String): Boolean {
        val s = settings.value
        return OwnerSecurityManager.verifyPin(pin, s.pinHash, s.pinSalt)
    }

    fun changeOwnerPin(currentPin: String, newPin: String): Boolean {
        if (!verifyPinSync(currentPin)) {
            _statusNotice.value = "Current PIN is incorrect."
            return false
        }
        if (newPin.length !in 4..8 || !newPin.all { it.isDigit() }) {
            _statusNotice.value = "New PIN must be 4 to 8 digits."
            return false
        }
        viewModelScope.launch {
            val hashed = withContext(Dispatchers.Default) { OwnerSecurityManager.hashPin(newPin) }
            prefsStore.updatePin(hashed.hashBase64, hashed.saltBase64)
            _statusNotice.value = "Owner PIN updated securely."
        }
        return true
    }

    fun resetOwnerAccount(currentPin: String): Boolean {
        if (!verifyPinSync(currentPin)) {
            _statusNotice.value = "Owner verification failed. Cannot reset."
            return false
        }
        viewModelScope.launch {
            voiceEngine.stopListening()
            voiceEngine.stopSpeaking()
            vaultRepo.clearChatHistory()
            vaultRepo.clearAllMemories()
            prefsStore.resetOwnerRegistration()
            _authState.value = OwnerAuthState.NeedsRegistration
        }
        return true
    }

    fun toggleEmergencyDisable() {
        val next = !settings.value.emergencyDisabled
        viewModelScope.launch {
            prefsStore.setEmergencyDisabled(next)
            if (next) {
                aiJob?.cancel()
                voiceEngine.stopListening()
                voiceEngine.stopSpeaking()
                _isThinking.value = false
                _streamingReply.value = ""
                _statusNotice.value = "Emergency Disable active. AI, mic, and speech are halted."
            } else {
                _statusNotice.value = "SWARA systems restored online."
            }
        }
    }

    fun currentAssistantStatus(): SwaraAssistantStatus {
        if (settings.value.emergencyDisabled) return SwaraAssistantStatus.DISABLED
        if (_isThinking.value) return SwaraAssistantStatus.THINKING
        return when (voicePhase.value) {
            VoicePhase.LISTENING -> SwaraAssistantStatus.LISTENING
            VoicePhase.WAKE_STANDBY -> SwaraAssistantStatus.WAKE_STANDBY
            VoicePhase.SPEAKING -> SwaraAssistantStatus.SPEAKING
            VoicePhase.IDLE -> if (!telemetry.value.isOnline) SwaraAssistantStatus.OFFLINE else SwaraAssistantStatus.IDLE
        }
    }

    fun dismissNotice() {
        _statusNotice.value = null
    }

    fun dismissAiError() {
        _aiError.value = null
    }

    fun onMicClicked() {
        resetInactivityTimer()
        if (settings.value.emergencyDisabled) {
            _statusNotice.value = "SWARA is in Emergency Disable mode. Re-enable systems first."
            return
        }
        when (voicePhase.value) {
            VoicePhase.SPEAKING -> voiceEngine.stopSpeaking()
            VoicePhase.LISTENING -> voiceEngine.stopListening()
            VoicePhase.WAKE_STANDBY, VoicePhase.IDLE -> startActiveListening()
        }
    }

    fun startActiveListening() {
        val langTag = when (settings.value.preferredLanguage) {
            "Hindi / Hinglish" -> "hi-IN"
            "English" -> "en-US"
            else -> "en-IN"
        }
        voiceEngine.startListening(
            languageTag = langTag,
            wakeStandby = false,
            customWakePhrase = settings.value.wakePhrase,
            onResult = { transcript ->
                sendMessage(transcript, fromVoice = true)
            },
            onError = { err ->
                if (err != "WAKE_RETRY") {
                    _statusNotice.value = err
                }
            }
        )
    }

    fun armWakePhraseStandby() {
        val s = settings.value
        if (!s.wakePhraseEnabled || s.emergencyDisabled || _authState.value !is OwnerAuthState.Unlocked) {
            return
        }
        if (!voiceEngine.hasRecordAudioPermission()) {
            _statusNotice.value = "Enable Microphone permission to use wake phrase listening."
            return
        }
        val langTag = if (s.preferredLanguage == "Hindi / Hinglish") "hi-IN" else "en-IN"
        voiceEngine.startListening(
            languageTag = langTag,
            wakeStandby = true,
            customWakePhrase = s.wakePhrase,
            onResult = { commandText ->
                sendMessage(commandText, fromVoice = true)
            },
            onError = { err ->
                if (err == "WAKE_RETRY" && settings.value.wakePhraseEnabled && _authState.value is OwnerAuthState.Unlocked) {
                    viewModelScope.launch {
                        delay(450)
                        armWakePhraseStandby()
                    }
                } else if (err != "WAKE_RETRY") {
                    _statusNotice.value = err
                }
            }
        )
    }

    fun stopVoiceOutput() {
        voiceEngine.stopSpeaking()
    }

    fun sendMessage(rawText: String, fromVoice: Boolean = false) {
        val prompt = rawText.trim()
        if (prompt.isBlank()) return
        resetInactivityTimer()
        _aiError.value = null

        val currentSettings = settings.value
        if (currentSettings.emergencyDisabled) {
            _statusNotice.value = "SWARA is currently disabled by the Master Kill Switch."
            return
        }

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            vaultRepo.addMessage(
                ChatMessageEntity(
                    role = "user",
                    content = prompt,
                    emotionalTone = if (fromVoice) "Voice" else "Text"
                )
            )

            // 1. Check owner-configured Custom Voice Commands first
            val customMatch = vaultRepo.getCustomCommandsSnapshot().firstOrNull {
                prompt.equals(it.triggerPhrase, ignoreCase = true) ||
                    prompt.lowercase().contains(it.triggerPhrase.lowercase())
            }
            if (customMatch != null) {
                val res = executeCustomCommand(customMatch)
                if (res != null) {
                    val reply = "Executed your custom command \"${customMatch.triggerPhrase}\": $res"
                    vaultRepo.addMessage(
                        ChatMessageEntity(
                            role = "assistant",
                            content = reply,
                            emotionalTone = "Focused",
                            actionLabel = customMatch.triggerPhrase,
                            actionStatus = res
                        )
                    )
                    speakIfEnabled(reply)
                    return@launch
                }
            }

            // 2. If offline, handle local device commands gracefully & clearly state offline status
            if (!telemetry.value.isOnline) {
                val offlineResult = tryLocalOfflineCommand(prompt)
                val replyText = if (offlineResult != null) {
                    offlineResult
                } else {
                    "I'm currently offline, Creator. Device controls like opening apps, alarms, and telemetry work locally, while Gemini reasoning requires an internet connection."
                }
                vaultRepo.addMessage(
                    ChatMessageEntity(
                        role = "assistant",
                        content = replyText,
                        emotionalTone = "Calm"
                    )
                )
                speakIfEnabled(replyText)
                return@launch
            }

            // 3. Stream from Gemini via Firebase AI Logic
            _isThinking.value = true
            _streamingReply.value = ""
            try {
                val recent = vaultRepo.getRecentMessages(12)
                val mems = vaultRepo.getMemoriesSnapshot()
                val appNames = _installedApps.value.map { it.label }

                val parsed = aiBrain.streamReply(
                    userMessage = prompt,
                    recentHistory = recent,
                    ownerName = currentSettings.ownerName,
                    preferredLanguage = currentSettings.preferredLanguage,
                    memories = mems,
                    telemetry = telemetry.value,
                    installedAppNames = appNames,
                    onPartialCleanText = { partial ->
                        _streamingReply.value = partial
                    }
                )

                _isThinking.value = false
                _streamingReply.value = ""

                var actionLabel: String? = null
                var actionStatus: String? = null
                var memTitle: String? = null
                var memContent: String? = null
                var memCategory: String? = null

                val directive = parsed.actionDirective
                if (directive != null) {
                    if (directive.type == "SUGGEST_MEMORY") {
                        memTitle = directive.params["title"] ?: "Saved Note"
                        memContent = directive.params["content"] ?: parsed.cleanText
                        memCategory = directive.params["category"] ?: "Preference"
                    } else {
                        val exec = executeDirective(directive)
                        actionLabel = directive.type.replace('_', ' ')
                        actionStatus = exec
                    }
                }

                vaultRepo.addMessage(
                    ChatMessageEntity(
                        role = "assistant",
                        content = parsed.cleanText,
                        emotionalTone = parsed.emotionalTone,
                        actionLabel = actionLabel,
                        actionStatus = actionStatus,
                        suggestedMemoryTitle = memTitle,
                        suggestedMemoryContent = memContent,
                        suggestedMemoryCategory = memCategory
                    )
                )

                speakIfEnabled(parsed.cleanText)
            } catch (e: TimeoutCancellationException) {
                _isThinking.value = false
                _streamingReply.value = ""
                Log.e(TAG, "Gemini request timed out", e)
                _aiError.value = "SWARA timed out reaching Gemini after fallback. Please check your connection and try again."
            } catch (e: CancellationException) {
                _isThinking.value = false
                _streamingReply.value = ""
                throw e
            } catch (e: Exception) {
                _isThinking.value = false
                _streamingReply.value = ""
                Log.e(TAG, "Gemini request failed", e)
                _aiError.value = e.localizedMessage ?: "Gemini request failed. Please verify network and Firebase setup."
            }
        }
    }

    private fun speakIfEnabled(text: String) {
        val s = settings.value
        if (!s.autoSpeakResponses || s.emergencyDisabled) return
        voiceEngine.speak(
            rawText = text,
            speed = s.voiceSpeed,
            pitch = s.voicePitch,
            voiceName = s.selectedVoiceName,
            onFinished = {
                viewModelScope.launch {
                    val latest = settings.value
                    if (_authState.value is OwnerAuthState.Unlocked && !latest.emergencyDisabled) {
                        if (latest.continuousConversation) {
                            delay(250)
                            startActiveListening()
                        } else if (latest.wakePhraseEnabled) {
                            delay(350)
                            armWakePhraseStandby()
                        }
                    }
                }
            }
        )
    }

    private suspend fun executeCustomCommand(cmd: CustomCommandEntity): String? {
        return when (cmd.actionType) {
            "OPEN_APP" -> handleActionResult(deviceController.launchAppByName(cmd.actionTarget))
            "WEB_SEARCH" -> handleActionResult(deviceController.openBrowserOrSearch(cmd.actionTarget))
            "OPEN_PANEL" -> {
                val panel = SystemPanel.entries.firstOrNull {
                    it.name.equals(cmd.actionTarget, ignoreCase = true)
                } ?: SystemPanel.SETTINGS
                handleActionResult(deviceController.openSystemPanel(panel))
            }
            else -> null
        }
    }

    private fun tryLocalOfflineCommand(prompt: String): String? {
        val lower = prompt.lowercase()
        return when {
            lower.contains("battery") -> {
                val t = telemetry.value
                "Your battery is at ${t.batteryPercent}% (${t.chargingSource}, ${t.batteryTempCelsius}°C)."
            }
            lower.contains("camera") -> handleActionResult(deviceController.openCamera())
            lower.contains("wifi") || lower.contains("wi-fi") ->
                handleActionResult(deviceController.openSystemPanel(SystemPanel.WIFI))
            lower.contains("bluetooth") ->
                handleActionResult(deviceController.openSystemPanel(SystemPanel.BLUETOOTH))
            lower.contains("settings") ->
                handleActionResult(deviceController.openSystemPanel(SystemPanel.SETTINGS))
            lower.contains("play") || lower.contains("pause") ->
                handleActionResult(deviceController.controlMedia(MediaCommand.PLAY_PAUSE))
            lower.contains("next") ->
                handleActionResult(deviceController.controlMedia(MediaCommand.NEXT))
            lower.startsWith("open ") ->
                handleActionResult(deviceController.launchAppByName(prompt.removePrefix("open ")))
            else -> null
        }
    }

    private suspend fun executeDirective(directive: SwaraActionDirective): String {
        val p = directive.params
        return when (directive.type) {
            "OPEN_APP" -> handleActionResult(
                deviceController.launchAppByName(p["target"].orEmpty())
            )
            "SET_ALARM" -> {
                val hour = p["hour"]?.toIntOrNull() ?: 7
                val min = p["minute"]?.toIntOrNull() ?: 0
                val label = p["label"] ?: "SWARA Alarm"
                handleActionResult(deviceController.setAlarm(hour, min, label))
            }
            "SET_TIMER" -> {
                val sec = p["seconds"]?.toIntOrNull() ?: 60
                val label = p["label"] ?: "SWARA Timer"
                handleActionResult(deviceController.setTimer(sec, label))
            }
            "OPEN_CAMERA" -> handleActionResult(deviceController.openCamera())
            "OPEN_DIALER" -> {
                val rawTarget = p["number"].orEmpty()
                val resolvedNumber = if (rawTarget.any { it.isLetter() }) {
                    deviceController.lookupContactPhone(rawTarget) ?: rawTarget
                } else {
                    rawTarget
                }
                handleActionResult(deviceController.openDialer(resolvedNumber.ifBlank { null }))
            }
            "OPEN_CONTACTS" -> handleActionResult(deviceController.openContacts())
            "OPEN_MAPS" -> handleActionResult(deviceController.openMaps(p["query"]))
            "OPEN_YOUTUBE" -> handleActionResult(deviceController.openYouTube(p["query"]))
            "WEB_SEARCH" -> handleActionResult(
                deviceController.openBrowserOrSearch(p["query"] ?: "https://www.google.com")
            )
            "OPEN_SETTINGS" -> {
                val panel = when (p["panel"]?.lowercase()) {
                    "wifi", "wi-fi" -> SystemPanel.WIFI
                    "bluetooth" -> SystemPanel.BLUETOOTH
                    "location" -> SystemPanel.LOCATION
                    "sound", "volume" -> SystemPanel.SOUND
                    "apps" -> SystemPanel.APPS
                    "assistant" -> SystemPanel.ASSISTANT
                    "accessibility" -> SystemPanel.ACCESSIBILITY
                    "notification_access" -> SystemPanel.NOTIFICATION_ACCESS
                    else -> SystemPanel.SETTINGS
                }
                handleActionResult(deviceController.openSystemPanel(panel))
            }
            "MEDIA_CONTROL" -> {
                val cmd = when (p["command"]?.lowercase()) {
                    "next" -> MediaCommand.NEXT
                    "previous", "prev" -> MediaCommand.PREVIOUS
                    else -> MediaCommand.PLAY_PAUSE
                }
                handleActionResult(deviceController.controlMedia(cmd))
            }
            "CREATE_REMINDER" -> {
                val title = p["title"] ?: "SWARA Reminder"
                val mins = (p["minutes_from_now"]?.toLongOrNull() ?: 10L).coerceAtLeast(1L)
                scheduleLocalReminder(title, "", mins)
                "Scheduled reminder \"$title\" in $mins min."
            }
            "SHARE_TEXT" -> handleActionResult(
                deviceController.requestShareText(p["text"].orEmpty())
            )
            "NOTIFICATION_BRIEFING" -> handleActionResult(deviceController.getNotificationBriefing())
            "ACCESSIBILITY_NAV" -> {
                val nav = when (p["nav"]?.lowercase()) {
                    "home" -> SwaraGlobalNavAction.HOME
                    "back" -> SwaraGlobalNavAction.BACK
                    "recents" -> SwaraGlobalNavAction.RECENTS
                    "notifications" -> SwaraGlobalNavAction.NOTIFICATIONS
                    "quick_settings" -> SwaraGlobalNavAction.QUICK_SETTINGS
                    "lock_screen" -> SwaraGlobalNavAction.LOCK_SCREEN
                    else -> SwaraGlobalNavAction.HOME
                }
                handleActionResult(deviceController.performAccessibilityAction(nav))
            }
            else -> "Action noted."
        }
    }

    fun handleActionResult(result: ActionExecutionResult): String {
        return when (result) {
            is ActionExecutionResult.Success -> {
                _statusNotice.value = result.message
                result.message
            }
            is ActionExecutionResult.RequiresConfirmation -> {
                _confirmationRequest.value = ConfirmationRequest(
                    title = result.title,
                    description = result.description,
                    action = result.pendingAction
                )
                "Awaiting owner confirmation."
            }
            is ActionExecutionResult.Restricted -> {
                _statusNotice.value = result.explanation
                result.fallbackAction?.invoke()
                result.explanation
            }
            is ActionExecutionResult.Error -> {
                _statusNotice.value = result.message
                result.message
            }
        }
    }

    fun confirmSensitiveAction() {
        val req = _confirmationRequest.value ?: return
        _confirmationRequest.value = null
        val res = when (val action = req.action) {
            is PendingSensitiveAction.DialNumber ->
                deviceController.openDialer(action.number, confirmed = true)
            is PendingSensitiveAction.ShareContent ->
                deviceController.requestShareText(action.text, confirmed = true)
            is PendingSensitiveAction.EmailDraft ->
                deviceController.requestEmailDraft(action.to, action.subject, action.body, confirmed = true)
        }
        handleActionResult(res)
    }

    fun cancelSensitiveAction() {
        _confirmationRequest.value = null
        _statusNotice.value = "Action cancelled by owner."
    }

    fun approveSuggestedMemory(message: ChatMessageEntity) {
        val title = message.suggestedMemoryTitle ?: return
        val content = message.suggestedMemoryContent ?: return
        val cat = message.suggestedMemoryCategory ?: "Preference"
        viewModelScope.launch {
            vaultRepo.addMemory(title = title, content = content, category = cat)
            vaultRepo.updateMessage(
                message.copy(
                    suggestedMemoryTitle = null,
                    suggestedMemoryContent = null,
                    actionLabel = "Memory Saved",
                    actionStatus = "Stored \"$title\" in Private Vault"
                )
            )
            _statusNotice.value = "Saved \"$title\" to SWARA's private memory."
        }
    }

    fun dismissSuggestedMemory(message: ChatMessageEntity) {
        viewModelScope.launch {
            vaultRepo.updateMessage(
                message.copy(
                    suggestedMemoryTitle = null,
                    suggestedMemoryContent = null
                )
            )
        }
    }

    fun addMemory(title: String, content: String, category: String, isPinned: Boolean = false) {
        if (title.isBlank() || content.isBlank()) return
        viewModelScope.launch {
            vaultRepo.addMemory(title, content, category, isPinned)
            _statusNotice.value = "Memory added to private vault."
        }
    }

    fun updateMemory(memory: MemoryEntity) {
        viewModelScope.launch {
            vaultRepo.updateMemory(memory)
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch {
            vaultRepo.deleteMemory(id)
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            vaultRepo.clearChatHistory()
            _statusNotice.value = "Conversation history cleared."
        }
    }

    fun scheduleLocalReminder(title: String, notes: String, delayMinutes: Long) {
        if (title.isBlank()) return
        val triggerAt = System.currentTimeMillis() + (delayMinutes.coerceAtLeast(1L) * 60_000L)
        viewModelScope.launch {
            vaultRepo.addReminder(title, notes, triggerAt)
            _statusNotice.value = "Reminder \"$title\" set for $delayMinutes min from now."
            // Also display immediate notification confirmation or delayed notification while app process is alive
            launch {
                delay(delayMinutes.coerceAtLeast(1L) * 60_000L)
                deviceController.showSwaraNotification("SWARA Reminder", title)
            }
        }
    }

    fun toggleReminderComplete(reminder: ReminderEntity) {
        viewModelScope.launch {
            vaultRepo.toggleReminderComplete(reminder)
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch {
            vaultRepo.deleteReminder(id)
        }
    }

    fun addCustomCommand(phrase: String, actionType: String, target: String) {
        if (phrase.isBlank() || target.isBlank()) return
        viewModelScope.launch {
            vaultRepo.addCustomCommand(phrase, actionType, target)
            _statusNotice.value = "Custom voice command \"$phrase\" saved."
        }
    }

    fun deleteCustomCommand(id: Long) {
        viewModelScope.launch {
            vaultRepo.deleteCustomCommand(id)
        }
    }

    fun adjustAudioStream(streamType: Int, value: Int) {
        handleActionResult(deviceController.setStreamVolume(streamType, value))
        telemetryManager.refreshAudio()
    }

    fun updateOwnerName(name: String) = viewModelScope.launch { prefsStore.updateOwnerName(name) }
    fun setBiometricEnabled(enabled: Boolean) = viewModelScope.launch { prefsStore.setBiometricEnabled(enabled) }
    fun setAutoLockMinutes(minutes: Int) = viewModelScope.launch {
        prefsStore.setAutoLockMinutes(minutes)
        resetInactivityTimer()
    }
    fun setRequireAuthForSensitiveActions(required: Boolean) = viewModelScope.launch {
        prefsStore.setRequireAuthForSensitiveActions(required)
    }
    fun setPreferredLanguage(language: String) = viewModelScope.launch { prefsStore.setPreferredLanguage(language) }
    fun setVoiceSpeed(speed: Float) = viewModelScope.launch { prefsStore.setVoiceSpeed(speed) }
    fun setVoicePitch(pitch: Float) = viewModelScope.launch { prefsStore.setVoicePitch(pitch) }
    fun setSelectedVoice(name: String) = viewModelScope.launch { prefsStore.setSelectedVoiceName(name) }
    fun setAutoSpeak(enabled: Boolean) = viewModelScope.launch { prefsStore.setAutoSpeakResponses(enabled) }
    fun setContinuousConversation(enabled: Boolean) = viewModelScope.launch {
        prefsStore.setContinuousConversation(enabled)
    }
    fun setWakePhraseEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsStore.setWakePhraseEnabled(enabled)
        if (enabled) armWakePhraseStandby() else voiceEngine.stopListening()
    }
    fun setWakePhrase(phrase: String) = viewModelScope.launch { prefsStore.setWakePhrase(phrase) }

    fun testVoiceSample() {
        val s = settings.value
        voiceEngine.speak(
            rawText = "Hello ${s.ownerName}. I am SWARA, calibrated to your preferred voice speed and pitch.",
            speed = s.voiceSpeed,
            pitch = s.voicePitch,
            voiceName = s.selectedVoiceName
        )
    }

    fun isAccessibilityEnabled(): Boolean =
        SwaraAccessibilityService.isEnabledInSettings(getApplication())

    fun isNotificationAccessEnabled(): Boolean =
        SwaraNotificationListenerService.isEnabledInSettings(getApplication())

    fun launchInstalledApp(app: InstalledAppInfo) {
        handleActionResult(deviceController.launchAppByPackage(app.packageName, app.label))
    }

    fun runQuickAction(actionKey: String) {
        resetInactivityTimer()
        when (actionKey) {
            "camera" -> handleActionResult(deviceController.openCamera())
            "alarm" -> handleActionResult(deviceController.setAlarm(7, 0, "SWARA Morning Alarm"))
            "timer" -> handleActionResult(deviceController.setTimer(300, "SWARA 5-Min Timer"))
            "maps" -> handleActionResult(deviceController.openMaps(null))
            "youtube" -> handleActionResult(deviceController.openYouTube(null))
            "dialer" -> handleActionResult(deviceController.openDialer(null))
            "wifi" -> handleActionResult(deviceController.openSystemPanel(SystemPanel.WIFI))
            "briefing" -> handleActionResult(deviceController.getNotificationBriefing())
            "play_pause" -> handleActionResult(deviceController.controlMedia(MediaCommand.PLAY_PAUSE))
            "calendar" -> handleActionResult(deviceController.createCalendarEvent("SWARA Scheduled Event"))
        }
    }

    override fun onCleared() {
        super.onCleared()
        telemetryManager.stop()
        voiceEngine.release()
    }
}
