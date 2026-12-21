package com.example.agent

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class VoiceState {
    IDLE,
    WAKE_STANDBY,
    LISTENING_COMMAND,
    SPEAKING,
}

class VoiceEngine(
    private val context: Context,
    private val onWakeDetected: () -> Unit,
    private val onCommandCaptured: (String) -> Unit,
    private val onError: (String) -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private var keepWakeLoop = false
    private var expectingDirectCommand = false

    private val _voiceState = MutableStateFlow(VoiceState.IDLE)
    val voiceState: StateFlow<VoiceState> = _voiceState.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.getDefault()
                    ttsReady = true
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _voiceState.value = VoiceState.SPEAKING
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                if (keepWakeLoop) startRecognizerInternal(direct = false)
                                else _voiceState.value = VoiceState.IDLE
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                if (keepWakeLoop) startRecognizerInternal(direct = false)
                                else _voiceState.value = VoiceState.IDLE
                            }
                        }
                    })
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "TTS initialization failed", e)
        }
    }

    fun isSpeechAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun startWakeWordMode() {
        if (!isSpeechAvailable()) {
            onError("Speech recognition service is not available on this device.")
            return
        }
        keepWakeLoop = true
        expectingDirectCommand = false
        _voiceState.value = VoiceState.WAKE_STANDBY
        _partialTranscript.value = "Say \"Hi\" or \"MyGen\" to activate..."
        mainHandler.post { startRecognizerInternal(direct = false) }
    }

    fun stopAllListening() {
        keepWakeLoop = false
        expectingDirectCommand = false
        mainHandler.post {
            runCatching { recognizer?.stopListening() }
            runCatching { recognizer?.cancel() }
            _voiceState.value = VoiceState.IDLE
            _rmsLevel.value = 0f
            _partialTranscript.value = ""
        }
    }

    fun startSingleCommand() {
        if (!isSpeechAvailable()) {
            onError("Speech recognition service is not available on this device.")
            return
        }
        stopSpeaking()
        expectingDirectCommand = true
        pulseHaptic()
        _voiceState.value = VoiceState.LISTENING_COMMAND
        _partialTranscript.value = "Listening..."
        mainHandler.post { startRecognizerInternal(direct = true) }
    }

    fun speak(text: String, speed: Float = 1.0f, pitch: Float = 1.0f) {
        if (!ttsReady || text.isBlank()) return
        val cleanText = text
            .replace(Regex("```[\\s\\S]*?```"), "Code block ready.")
            .replace(Regex("[*_`#>]"), "")
            .take(1200)
        mainHandler.post {
            runCatching { recognizer?.cancel() }
            tts?.setSpeechRate(speed.coerceIn(0.5f, 2.0f))
            tts?.setPitch(pitch.coerceIn(0.5f, 2.0f))
            tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "mygen_${System.currentTimeMillis()}")
        }
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
        if (_voiceState.value == VoiceState.SPEAKING) {
            _voiceState.value = if (keepWakeLoop) VoiceState.WAKE_STANDBY else VoiceState.IDLE
        }
    }

    private fun startRecognizerInternal(direct: Boolean) {
        if (_voiceState.value == VoiceState.SPEAKING) return
        runCatching { recognizer?.destroy() }
        recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _voiceState.value = if (direct || expectingDirectCommand) {
                        VoiceState.LISTENING_COMMAND
                    } else {
                        VoiceState.WAKE_STANDBY
                    }
                }

                override fun onBeginningOfSpeech() {}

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
                    if (keepWakeLoop && !expectingDirectCommand) {
                        mainHandler.postDelayed({
                            if (keepWakeLoop && _voiceState.value != VoiceState.SPEAKING) {
                                startRecognizerInternal(direct = false)
                            }
                        }, 300L)
                    } else if (error != SpeechRecognizer.ERROR_NO_MATCH && error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                        _voiceState.value = if (keepWakeLoop) VoiceState.WAKE_STANDBY else VoiceState.IDLE
                        if (direct) onError("Voice capture error ($error). Tap mic to try again.")
                    } else {
                        _voiceState.value = if (keepWakeLoop) VoiceState.WAKE_STANDBY else VoiceState.IDLE
                        expectingDirectCommand = false
                    }
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    val spoken = matches.firstOrNull().orEmpty().trim()
                    _rmsLevel.value = 0f
                    handleSpokenPhrase(spoken, direct)
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    val partial = matches.firstOrNull().orEmpty().trim()
                    if (partial.isNotEmpty()) {
                        _partialTranscript.value = partial
                        if (!expectingDirectCommand && containsWakeWord(partial)) {
                            pulseHaptic()
                            onWakeDetected()
                            _voiceState.value = VoiceState.LISTENING_COMMAND
                        }
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        runCatching { recognizer?.startListening(intent) }.onFailure { err ->
            Log.e(TAG, "startListening failed", err)
            _voiceState.value = VoiceState.IDLE
            onError(err.localizedMessage ?: "Failed to start microphone.")
        }
    }

    private fun handleSpokenPhrase(spoken: String, wasDirect: Boolean) {
        if (spoken.isBlank()) {
            expectingDirectCommand = false
            if (keepWakeLoop) startRecognizerInternal(direct = false)
            else _voiceState.value = VoiceState.IDLE
            return
        }

        val hasWake = containsWakeWord(spoken)
        if (wasDirect || expectingDirectCommand) {
            expectingDirectCommand = false
            val command = stripWakeWord(spoken).ifBlank { spoken }
            _partialTranscript.value = ""
            _voiceState.value = if (keepWakeLoop) VoiceState.WAKE_STANDBY else VoiceState.IDLE
            onCommandCaptured(command)
        } else if (hasWake) {
            val remainder = stripWakeWord(spoken)
            pulseHaptic()
            onWakeDetected()
            if (remainder.length >= 2) {
                _partialTranscript.value = ""
                onCommandCaptured(remainder)
                if (keepWakeLoop) {
                    mainHandler.postDelayed({ startRecognizerInternal(direct = false) }, 500L)
                }
            } else {
                // User said "Hi" / "Hey" / "Hello" / "MyGen" alone — greet and immediately listen!
                _partialTranscript.value = "MyGen activated — listening for your command..."
                onCommandCaptured("Hi")
                expectingDirectCommand = true
                _voiceState.value = VoiceState.LISTENING_COMMAND
                mainHandler.postDelayed({ startRecognizerInternal(direct = true) }, 950L)
            }
        } else if (keepWakeLoop) {
            _partialTranscript.value = "Say \"Hi\" or \"MyGen\" to activate..."
            mainHandler.postDelayed({ startRecognizerInternal(direct = false) }, 220L)
        } else {
            _voiceState.value = VoiceState.IDLE
        }
    }

    private fun containsWakeWord(input: String): Boolean = WAKE_REGEX.containsMatchIn(input)

    private fun stripWakeWord(input: String): String =
        input.replace(WAKE_PREFIX_REGEX, "").trim()

    private fun pulseHaptic() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(45L)
            }
        }
    }

    fun release() {
        keepWakeLoop = false
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { recognizer?.destroy() }
        recognizer = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }

    private companion object {
        const val TAG = "MyGenVoice"
        val WAKE_REGEX = Regex(
            "\\b(hi|hey|hello|my\\s?gen|my\\s?gin|maigen|hey\\s+my\\s?gen|hi\\s+my\\s?gen|ok\\s+my\\s?gen)\\b",
            RegexOption.IGNORE_CASE
        )
        val WAKE_PREFIX_REGEX = Regex(
            "^(?:(?:hi|hey|hello|ok)\\s+)?(?:my\\s?gen|my\\s?gin|maigen)[,\\s.:!?-]*|^(?:hi|hey|hello)[,\\s.:!?-]+",
            RegexOption.IGNORE_CASE
        )
    }
}
