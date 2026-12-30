package com.example.data.local

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

enum class JarvisVoiceMode(val label: String) {
    IDLE("Inactivo"),
    MANUAL("Un turno"),
    LIVE("Modo Live"),
    FREE_HAND("Free Hand")
}

enum class JarvisCorePhase(val label: String) {
    STANDBY("STANDBY"),
    LISTENING("ESCUCHANDO"),
    THINKING("PENSANDO"),
    EXECUTING("EJECUTANDO"),
    SPEAKING("HABLANDO")
}

data class JarvisVoiceState(
    val mode: JarvisVoiceMode = JarvisVoiceMode.IDLE,
    val phase: JarvisCorePhase = JarvisCorePhase.STANDBY,
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val ttsEnabled: Boolean = true,
    val wakeDetected: Boolean = false,
    val partialTranscript: String = "",
    val lastHeardCommand: String = "",
    val lastDeviceActionNote: String? = null,
    val voiceError: String? = null,
    val recognizerAvailable: Boolean = true
) {
    val isLiveActive: Boolean get() = mode == JarvisVoiceMode.LIVE
    val isFreeHandActive: Boolean get() = mode == JarvisVoiceMode.FREE_HAND
    val isContinuousActive: Boolean get() = mode == JarvisVoiceMode.LIVE || mode == JarvisVoiceMode.FREE_HAND
}

/**
 * On-device voice controller replicating both:
 *  - `bankay-voz-asistente.js` Modo Live (continuous loop: listen -> send -> TTS -> resume listening)
 *  - `bankay-os-voice.js` Free Hand (standby listening waiting for wake phrase "Jarvis" / "Hey Jarvis" / "Oye Jarvis")
 *
 * Zero external AI SDKs are used. All utterances are routed strictly to the real
 * BANKAY Core backend (/portada/chat or /bankay-aa/v1/goal) or safe zero-permission Android Intents.
 */
class JarvisVoiceController(
    private val context: Context,
    private val onTranscriptFinal: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val wakeRegex = Regex("^(?:hey|oye|ok|hola)?\\s*jarvis[,.:;!?\\s]*(.*)$", RegexOption.IGNORE_CASE)
    private val containsJarvisRegex = Regex("\\bjarvis\\b", RegexOption.IGNORE_CASE)

    private val _state = MutableStateFlow(
        JarvisVoiceState(
            recognizerAvailable = SpeechRecognizer.isRecognitionAvailable(context)
        )
    )
    val state: StateFlow<JarvisVoiceState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var awaitingBackendReply = false
    private var restartScheduled = false

    private val restartRunnable = Runnable {
        restartScheduled = false
        val s = _state.value
        if (s.isContinuousActive && !awaitingBackendReply && !s.isSpeaking) {
            beginRecognitionCycle()
        }
    }

    init {
        initTts()
    }

    private fun initTts() {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val result = tts?.setLanguage(Locale("es", "ES"))
                    ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _state.update { it.copy(isSpeaking = true, phase = JarvisCorePhase.SPEAKING) }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                _state.update {
                                    it.copy(
                                        isSpeaking = false,
                                        phase = if (it.isContinuousActive) JarvisCorePhase.STANDBY else JarvisCorePhase.STANDBY
                                    )
                                }
                                awaitingBackendReply = false
                                maybeScheduleRestart(450L)
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                _state.update { it.copy(isSpeaking = false, phase = JarvisCorePhase.STANDBY) }
                                awaitingBackendReply = false
                                maybeScheduleRestart(600L)
                            }
                        }
                    })
                }
            }
        }
    }

    fun toggleTts() {
        _state.update { s ->
            val next = !s.ttsEnabled
            if (!next) stopSpeaking()
            s.copy(ttsEnabled = next)
        }
    }

    fun setPhase(phase: JarvisCorePhase) {
        _state.update { it.copy(phase = phase) }
    }

    fun setDeviceActionNote(note: String?) {
        _state.update { it.copy(lastDeviceActionNote = note) }
    }

    fun notifyBackendFinished() {
        awaitingBackendReply = false
        if (!_state.value.isSpeaking) {
            _state.update { it.copy(phase = JarvisCorePhase.STANDBY) }
            maybeScheduleRestart(500L)
        }
    }

    fun speak(text: String, finishCycleAfter: Boolean = true) {
        val clean = text.trim()
        if (!_state.value.ttsEnabled || !ttsReady || clean.isBlank()) {
            if (finishCycleAfter) {
                awaitingBackendReply = false
                _state.update { it.copy(phase = JarvisCorePhase.STANDBY) }
                maybeScheduleRestart(550L)
            }
            return
        }
        cancelRestart()
        stopRecognitionSilently()
        awaitingBackendReply = false
        _state.update { it.copy(isSpeaking = true, phase = JarvisCorePhase.SPEAKING) }
        runCatching {
            tts?.speak(clean.take(650), TextToSpeech.QUEUE_FLUSH, null, "jarvis_${System.currentTimeMillis()}")
        }.onFailure {
            _state.update { it.copy(isSpeaking = false, phase = JarvisCorePhase.STANDBY) }
            if (finishCycleAfter) maybeScheduleRestart(600L)
        }
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
        _state.update { it.copy(isSpeaking = false) }
    }

    /** Single-turn push-to-talk listening. */
    fun startListening() {
        if (!checkRecognizerAvailable()) return
        cancelRestart()
        stopSpeaking()
        awaitingBackendReply = false
        _state.update {
            it.copy(
                mode = JarvisVoiceMode.MANUAL,
                wakeDetected = false,
                voiceError = null,
                partialTranscript = ""
            )
        }
        beginRecognitionCycle()
    }

    /** Continuous Live Mode (mirrors bankay-voz-asistente.js: no wake word needed). */
    fun startLiveMode() {
        if (!checkRecognizerAvailable()) return
        cancelRestart()
        stopSpeaking()
        awaitingBackendReply = false
        _state.update {
            it.copy(
                mode = JarvisVoiceMode.LIVE,
                phase = JarvisCorePhase.LISTENING,
                wakeDetected = false,
                voiceError = null,
                partialTranscript = ""
            )
        }
        beginRecognitionCycle()
    }

    /** Free Hand Standby Mode (mirrors bankay-os-voice.js: waits for wake word "Jarvis"). */
    fun startFreeHandMode() {
        if (!checkRecognizerAvailable()) return
        cancelRestart()
        stopSpeaking()
        awaitingBackendReply = false
        _state.update {
            it.copy(
                mode = JarvisVoiceMode.FREE_HAND,
                phase = JarvisCorePhase.STANDBY,
                wakeDetected = false,
                voiceError = null,
                partialTranscript = ""
            )
        }
        beginRecognitionCycle()
    }

    fun stopAll() {
        cancelRestart()
        awaitingBackendReply = false
        stopSpeaking()
        stopRecognitionSilently()
        _state.update {
            it.copy(
                mode = JarvisVoiceMode.IDLE,
                phase = JarvisCorePhase.STANDBY,
                isListening = false,
                isSpeaking = false,
                wakeDetected = false,
                partialTranscript = ""
            )
        }
    }

    fun stopListening() {
        stopAll()
    }

    fun pauseForBackground() {
        // Never keep a hidden background microphone running when the user leaves the app.
        if (_state.value.isListening || _state.value.isContinuousActive) {
            stopAll()
        }
    }

    fun clearError() {
        _state.update { it.copy(voiceError = null) }
    }

    private fun checkRecognizerAvailable(): Boolean {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.update {
                it.copy(
                    recognizerAvailable = false,
                    mode = JarvisVoiceMode.IDLE,
                    phase = JarvisCorePhase.STANDBY,
                    voiceError = "Este dispositivo no tiene reconocimiento de voz instalado."
                )
            }
            return false
        }
        return true
    }

    private fun beginRecognitionCycle() {
        mainHandler.post {
            runCatching {
                ensureRecognizer()
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                speechRecognizer?.startListening(intent)
            }.onFailure { e ->
                _state.update {
                    it.copy(
                        isListening = false,
                        mode = JarvisVoiceMode.IDLE,
                        phase = JarvisCorePhase.STANDBY,
                        voiceError = e.localizedMessage ?: "No se pudo iniciar el micrófono."
                    )
                }
            }
        }
    }

    private fun ensureRecognizer() {
        if (speechRecognizer != null) return
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.update {
                        it.copy(
                            isListening = true,
                            phase = if (it.mode == JarvisVoiceMode.FREE_HAND && !it.wakeDetected) {
                                JarvisCorePhase.STANDBY
                            } else {
                                JarvisCorePhase.LISTENING
                            },
                            partialTranscript = "",
                            voiceError = null
                        )
                    }
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _state.update { it.copy(isListening = false) }
                }

                override fun onError(error: Int) {
                    val mode = _state.value.mode
                    val isBenign = error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                        error == SpeechRecognizer.ERROR_CLIENT
                    if (isBenign && (mode == JarvisVoiceMode.LIVE || mode == JarvisVoiceMode.FREE_HAND)) {
                        _state.update {
                            it.copy(
                                isListening = false,
                                partialTranscript = "",
                                phase = JarvisCorePhase.STANDBY
                            )
                        }
                        maybeScheduleRestart(650L)
                        return
                    }
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Error de audio del micrófono."
                        SpeechRecognizer.ERROR_NO_MATCH -> "No se reconoció voz clara. Intenta de nuevo."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Sin voz detectada."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permiso de micrófono requerido."
                        SpeechRecognizer.ERROR_NETWORK -> "Sin red para reconocimiento de voz."
                        else -> "Error de voz ($error)."
                    }
                    val fatal = error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ||
                        error == SpeechRecognizer.ERROR_AUDIO ||
                        error == SpeechRecognizer.ERROR_NETWORK ||
                        mode == JarvisVoiceMode.MANUAL
                    _state.update {
                        it.copy(
                            isListening = false,
                            mode = if (fatal) JarvisVoiceMode.IDLE else it.mode,
                            phase = JarvisCorePhase.STANDBY,
                            voiceError = msg
                        )
                    }
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val raw = matches?.firstOrNull()?.trim().orEmpty()
                    val currentMode = _state.value.mode
                    _state.update { it.copy(isListening = false, partialTranscript = "") }

                    if (raw.isEmpty()) {
                        maybeScheduleRestart(500L)
                        return
                    }

                    if (currentMode == JarvisVoiceMode.FREE_HAND) {
                        val hasWake = containsJarvisRegex.containsMatchIn(raw)
                        if (!hasWake) {
                            // Ignore ambient speech without wake phrase in Free Hand standby
                            _state.update { it.copy(phase = JarvisCorePhase.STANDBY, wakeDetected = false) }
                            maybeScheduleRestart(450L)
                            return
                        }
                        val stripped = wakeRegex.find(raw)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                        val command = stripped.ifBlank { "estado" }
                        awaitingBackendReply = true
                        _state.update {
                            it.copy(
                                wakeDetected = true,
                                lastHeardCommand = command,
                                phase = JarvisCorePhase.THINKING
                            )
                        }
                        onTranscriptFinal(command)
                        return
                    }

                    val command = wakeRegex.find(raw)?.groupValues?.getOrNull(1)?.trim().orEmpty().ifBlank { raw }
                    if (currentMode == JarvisVoiceMode.MANUAL) {
                        _state.update {
                            it.copy(
                                mode = JarvisVoiceMode.IDLE,
                                lastHeardCommand = command,
                                phase = JarvisCorePhase.THINKING
                            )
                        }
                    } else {
                        awaitingBackendReply = true
                        _state.update {
                            it.copy(
                                lastHeardCommand = command,
                                phase = JarvisCorePhase.THINKING
                            )
                        }
                    }
                    onTranscriptFinal(command)
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val partial = matches?.firstOrNull().orEmpty()
                    val mode = _state.value.mode
                    val wakeHit = mode == JarvisVoiceMode.FREE_HAND && containsJarvisRegex.containsMatchIn(partial)
                    _state.update {
                        it.copy(
                            partialTranscript = partial,
                            wakeDetected = wakeHit || it.wakeDetected,
                            phase = if (wakeHit) JarvisCorePhase.LISTENING else it.phase
                        )
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
        }
    }

    private fun stopRecognitionSilently() {
        runCatching { speechRecognizer?.cancel() }
    }

    private fun maybeScheduleRestart(delayMs: Long) {
        val s = _state.value
        if (!s.isContinuousActive || awaitingBackendReply || s.isSpeaking || restartScheduled) return
        restartScheduled = true
        mainHandler.postDelayed(restartRunnable, delayMs)
    }

    private fun cancelRestart() {
        if (restartScheduled) {
            mainHandler.removeCallbacks(restartRunnable)
            restartScheduled = false
        }
    }

    fun release() {
        cancelRestart()
        runCatching {
            speechRecognizer?.destroy()
            speechRecognizer = null
        }
        runCatching {
            tts?.stop()
            tts?.shutdown()
            tts = null
        }
    }
}
