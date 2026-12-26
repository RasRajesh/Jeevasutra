package com.example.abhayhealth.feature.assistant

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.abhayhealth.core.common.TestDispatcherProvider
import com.example.abhayhealth.domain.repository.UserPreferencesRepository
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [35])
class AiAssistantTextToSpeechTest {

    private class FakeUserPreferencesRepository(initialLanguage: String = "English") : UserPreferencesRepository {
        private val langFlow = MutableStateFlow(initialLanguage)
        override val isOnboardingCompleted: Flow<Boolean> = MutableStateFlow(true)
        override suspend fun setOnboardingCompleted(completed: Boolean) {}
        override val patientName: Flow<String?> = MutableStateFlow("Test Patient")
        override suspend fun setPatientName(name: String) {}
        override val isAiSummaryEnabled: Flow<Boolean> = MutableStateFlow(true)
        override suspend fun setAiSummaryEnabled(enabled: Boolean) {}
        override val appLanguage: Flow<String> = langFlow
        override suspend fun setAppLanguage(language: String) {
            langFlow.value = language
        }
        override val isMedRemindersEnabled: Flow<Boolean> = MutableStateFlow(true)
        override suspend fun setMedRemindersEnabled(enabled: Boolean) {}
        override val optionalBackupGmail: Flow<String?> = MutableStateFlow(null)
        override suspend fun setOptionalBackupGmail(email: String) {}
        override val isAiDataConsentGranted: Flow<Boolean> = MutableStateFlow(true)
        override suspend fun setAiDataConsentGranted(granted: Boolean) {}
    }

    private data class SpokenCall(
        val groupId: String,
        val text: String,
        val isTelugu: Boolean
    )

    private class FakeTextToSpeechEngine(
        val callbacks: TextToSpeechCallbacks
    ) : TextToSpeechEngine {
        var initialized = false
        var stopCount = 0
        var shutdownCount = 0
        val spokenCalls = mutableListOf<SpokenCall>()

        override fun initialize() {
            initialized = true
            callbacks.onAvailabilityChanged(true)
        }

        override fun speak(utteranceGroupId: String, text: String, isTelugu: Boolean) {
            spokenCalls.add(SpokenCall(utteranceGroupId, text, isTelugu))
            callbacks.onSpeechStarted(utteranceGroupId)
        }

        override fun stop() {
            stopCount++
        }

        override fun shutdown() {
            shutdownCount++
        }
    }

    private fun createViewModel(
        initialLanguage: String = "English"
    ): Pair<AiAssistantViewModel, FakeTextToSpeechEngine> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = FakeUserPreferencesRepository(initialLanguage)
        lateinit var fakeTts: FakeTextToSpeechEngine
        val viewModel = AiAssistantViewModel(
            context = context,
            userPreferencesRepository = prefs,
            dispatcherProvider = TestDispatcherProvider(),
            ttsEngineFactory = { _, callbacks ->
                FakeTextToSpeechEngine(callbacks).also { fakeTts = it }
            }
        )
        return viewModel to fakeTts
    }

    @Test
    fun voiceReplyReady_speaksAloudAfterInlineVoiceInputAndStopsWhenMuted() = runBlocking {
        val (viewModel, fakeTts) = createViewModel("English")

        assertThat(fakeTts.initialized).isTrue()
        assertThat(viewModel.ttsAvailable.value).isTrue()
        assertThat(viewModel.autoSpeakVoiceReplies.value).isTrue()

        viewModel.handleVoiceReplyReady(
            messageId = "msg_1",
            finalReply = "Your fasting glucose is 95 mg/dL, which is within the normal range.",
            isTelugu = false,
            fromVoiceChat = false,
            speakResponseAloud = true
        )

        assertThat(fakeTts.spokenCalls).hasSize(1)
        assertThat(fakeTts.spokenCalls.first()).isEqualTo(
            SpokenCall(
                groupId = "msg_1",
                text = "Your fasting glucose is 95 mg/dL, which is within the normal range.",
                isTelugu = false
            )
        )
        assertThat(viewModel.isSpeaking.value).isTrue()
        assertThat(viewModel.currentlySpeakingId.value).isEqualTo("msg_1")

        // Muting voice replies immediately stops active TTS playback and blocks subsequent auto-speak
        viewModel.toggleAutoSpeakVoiceReplies()
        assertThat(viewModel.autoSpeakVoiceReplies.value).isFalse()
        assertThat(viewModel.isSpeaking.value).isFalse()
        assertThat(fakeTts.stopCount).isAtLeast(1)

        viewModel.handleVoiceReplyReady(
            messageId = "msg_2",
            finalReply = "This should not auto-speak while muted.",
            isTelugu = false,
            fromVoiceChat = false,
            speakResponseAloud = true
        )
        assertThat(fakeTts.spokenCalls).hasSize(1)
    }

    @Test
    fun speechFinished_resetsSpeakingStateAndHandlesTeluguVoiceReply() = runBlocking {
        val (viewModel, fakeTts) = createViewModel("Telugu")

        viewModel.handleVoiceReplyReady(
            messageId = "msg_te",
            finalReply = "మీ రక్తపోటు సాధారణ పరిధిలో ఉంది.",
            isTelugu = true,
            fromVoiceChat = false,
            speakResponseAloud = true
        )

        assertThat(fakeTts.spokenCalls.last().isTelugu).isTrue()
        assertThat(viewModel.isSpeaking.value).isTrue()

        fakeTts.callbacks.onSpeechFinished("msg_te")
        assertThat(viewModel.isSpeaking.value).isFalse()
        assertThat(viewModel.currentlySpeakingId.value).isNull()
    }

    @Test
    fun sanitizeAndChunkForTts_stripsMarkdownAndSplitsLongTextAtSentenceBoundaries() {
        val cleaned = AiTextToSpeechEngine.sanitizeForSpeech(
            "### **Lab Summary** ✦\n- Glucose: `95 mg/dL`\nSee [Guidelines](https://example.com) for details."
        )
        assertThat(cleaned).doesNotContain("**")
        assertThat(cleaned).doesNotContain("###")
        assertThat(cleaned).doesNotContain("`")
        assertThat(cleaned).doesNotContain("✦")
        assertThat(cleaned).contains("Lab Summary")
        assertThat(cleaned).contains("Glucose: 95 mg/dL")
        assertThat(cleaned).contains("See Guidelines for details.")

        val longResponse = List(20) { i ->
            "Sentence number $i explains your biomarker trend clearly."
        }.joinToString(" ")
        val chunks = AiTextToSpeechEngine.chunkForTts(longResponse, maxChunkLength = 200)
        assertThat(chunks.size).isGreaterThan(3)
        chunks.forEach { chunk ->
            assertThat(chunk.length).isAtMost(200)
        }
    }
}
