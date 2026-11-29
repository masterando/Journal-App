package com.example.domain

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

sealed interface VoiceTranscriptionState {
    data object Idle : VoiceTranscriptionState
    data class Listening(
        val partialTranscript: String = "",
        val rmsDb: Float = 0f
    ) : VoiceTranscriptionState

    data object Processing : VoiceTranscriptionState
    data class Error(val message: String) : VoiceTranscriptionState
}

/**
 * Internal speech-to-text transcription utility wrapping Android's [SpeechRecognizer].
 * All [SpeechRecognizer] lifecycle calls are safely marshaled onto the main looper.
 */
class VoiceNoteTranscriber(context: Context) {

    private val appContext: Context = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow<VoiceTranscriptionState>(VoiceTranscriptionState.Idle)
    val state: StateFlow<VoiceTranscriptionState> = _state.asStateFlow()

    private var recognizer: SpeechRecognizer? = null
    private var activeCallback: ((String) -> Unit)? = null
    private var latestPartial: String = ""
    private var isReleased: Boolean = false

    fun hasRecordAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isSpeechRecognitionAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(appContext)
    }

    fun startListening(onTranscriptFinalized: (String) -> Unit) {
        runOnMainThread {
            if (isReleased) return@runOnMainThread
            if (!hasRecordAudioPermission()) {
                _state.value = VoiceTranscriptionState.Error(
                    "Microphone permission is required to record voice notes."
                )
                return@runOnMainThread
            }
            if (!isSpeechRecognitionAvailable()) {
                _state.value = VoiceTranscriptionState.Error(
                    "On-device speech recognition is unavailable on this device."
                )
                return@runOnMainThread
            }

            destroyRecognizerInternal()
            activeCallback = onTranscriptFinalized
            latestPartial = ""

            val instance = runCatching {
                SpeechRecognizer.createSpeechRecognizer(appContext)
            }.getOrNull()

            if (instance == null) {
                _state.value = VoiceTranscriptionState.Error(
                    "Unable to initialize the speech recognizer."
                )
                return@runOnMainThread
            }

            instance.setRecognitionListener(createListener())
            recognizer = instance

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            }

            _state.value = VoiceTranscriptionState.Listening()
            runCatching {
                instance.startListening(intent)
            }.onFailure {
                destroyRecognizerInternal()
                _state.value = VoiceTranscriptionState.Error(
                    "Could not start microphone capture. Please try again."
                )
            }
        }
    }

    fun stopListening() {
        runOnMainThread {
            if (_state.value is VoiceTranscriptionState.Listening) {
                _state.value = VoiceTranscriptionState.Processing
                runCatching { recognizer?.stopListening() }
            }
        }
    }

    fun cancel() {
        runOnMainThread {
            activeCallback = null
            latestPartial = ""
            runCatching { recognizer?.cancel() }
            destroyRecognizerInternal()
            _state.value = VoiceTranscriptionState.Idle
        }
    }

    fun clearError() {
        if (_state.value is VoiceTranscriptionState.Error) {
            _state.value = VoiceTranscriptionState.Idle
        }
    }

    fun release() {
        isReleased = true
        runOnMainThread {
            activeCallback = null
            latestPartial = ""
            destroyRecognizerInternal()
            _state.value = VoiceTranscriptionState.Idle
        }
    }

    private fun destroyRecognizerInternal() {
        recognizer?.let { rec ->
            runCatching { rec.cancel() }
            runCatching { rec.destroy() }
        }
        recognizer = null
    }

    private fun createListener(): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            if (_state.value !is VoiceTranscriptionState.Listening) {
                _state.value = VoiceTranscriptionState.Listening()
            }
        }

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) {
            val current = _state.value
            if (current is VoiceTranscriptionState.Listening) {
                _state.value = current.copy(rmsDb = rmsdB)
            }
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            if (_state.value is VoiceTranscriptionState.Listening) {
                _state.value = VoiceTranscriptionState.Processing
            }
        }

        override fun onError(error: Int) {
            val fallbackPartial = latestPartial.trim()
            val callback = activeCallback
            activeCallback = null
            latestPartial = ""
            destroyRecognizerInternal()

            if (fallbackPartial.isNotEmpty() &&
                (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
            ) {
                callback?.invoke(formatTranscript(fallbackPartial))
                _state.value = VoiceTranscriptionState.Idle
                return
            }

            if (error == SpeechRecognizer.ERROR_CLIENT) {
                _state.value = VoiceTranscriptionState.Idle
                return
            }

            _state.value = VoiceTranscriptionState.Error(mapErrorCodeToMessage(error))
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val best = matches?.firstOrNull()?.trim().orEmpty().ifBlank { latestPartial.trim() }
            val callback = activeCallback
            activeCallback = null
            latestPartial = ""
            destroyRecognizerInternal()

            if (best.isNotEmpty()) {
                callback?.invoke(formatTranscript(best))
                _state.value = VoiceTranscriptionState.Idle
            } else {
                _state.value = VoiceTranscriptionState.Error(
                    "Didn't catch any speech. Tap Voice Note to try again."
                )
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (partial.isNotEmpty()) {
                latestPartial = partial
                val current = _state.value
                if (current is VoiceTranscriptionState.Listening) {
                    _state.value = current.copy(partialTranscript = partial)
                }
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun runOnMainThread(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    companion object {
        fun formatTranscript(raw: String): String {
            val cleaned = raw.trim().replace(Regex("\\s+"), " ")
            if (cleaned.isEmpty()) return ""
            return cleaned.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
            }
        }

        fun appendTranscriptToNotes(existing: String, transcript: String): String {
            val formatted = formatTranscript(transcript)
            if (formatted.isEmpty()) return existing
            val base = existing.trimEnd()
            if (base.isEmpty()) return formatted
            val separator = if (base.endsWith(".") || base.endsWith("!") || base.endsWith("?") || base.endsWith("\n")) {
                "\n"
            } else {
                ".\n"
            }
            return "$base$separator$formatted"
        }

        private fun mapErrorCodeToMessage(error: Int): String = when (error) {
            SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error. Check if another app is using the mic."
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required to record voice notes."
            SpeechRecognizer.ERROR_NETWORK,
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network unavailable for speech transcription."
            SpeechRecognizer.ERROR_NO_MATCH -> "Couldn't understand speech. Tap Voice Note to try again."
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Please wait a moment."
            SpeechRecognizer.ERROR_SERVER -> "Speech recognition service error. Please try again."
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Speak right after tapping Voice Note."
            else -> "Voice transcription failed. Please try again."
        }
    }
}
