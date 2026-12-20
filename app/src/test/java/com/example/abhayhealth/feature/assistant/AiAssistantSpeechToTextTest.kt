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
class AiAssistantSpeechToTextTest {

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

    private class FakeVoiceInputController(
        val callbacks: VoiceControllerCallbacks
    ) : VoiceInputController {
        var lastStartedTelugu: Boolean? = null
        var startCount = 0
        var stopAndFinalizeCount = 0
        var cancelCount = 0
        var releaseCount = 0

        override fun startCapture(isTelugu: Boolean, preferDirectAudio: Boolean) {
            startCount++
            lastStartedTelugu = isTelugu
            callbacks.onListeningStarted(false)
        }

        override fun stopAndFinalize() {
            stopAndFinalizeCount++
        }

        override fun cancel() {
            cancelCount++
        }

        override fun release() {
            releaseCount++
        }
    }

    private fun createViewModel(
        initialLanguage: String = "English"
    ): Pair<AiAssistantViewModel, () -> FakeVoiceInputController> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = FakeUserPreferencesRepository(initialLanguage)
        var createdController: FakeVoiceInputController? = null
        val viewModel = AiAssistantViewModel(
            context = context,
            userPreferencesRepository = prefs,
            dispatcherProvider = TestDispatcherProvider(),
            voiceControllerFactory = { _, callbacks ->
                FakeVoiceInputController(callbacks).also { createdController = it }
            }
        )
        return viewModel to { requireNotNull(createdController) }
    }

    @Test
    fun quickDictation_streamsPartialAndFinalTranscriptIntoInputPrompt() = runBlocking {
        val (viewModel, getController) = createViewModel("English")

        viewModel.updateInputPrompt("Check my")
        viewModel.toggleQuickMicDictation()

        val controller = getController()
        assertThat(controller.startCount).isEqualTo(1)
        assertThat(controller.lastStartedTelugu).isFalse()
        assertThat(viewModel.isQuickDictating.value).isTrue()

        controller.callbacks.onPartialTranscript("HbA1c")
        assertThat(viewModel.inputPrompt.value).isEqualTo("Check my HbA1c")

        controller.callbacks.onFinalTranscript("HbA1c levels from last week")
        assertThat(viewModel.isQuickDictating.value).isFalse()
        assertThat(viewModel.inputPrompt.value).isEqualTo("Check my HbA1c levels from last week")
        assertThat(viewModel.quickDictationStatusMessage.value).isNull()
    }

    @Test
    fun cancelQuickDictation_restoresDraftPromptAndCancelsRecognizer() = runBlocking {
        val (viewModel, getController) = createViewModel("Telugu")

        viewModel.updateInputPrompt("నా రిపోర్ట్")
        viewModel.toggleQuickMicDictation()

        val controller = getController()
        assertThat(controller.lastStartedTelugu).isTrue()
        controller.callbacks.onPartialTranscript("వివరించండి")
        assertThat(viewModel.inputPrompt.value).isEqualTo("నా రిపోర్ట్ వివరించండి")

        viewModel.cancelQuickMicDictation()

        assertThat(controller.cancelCount).isEqualTo(1)
        assertThat(viewModel.isQuickDictating.value).isFalse()
        assertThat(viewModel.inputPrompt.value).isEqualTo("నా రిపోర్ట్")
    }

    @Test
    fun quickDictation_toggleWhileActiveFinalizesAndSurfacesRecoverableSilence() = runBlocking {
        val (viewModel, getController) = createViewModel("English")

        viewModel.toggleQuickMicDictation()
        val controller = getController()
        assertThat(viewModel.isQuickDictating.value).isTrue()

        viewModel.toggleQuickMicDictation()
        assertThat(controller.stopAndFinalizeCount).isEqualTo(1)

        controller.callbacks.onError("Didn't catch that. Tap the mic and speak again.", true)
        assertThat(viewModel.isQuickDictating.value).isFalse()
        assertThat(viewModel.quickDictationStatusMessage.value)
            .isEqualTo("Didn't catch that. Tap the mic and speak again.")
        assertThat(viewModel.aiError.value).isNull()

        viewModel.clearQuickDictationStatus()
        assertThat(viewModel.quickDictationStatusMessage.value).isNull()
    }

    @Test
    fun amplitudeUpdates_appendToRollingWaveformHistoryAndResetOnFinish() = runBlocking {
        val (viewModel, getController) = createViewModel("English")

        viewModel.toggleQuickMicDictation()
        val controller = getController()

        controller.callbacks.onAmplitudeChanged(0.25f)
        controller.callbacks.onAmplitudeChanged(0.8f)
        controller.callbacks.onAmplitudeChanged(1.4f) // should clamp to 1.0f

        assertThat(viewModel.voiceAmplitude.value).isEqualTo(1.0f)
        assertThat(viewModel.voiceAmplitudeHistory.value).hasSize(28)
        assertThat(viewModel.voiceAmplitudeHistory.value.takeLast(3))
            .containsExactly(0.25f, 0.8f, 1.0f)
            .inOrder()

        controller.callbacks.onFinalTranscript("How is my cholesterol?")
        assertThat(viewModel.voiceAmplitude.value).isEqualTo(0f)
        assertThat(viewModel.voiceAmplitudeHistory.value.all { it == 0f }).isTrue()
    }
}
