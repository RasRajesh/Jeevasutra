package com.example.abhayhealth.feature.assistant

import android.content.Context
import android.content.Intent
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import java.io.File

private const val VOICE_TAG = "AiVoiceController"
private const val FINALIZE_GRACE_TIMEOUT_MS = 1800L

/**
 * Abstraction for voice input capture so [AiAssistantViewModel] can be unit-tested
 * deterministically while using [AiVoiceController] with Android [SpeechRecognizer] in production.
 */
interface VoiceInputController {
    fun startCapture(isTelugu: Boolean, preferDirectAudio: Boolean = false)
    fun stopAndFinalize()
    fun cancel()
    fun release()
}

/**
 * Callbacks emitted by [AiVoiceController] during live Speech-to-Text or direct audio capture.
 */
data class VoiceControllerCallbacks(
    val onListeningStarted: (isDirectAudioMode: Boolean) -> Unit,
    val onPartialTranscript: (String) -> Unit,
    val onAmplitudeChanged: (Float) -> Unit,
    val onFinalTranscript: (String) -> Unit,
    val onRecordedAudioReady: (ByteArray) -> Unit,
    val onError: (String, Boolean) -> Unit
)

/**
 * Dual-mode Android Speech-to-Text & voice capture controller for the AI Assistant:
 * 1. Primary: Android [SpeechRecognizer] API with live partial results (`EXTRA_PARTIAL_RESULTS`),
 *    bilingual language targeting (`en-IN` / `te-IN`), real-time RMS amplitude feedback, and
 *    automatic end-of-speech detection.
 * 2. Automatic Fallback: [MediaRecorder] AAC audio capture when a device lacks an active
 *    [SpeechRecognizer] service, enabling multimodal audio submission to Gemini via Firebase AI Logic.
 */
class AiVoiceController(
    private val context: Context,
    private val callbacks: VoiceControllerCallbacks
) : VoiceInputController {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var mediaRecorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var isRecordingAudio = false
    private var isSpeechActive = false
    private var isAwaitingFinalResult = false
    private var latestPartialText = ""
    private var lastLanguageTag = "en-IN"

    private val amplitudePollRunnable = object : Runnable {
        override fun run() {
            if (!isRecordingAudio) return
            try {
                val maxAmp = mediaRecorder?.maxAmplitude ?: 0
                val normalized = (maxAmp.toFloat() / 16000f).coerceIn(0f, 1f)
                callbacks.onAmplitudeChanged(normalized)
            } catch (_: Exception) {
                callbacks.onAmplitudeChanged(0f)
            }
            mainHandler.postDelayed(this, 60L)
        }
    }

    private val finalizeFallbackRunnable = Runnable {
        if (!isAwaitingFinalResult) return@Runnable
        isAwaitingFinalResult = false
        isSpeechActive = false
        callbacks.onAmplitudeChanged(0f)
        val captured = latestPartialText.trim()
        latestPartialText = ""
        try {
            speechRecognizer?.cancel()
        } catch (_: Exception) {}
        if (captured.isNotEmpty()) {
            callbacks.onFinalTranscript(captured)
        } else {
            callbacks.onError("Didn't catch that. Tap the mic and speak again.", true)
        }
    }

    override fun startCapture(isTelugu: Boolean, preferDirectAudio: Boolean) {
        val langTag = if (isTelugu) "te-IN" else "en-IN"
        lastLanguageTag = langTag

        mainHandler.post {
            stopInternal(deliverAudio = false)
            latestPartialText = ""
            isAwaitingFinalResult = false

            val canUseSpeechRecognizer = !preferDirectAudio && isRecognitionAvailable(context)

            if (canUseSpeechRecognizer) {
                startSpeechRecognizer(langTag)
            } else {
                startDirectAudioRecording()
            }
        }
    }

    override fun stopAndFinalize() {
        mainHandler.post {
            when {
                isRecordingAudio -> stopInternal(deliverAudio = true)
                isSpeechActive -> {
                    val captured = latestPartialText.trim()
                    isAwaitingFinalResult = true
                    mainHandler.removeCallbacks(finalizeFallbackRunnable)
                    mainHandler.postDelayed(finalizeFallbackRunnable, FINALIZE_GRACE_TIMEOUT_MS)
                    try {
                        speechRecognizer?.stopListening()
                    } catch (_: Exception) {
                        mainHandler.removeCallbacks(finalizeFallbackRunnable)
                        isAwaitingFinalResult = false
                        stopInternal(deliverAudio = false)
                        if (captured.isNotEmpty()) {
                            callbacks.onFinalTranscript(captured)
                        } else {
                            callbacks.onError("Didn't catch that. Tap the mic and speak again.", true)
                        }
                    }
                }
            }
        }
    }

    override fun cancel() {
        mainHandler.post {
            stopInternal(deliverAudio = false)
        }
    }

    override fun release() {
        mainHandler.post {
            stopInternal(deliverAudio = false)
            try {
                speechRecognizer?.destroy()
            } catch (_: Exception) {}
            speechRecognizer = null
        }
    }

    private fun startSpeechRecognizer(langTag: String) {
        try {
            if (speechRecognizer == null) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
            }
            val recognizer = speechRecognizer ?: run {
                startDirectAudioRecording()
                return
            }

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isSpeechActive = true
                    callbacks.onListeningStarted(false)
                }

                override fun onBeginningOfSpeech() {
                    isSpeechActive = true
                }

                override fun onRmsChanged(rmsdB: Float) {
                    // Android SpeechRecognizer rmsdB typically ranges from -2f to 10f
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    callbacks.onAmplitudeChanged(normalized)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    isSpeechActive = false
                    callbacks.onAmplitudeChanged(0f)
                }

                override fun onError(error: Int) {
                    mainHandler.removeCallbacks(finalizeFallbackRunnable)
                    isAwaitingFinalResult = false
                    isSpeechActive = false
                    callbacks.onAmplitudeChanged(0f)
                    val partial = latestPartialText.trim()
                    if (partial.isNotEmpty() && (error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT || error == SpeechRecognizer.ERROR_NO_MATCH)) {
                        latestPartialText = ""
                        callbacks.onFinalTranscript(partial)
                        return
                    }

                    // Fall back seamlessly to direct audio recording if recognition service is unavailable
                    if (
                        error == SpeechRecognizer.ERROR_CLIENT ||
                        error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                        error == SpeechRecognizer.ERROR_NETWORK ||
                        error == SpeechRecognizer.ERROR_SERVER ||
                        error == 11 /* ERROR_LANGUAGE_NOT_SUPPORTED */ ||
                        error == 12 /* ERROR_LANGUAGE_UNAVAILABLE */
                    ) {
                        Log.w(VOICE_TAG, "SpeechRecognizer error=$error; switching to direct audio capture for Gemini")
                        startDirectAudioRecording()
                        return
                    }

                    val recoverableSilence = error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio capture error. Please try speaking again."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for voice input."
                        SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap the mic and speak again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Tap the mic when you're ready."
                        else -> "Voice recognition unavailable (code $error). Please try again."
                    }
                    callbacks.onError(message, recoverableSilence)
                }

                override fun onResults(results: Bundle?) {
                    mainHandler.removeCallbacks(finalizeFallbackRunnable)
                    isAwaitingFinalResult = false
                    isSpeechActive = false
                    callbacks.onAmplitudeChanged(0f)
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spoken = matches?.firstOrNull()?.trim().orEmpty().ifBlank { latestPartialText.trim() }
                    latestPartialText = ""
                    if (spoken.isNotBlank()) {
                        callbacks.onFinalTranscript(spoken)
                    } else {
                        callbacks.onError("Didn't catch that. Tap the mic and speak again.", true)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        latestPartialText = partial
                        callbacks.onPartialTranscript(partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
            }
            isSpeechActive = true
            callbacks.onListeningStarted(false)
            recognizer.startListening(intent)
        } catch (e: Exception) {
            Log.e(VOICE_TAG, "Failed to start SpeechRecognizer, falling back to MediaRecorder", e)
            isSpeechActive = false
            startDirectAudioRecording()
        }
    }

    private fun startDirectAudioRecording() {
        try {
            val outFile = File(context.cacheDir, "jeevasutra_voice_${System.currentTimeMillis()}.m4a")
            recordingFile = outFile

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(64_000)
                setAudioSamplingRate(16_000)
                setMaxDuration(60_000)
                setOutputFile(outFile.absolutePath)
                setOnInfoListener { _, what, _ ->
                    if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                        stopAndFinalize()
                    }
                }
                prepare()
                start()
            }

            mediaRecorder = recorder
            isRecordingAudio = true
            callbacks.onListeningStarted(true)
            mainHandler.post(amplitudePollRunnable)
        } catch (e: Exception) {
            Log.e(VOICE_TAG, "Failed to start direct audio recording", e)
            isRecordingAudio = false
            cleanupRecordingFile()
            callbacks.onError(
                e.localizedMessage ?: "Unable to access the microphone. Check permissions and try again.",
                false
            )
        }
    }

    private fun stopInternal(deliverAudio: Boolean) {
        mainHandler.removeCallbacks(amplitudePollRunnable)
        mainHandler.removeCallbacks(finalizeFallbackRunnable)
        isAwaitingFinalResult = false
        latestPartialText = ""
        callbacks.onAmplitudeChanged(0f)

        if (isSpeechActive) {
            isSpeechActive = false
            try {
                speechRecognizer?.cancel()
            } catch (_: Exception) {}
        }

        if (isRecordingAudio) {
            isRecordingAudio = false
            val recorder = mediaRecorder
            mediaRecorder = null
            var stoppedCleanly = false
            try {
                recorder?.stop()
                stoppedCleanly = true
            } catch (e: Exception) {
                Log.w(VOICE_TAG, "MediaRecorder stop threw (recording may have been too short)", e)
            } finally {
                try {
                    recorder?.reset()
                    recorder?.release()
                } catch (_: Exception) {}
            }

            val file = recordingFile
            recordingFile = null
            if (deliverAudio && stoppedCleanly && file != null && file.exists() && file.length() > 512L) {
                val bytes = runCatching { file.readBytes() }.getOrNull()
                runCatching { file.delete() }
                if (bytes != null && bytes.isNotEmpty()) {
                    callbacks.onRecordedAudioReady(bytes)
                } else {
                    callbacks.onError("Recorded audio was empty. Tap the mic and try again.", true)
                }
            } else {
                runCatching { file?.delete() }
                if (deliverAudio) {
                    callbacks.onError("Voice clip was too short. Hold or speak for at least a second.", true)
                }
            }
        }
    }

    private fun cleanupRecordingFile() {
        runCatching { recordingFile?.delete() }
        recordingFile = null
    }

    companion object {
        fun isRecognitionAvailable(context: Context): Boolean {
            return runCatching {
                SpeechRecognizer.isRecognitionAvailable(context)
            }.getOrDefault(false)
        }
    }
}
