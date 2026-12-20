package com.example.abhayhealth.feature.assistant

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.abhayhealth.R

/**
 * Pure AI Voice Health Assistant Screen.
 * Dedicated 100% Voice-First Experience gated behind explicit personal health data permission:
 * - Clearly pops up a checkbox permission dialog before sharing any personal data or chatting with AI Assist.
 * - Real-time Voice Waveform Visualizer & 1-Tap Mic Orb.
 * - Live Voice Transcript & Spoken Clinical AI Replies.
 * - Bilingual Language Switcher (English / Telugu).
 * - Clinical Context Report Scope Selector.
 * - 1-Tap Spoken Starter Prompts.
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
    val aiDataConsentGranted by viewModel.aiDataConsentGranted.collectAsState()
    val aiConsentLoaded by viewModel.aiConsentLoaded.collectAsState()
    val showAiConsentDialog by viewModel.showAiConsentDialog.collectAsState()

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
        if (!viewModel.aiDataConsentGranted.value) {
            viewModel.requestAiConsentDialog()
            return
        }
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

    LaunchedEffect(aiConsentLoaded, aiDataConsentGranted) {
        if (!aiConsentLoaded) return@LaunchedEffect
        if (!aiDataConsentGranted) {
            viewModel.requestAiConsentDialog()
        } else if (!isVoiceChatOpen) {
            requestMicAndRunVoiceChat()
        }
    }

    val isTelugu = selectedLanguage == "Telugu"

    if (showAiConsentDialog) {
        AiPersonalDataConsentDialog(
            isTelugu = isTelugu,
            onAllow = {
                viewModel.grantAiDataConsent()
                requestMicAndRunVoiceChat()
            },
            onDecline = {
                viewModel.dismissAiConsentDialog()
            }
        )
    }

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
            if (!aiDataConsentGranted) {
                viewModel.requestAiConsentDialog()
            } else if (_hasAudioPermission(context)) {
                viewModel.toggleVoiceMic()
            } else {
                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        onToggleAutoListen = { viewModel.toggleAutoListen() },
        onStopSpeaking = { viewModel.stopSpeaking() },
        onStarterPromptClick = { prompt ->
            if (!aiDataConsentGranted) {
                viewModel.requestAiConsentDialog()
            } else {
                viewModel.sendVoiceStarterPrompt(prompt)
            }
        },
        onDismiss = null,
        hasDataConsent = aiDataConsentGranted,
        onRequestDataConsent = { viewModel.requestAiConsentDialog() },
        onRevokeDataConsent = { viewModel.revokeAiDataConsent() },
        modifier = modifier
    )
}

@Composable
private fun AiPersonalDataConsentDialog(
    isTelugu: Boolean,
    onAllow: () -> Unit,
    onDecline: () -> Unit
) {
    var consentChecked by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDecline,
        icon = {
            Icon(
                imageVector = Icons.Default.HealthAndSafety,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = if (isTelugu) {
                    "AI సహాయకుడికి వ్యక్తిగత డేటా అనుమతి"
                } else {
                    "AI Assist Personal Data Permission"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isTelugu) {
                        "మీ ప్రశ్నలకు ఖచ్చితమైన ఆరోగ్య సమాధానాలు ఇవ్వడానికి AI సహాయకుడు కింది వ్యక్తిగత ఆరోగ్య వివరాలను ఉపయోగిస్తుంది:"
                    } else {
                        "To give accurate, personalized guidance, JeevaSutra AI Assist accesses and sends only the following health data when you chat:"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ConsentDataItemRow(
                            icon = Icons.Default.Person,
                            title = if (isTelugu) "వ్యక్తిగత ప్రొఫైల్" else "Patient Profile",
                            detail = if (isTelugu) "పేరు, వయస్సు, రక్త గ్రూప్, ఆరోగ్య పరిస్థితులు & అలెర్జీలు" else "Name, DOB, blood group, known conditions & allergies"
                        )
                        ConsentDataItemRow(
                            icon = Icons.Default.MonitorHeart,
                            title = if (isTelugu) "వైటల్ రీడింగ్‌లు" else "Vital Readings",
                            detail = if (isTelugu) "రక్తపోటు (BP), గుండె స్పందన, SpO₂, గ్లూకోజ్ & బరువు" else "Blood Pressure, Heart Rate, SpO₂, Blood Glucose & Weight"
                        )
                        ConsentDataItemRow(
                            icon = Icons.Default.Science,
                            title = if (isTelugu) "ల్యాబ్ రిపోర్టులు & బయోమార్కర్లు" else "Lab Reports & Biomarkers",
                            detail = if (isTelugu) "మీరు అప్‌లోడ్ చేసిన ల్యాబ్ ఫలితాలు & వైద్య నివేదికలు" else "Extracted lab test results & uploaded report excerpts"
                        )
                        ConsentDataItemRow(
                            icon = Icons.Default.Medication,
                            title = if (isTelugu) "మందుల వివరాలు" else "Active Medications",
                            detail = if (isTelugu) "ప్రిస్క్రిప్షన్ మందులు, డోసేజ్ & షెడ్యూల్" else "Current prescriptions, dosages & daily intake slots"
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isTelugu) {
                            "TLS + App Check ఎన్‌క్రిప్షన్ • ప్రకటనలకు ఎప్పుడూ ఉపయోగించబడదు • ఎప్పుడైనా రద్దు చేసుకోవచ్చు"
                        } else {
                            "Encrypted via TLS & App Check • Never sold or used for ads • Revoke anytime in Privacy or Me"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (consentChecked) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    border = BorderStroke(
                        width = if (consentChecked) 1.5.dp else 1.dp,
                        color = if (consentChecked) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { consentChecked = !consentChecked }
                        .testTag("ai_consent_checkbox_row")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Checkbox(
                            checked = consentChecked,
                            onCheckedChange = { consentChecked = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = MaterialTheme.colorScheme.primary,
                                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("ai_consent_checkbox")
                        )
                        Text(
                            text = if (isTelugu) {
                                "నా వ్యక్తిగత ఆరోగ్య సమాచారాన్ని పంచుకోవడానికి మరియు AI సహాయకుడితో చాట్ చేయడానికి నేను అనుమతిస్తున్నాను."
                            } else {
                                "I give permission to share my personal health information above so I can chat with AI Assist."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onAllow,
                enabled = consentChecked,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("ai_consent_allow_btn")
            ) {
                Text(
                    text = if (isTelugu) "అనుమతించి చాట్ చేయండి" else "Allow & Chat with AI",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDecline,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("ai_consent_decline_btn")
            ) {
                Text(if (isTelugu) "ఇప్పుడు కాదు" else "Not Now")
            }
        }
    )
}

@Composable
private fun ConsentDataItemRow(
    icon: ImageVector,
    title: String,
    detail: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 16.sp
            )
        }
    }
}

private fun _hasAudioPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED
}
