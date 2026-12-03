package com.example.abhayhealth.feature.assistant

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.example.abhayhealth.R

/**
 * Pure AI Voice Health Assistant Screen.
 * Dedicated 100% Voice-First Experience:
 * - Real-time Voice Waveform Visualizer & 1-Tap Mic Orb.
 * - Live Voice Transcript & Spoken Clinical AI Replies.
 * - Bilingual Language Switcher (English / Telugu).
 * - Clinical Context Report Scope Selector.
 * - 1-Tap Spoken Starter Prompts.
 * (No text typing boxes or keyboard input bars).
 */
@Composable
fun AiAssistantScreen(
    viewModel: AiAssistantViewModel,
    modifier: Modifier = Modifier
) {
    val selectedLanguage by viewModel.selectedLanguage.collectAsState()
    val selectedReport by viewModel.selectedReport.collectAsState()
    val availableReports by viewModel.availableReports.collectAsState()
    val isVoiceChatOpen by viewModel.isVoiceChatOpen.collectAsState()
    val voiceChatState by viewModel.voiceChatState.collectAsState()
    val voiceTranscript by viewModel.voiceTranscript.collectAsState()
    val voiceReplyPreview by viewModel.voiceReplyPreview.collectAsState()
    val voiceAmplitude by viewModel.voiceAmplitude.collectAsState()
    val voiceAmplitudeHistory by viewModel.voiceAmplitudeHistory.collectAsState()
    val autoListenEnabled by viewModel.autoListenEnabled.collectAsState()
    val voiceErrorMessage by viewModel.voiceErrorMessage.collectAsState()

    val context = LocalContext.current
    val micPermissionDeniedText = stringResource(id = R.string.ai_voice_permission_required)

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.openVoiceChat()
        } else {
            Toast.makeText(context, micPermissionDeniedText, Toast.LENGTH_LONG).show()
        }
    }

    fun requestMicAndRunVoiceChat() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            viewModel.openVoiceChat()
        } else {
            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopSpeaking()
        }
    }

    LaunchedEffect(Unit) {
        if (!isVoiceChatOpen) {
            requestMicAndRunVoiceChat()
        }
    }

    val isTelugu = selectedLanguage == "Telugu"

    AiVoiceChatContent(
        voiceState = voiceChatState,
        transcript = voiceTranscript,
        replyPreview = voiceReplyPreview,
        amplitude = voiceAmplitude,
        amplitudeHistory = voiceAmplitudeHistory,
        autoListenEnabled = autoListenEnabled,
        errorMessage = voiceErrorMessage,
        selectedLanguage = selectedLanguage,
        selectedReport = selectedReport,
        availableReports = availableReports,
        onSelectReport = { viewModel.selectReport(it) },
        onToggleLanguage = {
            val nextLang = if (isTelugu) "English" else "Telugu"
            viewModel.switchVoiceLanguage(nextLang)
        },
        onToggleMic = {
            if (_hasAudioPermission(context)) {
                viewModel.toggleVoiceMic()
            } else {
                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        onToggleAutoListen = { viewModel.toggleAutoListen() },
        onStopSpeaking = { viewModel.stopSpeaking() },
        onStarterPromptClick = { prompt -> viewModel.sendVoiceStarterPrompt(prompt) },
        onDismiss = null,
        modifier = modifier
    )
}

private fun _hasAudioPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED
}
