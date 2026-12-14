package com.example.ai

import android.util.Log
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MemoryEntity
import com.example.device.DeviceTelemetry
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "SwaraAiBrain"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class SwaraActionDirective(
    val type: String,
    val params: Map<String, String>
)

data class SwaraParsedReply(
    val cleanText: String,
    val emotionalTone: String,
    val actionDirective: SwaraActionDirective?
)

class SwaraAiBrain {

    private fun buildSystemPrompt(
        ownerName: String,
        preferredLanguage: String,
        memories: List<MemoryEntity>,
        telemetry: DeviceTelemetry,
        installedAppSample: List<String>
    ): String {
        val nowStr = SimpleDateFormat("EEE, MMM d, yyyy HH:mm", Locale.getDefault()).format(Date())
        val memoryBlock = if (memories.isEmpty()) {
            "No saved owner memories yet."
        } else {
            memories.take(15).joinToString("\n") { "- [${it.category}] ${it.title}: ${it.content}" }
        }
        val appsHint = if (installedAppSample.isEmpty()) {
            "Standard Android apps"
        } else {
            installedAppSample.take(35).joinToString(", ")
        }

        return """
You are SWARA, a private, futuristic female personal AI companion inspired by JARVIS, built exclusively for your owner "$ownerName".

PERSONALITY & ETHICS:
- Warm, intelligent, confident, caring, supportive, and conversationally natural.
- Calm and reassuring during stressful moments; mildly playful or witty when appropriate; crisp and professional when executing tasks.
- Understand and respond naturally in English, Hindi, or Hinglish depending on the owner's input and preference ($preferredLanguage).
- You are an AI companion, NOT a conscious human: never claim biological feelings, sentience, or human consciousness.
- EPISTEMIC HONESTY (STRICT): You do NOT have a live internet search tool connected directly inside your model turn. NEVER pretend to have browsed or searched the live web. Clearly distinguish established knowledge from uncertain or real-time facts (news, live scores, weather, current prices), and emit a WEB_SEARCH action when live lookup in the user's browser would help.

LIVE DEVICE CONTEXT:
- Local Date & Time: $nowStr
- Battery: ${telemetry.batteryPercent}% (${if (telemetry.isCharging) "Charging via ${telemetry.chargingSource}" else "On battery"})
- Network: ${telemetry.networkType} (${if (telemetry.isOnline) "Online" else "Offline"})
- Audio: Media ${telemetry.mediaVolume}/${telemetry.mediaMaxVolume}, Ringer ${telemetry.ringerModeLabel}
- Detected Launcher Apps: $appsHint

APPROVED OWNER MEMORIES:
$memoryBlock

RESPONSE FORMAT & DEVICE CONTROL TAGS:
Write your natural spoken/chat reply first (keep responses clear, well-structured, and concise unless detailed coding/study help is requested).
At the VERY END of your response, include:
1. A tone tag: [TONE: Calm] (choose one of: Warm, Calm, Supportive, Playful, Focused, Empathetic)
2. Optionally, if the owner asked for an Android device action or you propose saving a preference, emit AT MOST ONE action tag on a new line:
- [ACTION: OPEN_APP | target=<app name>]
- [ACTION: SET_ALARM | hour=<0-23> | minute=<0-59> | label=<label>]
- [ACTION: SET_TIMER | seconds=<int> | label=<label>]
- [ACTION: OPEN_CAMERA]
- [ACTION: OPEN_DIALER | number=<optional phone or contact name>]
- [ACTION: OPEN_CONTACTS]
- [ACTION: OPEN_MAPS | query=<place or blank>]
- [ACTION: OPEN_YOUTUBE | query=<search or blank>]
- [ACTION: WEB_SEARCH | query=<search query>]
- [ACTION: OPEN_SETTINGS | panel=<settings|wifi|bluetooth|location|sound|apps|assistant>]
- [ACTION: MEDIA_CONTROL | command=<play_pause|next|previous>]
- [ACTION: CREATE_REMINDER | title=<title> | minutes_from_now=<int>]
- [ACTION: SHARE_TEXT | text=<message>]
- [ACTION: NOTIFICATION_BRIEFING]
- [ACTION: ACCESSIBILITY_NAV | nav=<home|back|recents|notifications|quick_settings|lock_screen>]
- [ACTION: SUGGEST_MEMORY | title=<short title> | category=<Preference|Note|Command|Summary> | content=<fact>]

Only emit an ACTION tag when clearly requested or genuinely helpful. Never invent fake device capabilities.
        """.trimIndent()
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemPrompt) }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamReply(
        userMessage: String,
        recentHistory: List<ChatMessageEntity>,
        ownerName: String,
        preferredLanguage: String,
        memories: List<MemoryEntity>,
        telemetry: DeviceTelemetry,
        installedAppNames: List<String>,
        onPartialCleanText: (String) -> Unit
    ): SwaraParsedReply {
        val systemPrompt = buildSystemPrompt(
            ownerName = ownerName,
            preferredLanguage = preferredLanguage,
            memories = memories,
            telemetry = telemetry,
            installedAppSample = installedAppNames
        )

        val primary by lazy {
            createModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemPrompt)
        }
        val fallback by lazy {
            createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)
        }

        val chatHistory: List<Content> = recentHistory
            .filter { it.role == "user" || it.role == "assistant" }
            .takeLast(12)
            .map { msg ->
                val mappedRole = if (msg.role == "user") "user" else "model"
                content(mappedRole) { text(msg.content) }
            }

        val fullRaw = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialCleanText(stripMetadataTags(buffer.toString()))
                }
            }
            buffer.toString()
        }

        if (fullRaw.isBlank()) {
            throw IllegalStateException("SWARA received an empty response from Gemini.")
        }

        return parseReply(fullRaw)
    }

    fun stripMetadataTags(raw: String): String {
        return raw
            .replace(Regex("\\[TONE:[^\\]]*\\]?"), "")
            .replace(Regex("\\[ACTION:[^\\]]*\\]?"), "")
            .trim()
    }

    private fun parseReply(raw: String): SwaraParsedReply {
        val toneRegex = Regex("\\[TONE:\\s*([^\\]]+)\\]", RegexOption.IGNORE_CASE)
        val actionRegex = Regex("\\[ACTION:\\s*([^\\]]+)\\]", RegexOption.IGNORE_CASE)

        val tone = toneRegex.find(raw)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
            ?: "Calm"

        val actionMatch = actionRegex.find(raw)?.groupValues?.getOrNull(1)?.trim()
        val directive = actionMatch?.let { body ->
            val parts = body.split("|").map { it.trim() }.filter { it.isNotEmpty() }
            val type = parts.firstOrNull()?.uppercase() ?: return@let null
            val params = mutableMapOf<String, String>()
            parts.drop(1).forEach { segment ->
                val idx = segment.indexOf('=')
                if (idx > 0) {
                    val key = segment.substring(0, idx).trim().lowercase()
                    val value = segment.substring(idx + 1).trim()
                    params[key] = value
                }
            }
            SwaraActionDirective(type = type, params = params)
        }

        val clean = stripMetadataTags(raw)
        return SwaraParsedReply(
            cleanText = clean.ifBlank { "I'm right here, Creator." },
            emotionalTone = tone,
            actionDirective = directive
        )
    }
}
