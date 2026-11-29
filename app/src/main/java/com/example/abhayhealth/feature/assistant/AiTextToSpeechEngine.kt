package com.example.abhayhealth.feature.assistant

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

private const val TTS_TAG = "AiTextToSpeechEngine"
private const val DEFAULT_TTS_MAX_CHUNK_LENGTH = 3400

/**
 * Abstraction over Android [TextToSpeech] so [AiAssistantViewModel] can be cleanly tested
 * while delegating real speech synthesis to [AiTextToSpeechEngine] on device.
 */
interface TextToSpeechEngine {
    fun initialize()
    fun speak(utteranceGroupId: String, text: String, isTelugu: Boolean)
    fun stop()
    fun shutdown()
}

data class TextToSpeechCallbacks(
    val onAvailabilityChanged: (Boolean) -> Unit,
    val onSpeechStarted: (utteranceGroupId: String) -> Unit,
    val onSpeechFinished: (utteranceGroupId: String) -> Unit,
    val onSpeechError: (utteranceGroupId: String) -> Unit
)

/**
 * Production wrapper around Android's [TextToSpeech] engine supporting:
 * - Bilingual English (`en-IN` / `en-US`) and Telugu (`te-IN` / `te`) voice selection
 * - Assistant-grade [AudioAttributes] (`USAGE_ASSISTANT`, `CONTENT_TYPE_SPEECH`)
 * - Markdown/emoji sanitization for natural spoken clinical explanations
 * - Sentence-boundary chunking under Android's max utterance limit with accurate multi-chunk
 *   completion tracking
 */
class AiTextToSpeechEngine(
    private val context: Context,
    private val callbacks: TextToSpeechCallbacks
) : TextToSpeechEngine {

    private data class PendingSpeechRequest(
        val groupId: String,
        val text: String,
        val isTelugu: Boolean
    )

    private var tts: TextToSpeech? = null
    private var isReady: Boolean = false
    private var isInitializing: Boolean = false
    private var pendingRequest: PendingSpeechRequest? = null
    private var activeGroupId: String? = null
    private var activeFinalUtteranceId: String? = null

    override fun initialize() {
        if (isReady || isInitializing) return
        isInitializing = true
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                isInitializing = false
                if (status == TextToSpeech.SUCCESS) {
                    isReady = true
                    configureTtsInstance(tts)
                    callbacks.onAvailabilityChanged(true)
                    val queued = pendingRequest
                    pendingRequest = null
                    if (queued != null) {
                        speak(queued.groupId, queued.text, queued.isTelugu)
                    }
                } else {
                    Log.w(TTS_TAG, "TextToSpeech init failed with status=$status")
                    isReady = false
                    callbacks.onAvailabilityChanged(false)
                    val failed = pendingRequest
                    pendingRequest = null
                    if (failed != null) {
                        callbacks.onSpeechError(failed.groupId)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TTS_TAG, "Failed to create TextToSpeech engine", e)
            isInitializing = false
            isReady = false
            callbacks.onAvailabilityChanged(false)
        }
    }

    private fun configureTtsInstance(engine: TextToSpeech?) {
        engine ?: return
        try {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            engine.setAudioAttributes(audioAttributes)
            engine.setSpeechRate(0.98f)
            engine.setPitch(1.0f)
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    val groupId = activeGroupId ?: return
                    callbacks.onSpeechStarted(groupId)
                }

                override fun onDone(utteranceId: String?) {
                    val finalId = activeFinalUtteranceId
                    val groupId = activeGroupId
                    if (utteranceId != null && utteranceId == finalId && groupId != null) {
                        activeFinalUtteranceId = null
                        activeGroupId = null
                        callbacks.onSpeechFinished(groupId)
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    val groupId = activeGroupId
                    activeFinalUtteranceId = null
                    activeGroupId = null
                    if (groupId != null) {
                        callbacks.onSpeechError(groupId)
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    Log.w(TTS_TAG, "TTS utterance error code=$errorCode id=$utteranceId")
                    val groupId = activeGroupId
                    activeFinalUtteranceId = null
                    activeGroupId = null
                    if (groupId != null) {
                        callbacks.onSpeechError(groupId)
                    }
                }
            })
        } catch (e: Exception) {
            Log.w(TTS_TAG, "Non-fatal error configuring TextToSpeech instance", e)
        }
    }

    override fun speak(utteranceGroupId: String, text: String, isTelugu: Boolean) {
        val cleanText = sanitizeForSpeech(text)
        if (cleanText.isBlank()) {
            callbacks.onSpeechFinished(utteranceGroupId)
            return
        }

        if (!isReady || tts == null) {
            pendingRequest = PendingSpeechRequest(utteranceGroupId, cleanText, isTelugu)
            initialize()
            return
        }

        val engine = tts ?: run {
            callbacks.onSpeechError(utteranceGroupId)
            return
        }

        try {
            selectBestLocale(engine, isTelugu)
            val maxLen = runCatching { TextToSpeech.getMaxSpeechInputLength() }
                .getOrDefault(DEFAULT_TTS_MAX_CHUNK_LENGTH)
                .coerceIn(1000, DEFAULT_TTS_MAX_CHUNK_LENGTH)
            val chunks = chunkForTts(cleanText, maxLen)
            if (chunks.isEmpty()) {
                callbacks.onSpeechFinished(utteranceGroupId)
                return
            }

            activeGroupId = utteranceGroupId
            activeFinalUtteranceId = "${utteranceGroupId}_${chunks.lastIndex}"

            chunks.forEachIndexed { index, chunk ->
                val queueMode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                val utteranceId = "${utteranceGroupId}_$index"
                val result = engine.speak(chunk, queueMode, null, utteranceId)
                if (result == TextToSpeech.ERROR) {
                    Log.w(TTS_TAG, "TextToSpeech.speak returned ERROR for $utteranceId")
                    activeGroupId = null
                    activeFinalUtteranceId = null
                    callbacks.onSpeechError(utteranceGroupId)
                    return
                }
            }
        } catch (e: Exception) {
            Log.e(TTS_TAG, "Exception during TextToSpeech.speak", e)
            activeGroupId = null
            activeFinalUtteranceId = null
            callbacks.onSpeechError(utteranceGroupId)
        }
    }

    private fun selectBestLocale(engine: TextToSpeech, isTelugu: Boolean) {
        val candidates = if (isTelugu) {
            listOf(
                Locale.forLanguageTag("te-IN"),
                Locale.forLanguageTag("te"),
                Locale.forLanguageTag("en-IN"),
                Locale.US
            )
        } else {
            listOf(
                Locale.forLanguageTag("en-IN"),
                Locale.US,
                Locale.ENGLISH
            )
        }
        for (locale in candidates) {
            val result = engine.setLanguage(locale)
            if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                return
            }
        }
    }

    override fun stop() {
        pendingRequest = null
        activeGroupId = null
        activeFinalUtteranceId = null
        try {
            tts?.stop()
        } catch (_: Exception) {}
    }

    override fun shutdown() {
        stop()
        isReady = false
        isInitializing = false
        try {
            tts?.shutdown()
        } catch (_: Exception) {}
        tts = null
    }

    companion object {
        private val MARKDOWN_LINK_REGEX = Regex("\\[([^\\]]+)]\\([^)]+\\)")
        private val HEADER_PREFIX_REGEX = Regex("(?m)^\\s*#{1,6}\\s*")
        private val BULLET_PREFIX_REGEX = Regex("(?m)^\\s*[-*•]+\\s+")
        private val MULTI_SPACE_REGEX = Regex("[ \\t]{2,}")
        private val MULTI_NEWLINE_REGEX = Regex("\\n{2,}")

        /**
         * Cleans Markdown formatting and decorative symbols so the TTS engine speaks responses
         * naturally without reading syntax characters aloud.
         */
        fun sanitizeForSpeech(rawText: String): String {
            return rawText
                .replace(MARKDOWN_LINK_REGEX, "$1")
                .replace(HEADER_PREFIX_REGEX, "")
                .replace(BULLET_PREFIX_REGEX, "")
                .replace("**", "")
                .replace("__", "")
                .replace("*", "")
                .replace("`", "")
                .replace("✦", "")
                .replace("🎤", "")
                .replace(MULTI_NEWLINE_REGEX, ". ")
                .replace("\n", ". ")
                .replace("..", ".")
                .replace(MULTI_SPACE_REGEX, " ")
                .trim()
        }

        /**
         * Splits long responses cleanly along sentence boundaries so Android's [TextToSpeech]
         * never truncates lengthy clinical summaries or answers.
         */
        fun chunkForTts(text: String, maxChunkLength: Int = DEFAULT_TTS_MAX_CHUNK_LENGTH): List<String> {
            val clean = text.trim()
            if (clean.isEmpty()) return emptyList()
            if (clean.length <= maxChunkLength) return listOf(clean)

            val chunks = mutableListOf<String>()
            var remaining = clean
            while (remaining.length > maxChunkLength) {
                val window = remaining.substring(0, maxChunkLength)
                val splitAt = maxOf(
                    window.lastIndexOf(". "),
                    window.lastIndexOf("? "),
                    window.lastIndexOf("! "),
                    window.lastIndexOf("। ")
                ).let { boundary ->
                    if (boundary > maxChunkLength / 3) boundary + 1
                    else window.lastIndexOf(' ').takeIf { it > maxChunkLength / 3 } ?: maxChunkLength
                }
                val part = remaining.substring(0, splitAt).trim()
                if (part.isNotEmpty()) chunks.add(part)
                remaining = remaining.substring(splitAt).trim()
            }
            if (remaining.isNotEmpty()) {
                chunks.add(remaining)
            }
            return chunks
        }
    }
}
