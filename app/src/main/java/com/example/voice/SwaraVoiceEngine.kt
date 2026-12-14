package com.example.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class VoiceOption(
    val name: String,
    val displayLabel: String,
    val localeTag: String,
    val isNetwork: Boolean
)

enum class VoicePhase {
    IDLE,
    WAKE_STANDBY,
    LISTENING,
    SPEAKING
}

class SwaraVoiceEngine(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false

    private val _phase = MutableStateFlow(VoicePhase.IDLE)
    val phase: StateFlow<VoicePhase> = _phase.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<VoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<VoiceOption>> = _availableVoices.asStateFlow()

    private var onFinalTranscript: ((String) -> Unit)? = null
    private var onSpeechError: ((String) -> Unit)? = null
    private var onTtsFinished: (() -> Unit)? = null
    private var wakeModeActive = false
    private var wakePhrase = "Hey SWARA"
    private var activeLanguageTag = "en-IN"

    init {
        initTts()
    }

    private fun initTts() {
        textToSpeech = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                textToSpeech?.language = Locale("en", "IN")
                loadVoices()
                textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _phase.value = VoicePhase.SPEAKING
                    }

                    override fun onDone(utteranceId: String?) {
                        if (_phase.value == VoicePhase.SPEAKING) {
                            _phase.value = VoicePhase.IDLE
                        }
                        onTtsFinished?.invoke()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (_phase.value == VoicePhase.SPEAKING) {
                            _phase.value = VoicePhase.IDLE
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        if (_phase.value == VoicePhase.SPEAKING) {
                            _phase.value = VoicePhase.IDLE
                        }
                    }
                })
            }
        }
    }

    private fun loadVoices() {
        val tts = textToSpeech ?: return
        val voices = try {
            tts.voices.orEmpty()
        } catch (_: Exception) {
            emptySet<Voice>()
        }

        val filtered = voices
            .filter { v ->
                val lang = v.locale.language.lowercase()
                lang == "en" || lang == "hi"
            }
            .sortedWith(
                compareByDescending<Voice> { isLikelyFemaleVoice(it) }
                    .thenByDescending { it.locale.country.equals("IN", ignoreCase = true) }
                    .thenBy { it.isNetworkConnectionRequired }
                    .thenBy { it.name }
            )
            .take(24)
            .map { v ->
                val tag = v.locale.toLanguageTag()
                val femaleHint = if (isLikelyFemaleVoice(v)) "Female" else "Voice"
                val offlineHint = if (v.isNetworkConnectionRequired) "Cloud" else "Offline"
                VoiceOption(
                    name = v.name,
                    displayLabel = "${v.locale.displayName} • $femaleHint ($offlineHint)",
                    localeTag = tag,
                    isNetwork = v.isNetworkConnectionRequired
                )
            }

        _availableVoices.value = filtered

        // Default to best natural female voice if available
        val preferred = voices
            .filter { v -> v.locale.language.lowercase() in listOf("en", "hi") }
            .sortedWith(
                compareByDescending<Voice> { isLikelyFemaleVoice(it) }
                    .thenByDescending { it.locale.country.equals("IN", ignoreCase = true) }
                    .thenBy { it.isNetworkConnectionRequired }
            )
            .firstOrNull()
        if (preferred != null) {
            tts.voice = preferred
        }
    }

    private fun isLikelyFemaleVoice(voice: Voice): Boolean {
        val n = voice.name.lowercase()
        val features = voice.features.orEmpty().joinToString(",").lowercase()
        return n.contains("female") ||
            n.contains("sfg") ||
            n.contains("iob") ||
            n.contains("iod") ||
            n.contains("tpf") ||
            n.contains("fis") ||
            n.contains("en-in-x-ene") ||
            n.contains("en-us-x-sfg") ||
            n.contains("en-us-x-tpf") ||
            n.contains("hi-in-x-hia") ||
            n.contains("hi-in-x-hid") ||
            features.contains("female")
    }

    fun hasRecordAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun isSpeechRecognitionAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(context)
    }

    fun startListening(
        languageTag: String = "en-IN",
        wakeStandby: Boolean = false,
        customWakePhrase: String = "Hey SWARA",
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!hasRecordAudioPermission()) {
            onError("Microphone permission is not granted. Please enable Microphone access in Permissions Hub.")
            return
        }
        if (!isSpeechRecognitionAvailable()) {
            onError("Android Speech Recognition service is not available on this device.")
            return
        }

        stopSpeaking()
        destroyRecognizer()

        wakeModeActive = wakeStandby
        wakePhrase = customWakePhrase.ifBlank { "Hey SWARA" }
        activeLanguageTag = languageTag
        onFinalTranscript = onResult
        onSpeechError = onError
        _partialText.value = ""
        _rmsLevel.value = 0f

        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        speechRecognizer = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _phase.value = if (wakeModeActive) VoicePhase.WAKE_STANDBY else VoicePhase.LISTENING
            }

            override fun onBeginningOfSpeech() {
                _phase.value = VoicePhase.LISTENING
            }

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _rmsLevel.value = normalized
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                _rmsLevel.value = 0f
            }

            override fun onError(error: Int) {
                _rmsLevel.value = 0f
                val wasWake = wakeModeActive
                _phase.value = VoicePhase.IDLE
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                    SpeechRecognizer.ERROR_CLIENT -> return
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Speech recognition needs a network connection or offline speech pack."
                    SpeechRecognizer.ERROR_NO_MATCH -> if (wasWake) "" else "I didn't catch that. Try speaking again."
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech engine is busy. Please wait a moment."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> if (wasWake) "" else "No speech detected."
                    else -> "Voice input encountered an error ($error)."
                }
                if (msg.isNotBlank()) {
                    onSpeechError?.invoke(msg)
                } else if (wasWake) {
                    // Signal caller cleanly via empty error or wake standby reset
                    onSpeechError?.invoke("WAKE_RETRY")
                }
            }

            override fun onResults(results: Bundle?) {
                _rmsLevel.value = 0f
                _phase.value = VoicePhase.IDLE
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val transcript = matches?.firstOrNull()?.trim().orEmpty()
                _partialText.value = ""
                if (transcript.isBlank()) return

                if (wakeModeActive) {
                    val lower = transcript.lowercase()
                    val wakeLower = wakePhrase.lowercase()
                    if (lower.contains(wakeLower) || lower.contains("swara")) {
                        val stripped = transcript
                            .replace(Regex("(?i)${Regex.escape(wakePhrase)}"), "")
                            .replace(Regex("(?i)\\bhey swara\\b|\\bswara\\b"), "")
                            .trim(' ', ',', '.', '!')
                        onFinalTranscript?.invoke(
                            if (stripped.isNotBlank()) stripped else "Hello SWARA"
                        )
                    } else {
                        onSpeechError?.invoke("WAKE_RETRY")
                    }
                } else {
                    onFinalTranscript?.invoke(transcript)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull().orEmpty()
                if (text.isNotBlank()) {
                    _partialText.value = text
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, activeLanguageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        recognizer.startListening(intent)
    }

    fun stopListening() {
        wakeModeActive = false
        _rmsLevel.value = 0f
        _partialText.value = ""
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
        } catch (_: Exception) {
        }
        if (_phase.value == VoicePhase.LISTENING || _phase.value == VoicePhase.WAKE_STANDBY) {
            _phase.value = VoicePhase.IDLE
        }
    }

    private fun destroyRecognizer() {
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }

    fun speak(
        rawText: String,
        speed: Float = 1.0f,
        pitch: Float = 1.05f,
        voiceName: String = "",
        onFinished: (() -> Unit)? = null
    ) {
        val tts = textToSpeech
        if (tts == null || !ttsReady) {
            onFinished?.invoke()
            return
        }
        val cleanText = sanitizeForSpeech(rawText)
        if (cleanText.isBlank()) {
            onFinished?.invoke()
            return
        }
        onTtsFinished = onFinished

        if (voiceName.isNotBlank()) {
            tts.voices?.firstOrNull { it.name == voiceName }?.let { selected ->
                tts.voice = selected
            }
        }
        tts.setSpeechRate(speed.coerceIn(0.6f, 1.6f))
        tts.setPitch(pitch.coerceIn(0.7f, 1.4f))

        val utteranceId = UUID.randomUUID().toString()
        _phase.value = VoicePhase.SPEAKING
        tts.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stopSpeaking() {
        onTtsFinished = null
        try {
            textToSpeech?.stop()
        } catch (_: Exception) {
        }
        if (_phase.value == VoicePhase.SPEAKING) {
            _phase.value = VoicePhase.IDLE
        }
    }

    private fun sanitizeForSpeech(text: String): String {
        return text
            .replace(Regex("```[\\s\\S]*?```"), "Code block provided on screen.")
            .replace(Regex("\\*\\*|__|`|#"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun release() {
        stopListening()
        destroyRecognizer()
        stopSpeaking()
        try {
            textToSpeech?.shutdown()
        } catch (_: Exception) {
        }
        textToSpeech = null
    }
}
