package com.example.abhayhealth.feature.assistant

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.abhayhealth.R

@Composable
fun AiVoiceChatDialog(
    voiceState: VoiceChatState,
    transcript: String,
    replyPreview: String,
    amplitude: Float,
    amplitudeHistory: List<Float> = emptyList(),
    autoListenEnabled: Boolean,
    errorMessage: String?,
    selectedLanguage: String,
    selectedReport: ReportOption,
    availableReports: List<ReportOption>,
    onSelectReport: (ReportOption) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleAutoListen: () -> Unit,
    onStopSpeaking: () -> Unit,
    onStarterPromptClick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onDismiss)
        AiVoiceChatContent(
            voiceState = voiceState,
            transcript = transcript,
            replyPreview = replyPreview,
            amplitude = amplitude,
            amplitudeHistory = amplitudeHistory,
            autoListenEnabled = autoListenEnabled,
            errorMessage = errorMessage,
            selectedLanguage = selectedLanguage,
            selectedReport = selectedReport,
            availableReports = availableReports,
            onSelectReport = onSelectReport,
            onToggleLanguage = onToggleLanguage,
            onToggleMic = onToggleMic,
            onToggleAutoListen = onToggleAutoListen,
            onStopSpeaking = onStopSpeaking,
            onStarterPromptClick = onStarterPromptClick,
            onDismiss = onDismiss
        )
    }
}

@Composable
fun AiVoiceChatContent(
    voiceState: VoiceChatState,
    transcript: String,
    replyPreview: String,
    amplitude: Float,
    amplitudeHistory: List<Float> = emptyList(),
    autoListenEnabled: Boolean,
    errorMessage: String?,
    selectedLanguage: String,
    selectedReport: ReportOption,
    availableReports: List<ReportOption>,
    onSelectReport: (ReportOption) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleAutoListen: () -> Unit,
    onStopSpeaking: () -> Unit,
    onStarterPromptClick: (String) -> Unit,
    onDismiss: (() -> Unit)? = null,
    hasDataConsent: Boolean = true,
    onRequestDataConsent: (() -> Unit)? = null,
    onRevokeDataConsent: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isTelugu = selectedLanguage == "Telugu"
    var reportMenuExpanded by remember { mutableStateOf(false) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }

    val primaryAccent = MaterialTheme.colorScheme.primary
    val deepInk = MaterialTheme.colorScheme.onBackground
    val secondaryInk = MaterialTheme.colorScheme.onSurfaceVariant
    val cardSurface = MaterialTheme.colorScheme.surface
    val mintBg = MaterialTheme.colorScheme.background

    val backdropBrush = Brush.verticalGradient(
        colors = listOf(
            mintBg,
            MaterialTheme.colorScheme.tertiaryContainer,
            mintBg
        )
    )

    if (showPrivacyPolicyDialog) {
        HealthcareVoicePrivacyDialog(
            isTelugu = isTelugu,
            hasDataConsent = hasDataConsent,
            onRevokeDataConsent = onRevokeDataConsent,
            onDismiss = { showPrivacyPolicyDialog = false }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backdropBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("ai_voice_chat_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Top Controls Bar (Scope Selector, Privacy Shield, Language Pill, Close)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        onClick = { reportMenuExpanded = true },
                        shape = RoundedCornerShape(24.dp),
                        color = cardSurface,
                        border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.28f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("voice_scope_selector")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = primaryAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isTelugu) selectedReport.titleTe else selectedReport.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = deepInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = primaryAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = reportMenuExpanded,
                        onDismissRequest = { reportMenuExpanded = false }
                    ) {
                        availableReports.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (isTelugu) option.titleTe else option.title,
                                        fontWeight = if (option.id == selectedReport.id) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    reportMenuExpanded = false
                                    onSelectReport(option)
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(
                    onClick = { showPrivacyPolicyDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(cardSurface)
                        .testTag("voice_privacy_policy_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = if (isTelugu) "ఆరోగ్య గోప్యతా విధానం" else "Healthcare Privacy Policy",
                        tint = primaryAccent
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    onClick = onToggleLanguage,
                    shape = RoundedCornerShape(20.dp),
                    color = cardSurface,
                    border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.28f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("voice_language_toggle")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Text(
                            text = if (isTelugu) "తెలుగు" else "EN",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = primaryAccent
                        )
                    }
                }

                if (onDismiss != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(cardSurface)
                            .testTag("voice_chat_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(id = R.string.ai_voice_close_cd),
                            tint = deepInk
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(id = R.string.ai_voice_chat_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = deepInk
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(id = R.string.ai_voice_chat_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = secondaryInk,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Reactive Voice Orb
            VoiceReactiveOrb(
                voiceState = voiceState,
                amplitude = amplitude,
                onClick = onToggleMic
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Status Caption
            val statusText = if (!hasDataConsent) {
                if (isTelugu) "AI చాట్ కోసం వ్యక్తిగత డేటా అనుమతి అవసరం" else "Personal Data Permission Required to Chat"
            } else {
                when (voiceState) {
                    VoiceChatState.IDLE -> stringResource(id = R.string.ai_voice_status_idle)
                    VoiceChatState.LISTENING -> stringResource(id = R.string.ai_voice_status_listening)
                    VoiceChatState.RECORDING_AUDIO -> stringResource(id = R.string.ai_voice_status_recording)
                    VoiceChatState.THINKING -> stringResource(id = R.string.ai_voice_status_thinking)
                    VoiceChatState.SPEAKING -> stringResource(id = R.string.ai_voice_status_speaking)
                    VoiceChatState.ERROR -> if (isTelugu) "కనెక్షన్ సమస్య" else "Connection Issue"
                }
            }
            val statusColor = if (!hasDataConsent) {
                Color(0xFFB45309)
            } else {
                when (voiceState) {
                    VoiceChatState.LISTENING, VoiceChatState.RECORDING_AUDIO -> primaryAccent
                    VoiceChatState.THINKING -> Color(0xFFB45309)
                    VoiceChatState.SPEAKING -> Color(0xFF047857)
                    VoiceChatState.ERROR -> MaterialTheme.colorScheme.error
                    VoiceChatState.IDLE -> deepInk.copy(alpha = 0.8f)
                }
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = statusColor,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .testTag("voice_chat_status_text")
            )

            if (!errorMessage.isNullOrBlank() || voiceState == VoiceChatState.ERROR) {
                val displayErr = errorMessage.takeIf { !it.isNullOrBlank() }
                    ?: if (isTelugu) "AI సేవకు కనెక్ట్ చేయలేకపోయాము." else "Unable to connect to AI assistant."
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth(0.94f)
                        .padding(horizontal = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = displayErr,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = onToggleMic,
                                shape = RoundedCornerShape(12.dp),
                                color = primaryAccent,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = if (isTelugu) "మళ్లీ ప్రయత్నించండి" else "Retry Connection",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                            if (onDismiss != null) {
                                Surface(
                                    onClick = onDismiss,
                                    shape = RoundedCornerShape(12.dp),
                                    color = cardSurface,
                                    border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.3f)),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Text(
                                            text = if (isTelugu) "టెక్స్ట్ టైప్ చేయండి" else "Use Text Input",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = deepInk
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = voiceState == VoiceChatState.LISTENING || voiceState == VoiceChatState.RECORDING_AUDIO
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LiveVoiceWaveformCanvas(
                        amplitudeHistory = amplitudeHistory,
                        currentAmplitude = amplitude,
                        isActive = true,
                        primaryColor = primaryAccent,
                        secondaryColor = Color(0xFF047857),
                        baselineColor = primaryAccent.copy(alpha = 0.22f),
                        modifier = Modifier
                            .fillMaxWidth(0.88f)
                            .height(40.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Live Transcript & Streaming AI Reply Area
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedVisibility(visible = transcript.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cardSurface,
                        border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.22f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = stringResource(id = R.string.ai_voice_you_said),
                                style = MaterialTheme.typography.labelSmall,
                                color = primaryAccent,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = transcript,
                                style = MaterialTheme.typography.bodyMedium,
                                color = deepInk,
                                lineHeight = 21.sp
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = replyPreview.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cardSurface,
                        border = BorderStroke(1.5.dp, primaryAccent.copy(alpha = 0.45f)),
                        shadowElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = primaryAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(id = R.string.ai_voice_ai_reply),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = primaryAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = replyPreview,
                                style = MaterialTheme.typography.bodyMedium,
                                color = deepInk,
                                lineHeight = 22.sp
                            )
                        }
                    }
                }

                if (!hasDataConsent) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cardSurface,
                        border = BorderStroke(1.5.dp, primaryAccent.copy(alpha = 0.35f)),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_consent_locked_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = primaryAccent,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (isTelugu) {
                                    "మీ అనుమతి తర్వాతే AI చాట్ ప్రారంభమవుతుంది"
                                } else {
                                    "Permission Required Before AI Chat"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = deepInk,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (isTelugu) {
                                    "AI సహాయకుడు మీ వ్యక్తిగత ఆరోగ్య సమాచారాన్ని (ప్రొఫైల్, వైటల్స్, ల్యాబ్ రిపోర్టులు, మందులు) ఉపయోగించడానికి ముందు మీరు అనుమతి చెక్‌బాక్స్‌ను టిక్ చేయాలి."
                                } else {
                                    "JeevaSutra AI Assist will only access your personal health profile, vitals, lab reports, and medications after you check the permission box."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = secondaryInk,
                                textAlign = TextAlign.Center,
                                lineHeight = 19.sp
                            )
                            Button(
                                onClick = { onRequestDataConsent?.invoke() },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_consent_reopen_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isTelugu) {
                                        "అనుమతి సమీక్షించి చాట్ ప్రారంభించండి"
                                    } else {
                                        "Review & Grant Data Permission"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else if (transcript.isBlank() && replyPreview.isBlank()) {
                    VoiceStarterTopicsRow(
                        isTelugu = isTelugu,
                        hasSpecificReport = selectedReport.id != null,
                        onSelectTopic = onStarterPromptClick
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 4. Bottom Voice Controls Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Auto-listen toggle
                Surface(
                    onClick = onToggleAutoListen,
                    shape = RoundedCornerShape(24.dp),
                    color = if (autoListenEnabled) primaryAccent else cardSurface,
                    border = BorderStroke(
                        1.dp,
                        if (autoListenEnabled) primaryAccent else primaryAccent.copy(alpha = 0.3f)
                    ),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("voice_auto_listen_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Hearing,
                            contentDescription = null,
                            tint = if (autoListenEnabled) MaterialTheme.colorScheme.onPrimary else deepInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(id = R.string.ai_voice_auto_listen),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (autoListenEnabled) MaterialTheme.colorScheme.onPrimary else deepInk
                        )
                    }
                }

                // Primary Mic / Stop / Interrupt Action Button
                val primaryButtonColor = when (voiceState) {
                    VoiceChatState.LISTENING, VoiceChatState.RECORDING_AUDIO -> Color(0xFFDC2626)
                    VoiceChatState.SPEAKING -> Color(0xFF047857)
                    VoiceChatState.THINKING -> Color(0xFFD97706)
                    else -> primaryAccent
                }
                val primaryIcon = when (voiceState) {
                    VoiceChatState.LISTENING, VoiceChatState.RECORDING_AUDIO -> Icons.Default.Stop
                    VoiceChatState.SPEAKING -> Icons.Default.Mic
                    VoiceChatState.THINKING -> Icons.Default.GraphicEq
                    else -> Icons.Default.Mic
                }
                Surface(
                    onClick = onToggleMic,
                    shape = CircleShape,
                    color = primaryButtonColor,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("voice_mic_action_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = primaryIcon,
                            contentDescription = stringResource(id = R.string.ai_voice_quick_mic_cd),
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Mute / Stop AI Speaking Button
                val isAiSpeaking = voiceState == VoiceChatState.SPEAKING
                Surface(
                    onClick = onStopSpeaking,
                    enabled = isAiSpeaking,
                    shape = CircleShape,
                    color = if (isAiSpeaking) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        cardSurface
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isAiSpeaking) MaterialTheme.colorScheme.error else primaryAccent.copy(alpha = 0.25f)
                    ),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("voice_stop_speaking_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isAiSpeaking) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = stringResource(id = R.string.ai_voice_stop_speaking_cd),
                            tint = if (isAiSpeaking) MaterialTheme.colorScheme.error else secondaryInk,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // 5. Healthcare Privacy & Clinical Safety Notice Bar
            Surface(
                onClick = { showPrivacyPolicyDialog = true },
                shape = RoundedCornerShape(14.dp),
                color = cardSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.22f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("voice_healthcare_privacy_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = primaryAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isTelugu) {
                            "DPDP / ఆరోగ్య గోప్యతా రక్షణ • AI సమాచారం వైద్య సలహా కాదు • విధానం చూడండి"
                        } else {
                            "DPDP & Healthcare Privacy Protected • Informational AI, not medical diagnosis • Tap for Policy"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HealthcareVoicePrivacyDialog(
    isTelugu: Boolean,
    hasDataConsent: Boolean = false,
    onRevokeDataConsent: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (isTelugu) "ఆరోగ్య గోప్యత & AI భద్రతా విధానం" else "Healthcare Privacy & AI Safety Policy",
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
                PrivacyBulletCard(
                    title = if (isTelugu) "1. DPDP & HIPAA-ఆధారిత డేటా రక్షణ" else "1. DPDP Act 2023/2025 & HIPAA-Aligned Minimization",
                    body = if (isTelugu) {
                        "వాయిస్ గుర్తింపు సాధ్యమైనంతవరకు మీ ఫోన్‌లోనే జరుగుతుంది. మీ స్పష్టమైన అనుమతి తర్వాతే AI సమాధానం కోసం అవసరమైన ఆరోగ్య సారాంశం TLS మరియు App Check ఎన్‌క్రిప్షన్‌తో పంపబడుతుంది. ప్రకటనలు లేదా డేటా విక్రయం కోసం ఎప్పుడూ ఉపయోగించబడదు."
                    } else {
                        "Speech recognition runs on-device where supported. Only after your explicit permission is minimal health context transmitted over TLS with Firebase App Check to answer your question. Your voice and medical data are never used for advertising or sold."
                    }
                )
                PrivacyBulletCard(
                    title = if (isTelugu) "2. పూర్తి డేటా నియంత్రణ & తొలగింపు హక్కు" else "2. Isolated Health Vault & Right to Erasure",
                    body = if (isTelugu) {
                        "మీ రికార్డులు మీ ఖాతాకు మాత్రమే పరిమితం. మీరు ఎప్పుడైనా AI డేటా అనుమతిని రద్దు చేయవచ్చు లేదా Me ట్యాబ్ నుండి లోకల్ & క్లౌడ్ డేటాను పూర్తిగా తొలగించవచ్చు."
                    } else {
                        "All records are strictly isolated per authenticated user and active family profile. You can revoke AI Assist data permission anytime or permanently delete local and cloud data from the Me tab."
                    }
                )
                PrivacyBulletCard(
                    title = if (isTelugu) "3. వైద్య భద్రత & అత్యవసర సూచన" else "3. Clinical Guidance & Emergency Notice",
                    body = if (isTelugu) {
                        "JeevaSutra AI సమాచారం అవగాహన కోసం మాత్రమే — ఇది వైద్య నిర్ధారణ లేదా ప్రిస్క్రిప్షన్ కాదు. ఛాతీ నొప్పి, శ్వాస ఇబ్బంది, SpO₂ 90% కంటే తక్కువ లేదా తీవ్రమైన లక్షణాలు ఉంటే వెంటనే 108/112 కు కాల్ చేయండి."
                    } else {
                        "JeevaSutra AI provides informational health guidance only and does not replace a licensed physician. Never change prescriptions without doctor approval. For chest pain, breathing difficulty, SpO₂ below 90%, or severe symptoms, seek emergency care immediately (108 / 112 / 911)."
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (isTelugu) "అర్థమైంది" else "Understood")
            }
        },
        dismissButton = if (hasDataConsent && onRevokeDataConsent != null) {
            {
                TextButton(
                    onClick = {
                        onDismiss()
                        onRevokeDataConsent()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ai_consent_revoke_btn")
                ) {
                    Text(
                        text = if (isTelugu) "AI అనుమతి రద్దు చేయండి" else "Revoke AI Permission",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else {
            null
        }
    )
}

@Composable
private fun PrivacyBulletCard(
    title: String,
    body: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun VoiceReactiveOrb(
    voiceState: VoiceChatState,
    amplitude: Float,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "voiceOrbPulse")
    val ambientWave by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambientWave"
    )
    val smoothAmp by animateFloatAsState(
        targetValue = amplitude.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "smoothAmp"
    )

    val ringColor = when (voiceState) {
        VoiceChatState.LISTENING, VoiceChatState.RECORDING_AUDIO -> Color(0xFF0F766E)
        VoiceChatState.THINKING -> Color(0xFFD97706)
        VoiceChatState.SPEAKING -> Color(0xFF047857)
        VoiceChatState.ERROR -> Color(0xFFDC2626)
        VoiceChatState.IDLE -> MaterialTheme.colorScheme.primary
    }

    Box(
        modifier = Modifier
            .size(164.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("voice_reactive_orb"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.29f
            val reactiveBoost = when (voiceState) {
                VoiceChatState.LISTENING, VoiceChatState.RECORDING_AUDIO -> smoothAmp * size.minDimension * 0.16f
                VoiceChatState.SPEAKING -> (ambientWave - 0.92f) * size.minDimension * 0.55f
                VoiceChatState.THINKING -> (ambientWave - 0.92f) * size.minDimension * 0.35f
                else -> 0f
            }

            // Soft outer glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringColor.copy(alpha = 0.32f),
                        ringColor.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = (baseRadius + reactiveBoost + size.minDimension * 0.20f)
                ),
                radius = baseRadius + reactiveBoost + size.minDimension * 0.20f,
                center = center
            )

            // Outer ripple ring
            drawCircle(
                color = ringColor.copy(alpha = 0.32f),
                radius = baseRadius + reactiveBoost + 16.dp.toPx(),
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )

            // Mid ripple ring
            drawCircle(
                color = ringColor.copy(alpha = 0.52f),
                radius = baseRadius + reactiveBoost * 0.65f + 8.dp.toPx(),
                center = center,
                style = Stroke(width = 2.5.dp.toPx())
            )

            // Core glowing orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringColor,
                        ringColor.copy(alpha = 0.80f)
                    ),
                    center = center,
                    radius = baseRadius * ambientWave.coerceAtLeast(0.95f)
                ),
                radius = baseRadius * (0.96f + smoothAmp * 0.12f),
                center = center
            )
        }

        Icon(
            imageVector = when (voiceState) {
                VoiceChatState.THINKING -> Icons.Default.AutoAwesome
                VoiceChatState.SPEAKING -> Icons.AutoMirrored.Filled.VolumeUp
                VoiceChatState.LISTENING, VoiceChatState.RECORDING_AUDIO -> Icons.Default.GraphicEq
                else -> Icons.Default.Mic
            },
            contentDescription = stringResource(id = R.string.ai_voice_chat_title),
            tint = Color.White,
            modifier = Modifier.size(36.dp)
        )
    }
}

@Composable
private fun VoiceStarterTopicsRow(
    isTelugu: Boolean,
    hasSpecificReport: Boolean,
    onSelectTopic: (String) -> Unit
) {
    val starters = if (isTelugu) {
        if (hasSpecificReport) {
            listOf(
                "ఈ రిపోర్టును సులభంగా వివరించండి",
                "అసాధారణ విలువలు ఏమైనా ఉన్నాయా?",
                "డాక్టర్‌ను ఏమి అడగాలి?"
            )
        } else {
            listOf(
                "నా తాజా రక్తపోటు, గుండె స్పందన & SpO₂ ఎలా ఉన్నాయి?",
                "నా తాజా ల్యాబ్ రిపోర్టులు వివరించండి",
                "నా మందుల షెడ్యూల్ సమీక్షించండి"
            )
        }
    } else {
        if (hasSpecificReport) {
            listOf(
                "Walk me through this report simply",
                "Are any biomarkers out of range?",
                "What should I ask my doctor?"
            )
        } else {
            listOf(
                "How are my latest BP, HR & SpO₂?",
                "Discuss my latest lab reports",
                "Review my active medications"
            )
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (isTelugu) "లేదా ఒక అంశాన్ని ఎంచుకుని మాట్లాడండి" else "Or tap a topic to start discussing",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            starters.forEach { topic ->
                Surface(
                    onClick = { onSelectTopic(topic) },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    shadowElevation = 1.dp,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = topic,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
