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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
    modifier: Modifier = Modifier
) {
    val isTelugu = selectedLanguage == "Telugu"
    var reportMenuExpanded by remember { mutableStateOf(false) }

    val backdropBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF061523),
            Color(0xFF0A2736),
            Color(0xFF05131E)
        )
    )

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
                // 1. Top Controls Bar (Scope Selector, Language Pill, Close)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            onClick = { reportMenuExpanded = true },
                            shape = RoundedCornerShape(24.dp),
                            color = Color.White.copy(alpha = 0.09f),
                            border = BorderStroke(1.dp, Color(0xFF2DD4BF).copy(alpha = 0.35f)),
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
                                    tint = Color(0xFF5EEAD4),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isTelugu) selectedReport.titleTe else selectedReport.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = Color(0xFF5EEAD4),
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

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        onClick = onToggleLanguage,
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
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
                                color = Color(0xFF5EEAD4)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    if (onDismiss != null) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.1f))
                                .testTag("voice_chat_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(id = R.string.ai_voice_close_cd),
                                tint = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(id = R.string.ai_voice_chat_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(id = R.string.ai_voice_chat_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB7E4DF),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                // 2. Reactive Voice Orb
                VoiceReactiveOrb(
                    voiceState = voiceState,
                    amplitude = amplitude,
                    onClick = onToggleMic
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Status Caption
                val statusText = when (voiceState) {
                    VoiceChatState.IDLE -> stringResource(id = R.string.ai_voice_status_idle)
                    VoiceChatState.LISTENING -> stringResource(id = R.string.ai_voice_status_listening)
                    VoiceChatState.RECORDING_AUDIO -> stringResource(id = R.string.ai_voice_status_recording)
                    VoiceChatState.THINKING -> stringResource(id = R.string.ai_voice_status_thinking)
                    VoiceChatState.SPEAKING -> stringResource(id = R.string.ai_voice_status_speaking)
                    VoiceChatState.ERROR -> errorMessage ?: stringResource(id = R.string.ai_voice_status_idle)
                }
                val statusColor = when (voiceState) {
                    VoiceChatState.LISTENING, VoiceChatState.RECORDING_AUDIO -> Color(0xFF5EEAD4)
                    VoiceChatState.THINKING -> Color(0xFFFBBF24)
                    VoiceChatState.SPEAKING -> Color(0xFF34D399)
                    VoiceChatState.ERROR -> Color(0xFFFCA5A5)
                    VoiceChatState.IDLE -> Color.White.copy(alpha = 0.78f)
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
                        color = Color(0xFF7F1D1D).copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .padding(horizontal = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = displayErr,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFECDD3),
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
                                    color = Color(0xFF14B8A6)
                                ) {
                                    Text(
                                        text = if (isTelugu) "మళ్లీ ప్రయత్నించండి" else "Retry Connection",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                                if (onDismiss != null) {
                                    Surface(
                                        onClick = onDismiss,
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.White.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = if (isTelugu) "టెక్స్ట్ టైప్ చేయండి" else "Use Text Input",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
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
                            .padding(top = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LiveVoiceWaveformCanvas(
                            amplitudeHistory = amplitudeHistory,
                            currentAmplitude = amplitude,
                            isActive = true,
                            primaryColor = Color(0xFF2DD4BF),
                            secondaryColor = Color(0xFF5EEAD4),
                            baselineColor = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth(0.86f)
                                .height(42.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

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
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = stringResource(id = R.string.ai_voice_you_said),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF5EEAD4),
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = transcript,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    lineHeight = 21.sp
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = replyPreview.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF0E3A47).copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, Color(0xFF14B8A6).copy(alpha = 0.45f)),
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
                                        tint = Color(0xFFFBBF24),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(id = R.string.ai_voice_ai_reply),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFDE68A),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = replyPreview,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.95f),
                                    lineHeight = 22.sp
                                )
                            }
                        }
                    }

                    if (transcript.isBlank() && replyPreview.isBlank()) {
                        VoiceStarterTopicsRow(
                            isTelugu = isTelugu,
                            hasSpecificReport = selectedReport.id != null,
                            onSelectTopic = onStarterPromptClick
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 4. Bottom Voice Controls Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Auto-listen toggle
                    Surface(
                        onClick = onToggleAutoListen,
                        shape = RoundedCornerShape(24.dp),
                        color = if (autoListenEnabled) {
                            Color(0xFF14B8A6).copy(alpha = 0.24f)
                        } else {
                            Color.White.copy(alpha = 0.08f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (autoListenEnabled) Color(0xFF5EEAD4) else Color.White.copy(alpha = 0.2f)
                        ),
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
                                tint = if (autoListenEnabled) Color(0xFF5EEAD4) else Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(id = R.string.ai_voice_auto_listen),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (autoListenEnabled) Color.White else Color.White.copy(alpha = 0.65f)
                            )
                        }
                    }

                    // Primary Mic / Stop / Interrupt Action Button
                    val primaryButtonColor = when (voiceState) {
                        VoiceChatState.LISTENING, VoiceChatState.RECORDING_AUDIO -> Color(0xFFEF4444)
                        VoiceChatState.SPEAKING -> Color(0xFF10B981)
                        VoiceChatState.THINKING -> Color(0xFFF59E0B)
                        else -> Color(0xFF14B8A6)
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
                            Color(0xFFEF4444).copy(alpha = 0.25f)
                        } else {
                            Color.White.copy(alpha = 0.08f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isAiSpeaking) Color(0xFFFCA5A5) else Color.White.copy(alpha = 0.18f)
                        ),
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
                                tint = if (isAiSpeaking) Color(0xFFFCA5A5) else Color.White.copy(alpha = 0.5f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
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
        VoiceChatState.LISTENING, VoiceChatState.RECORDING_AUDIO -> Color(0xFF2DD4BF)
        VoiceChatState.THINKING -> Color(0xFFF59E0B)
        VoiceChatState.SPEAKING -> Color(0xFF34D399)
        VoiceChatState.ERROR -> Color(0xFFEF4444)
        VoiceChatState.IDLE -> Color(0xFF14B8A6)
    }

    Box(
        modifier = Modifier
            .size(180.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("voice_reactive_orb"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.28f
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
                        ringColor.copy(alpha = 0.36f),
                        ringColor.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = (baseRadius + reactiveBoost + size.minDimension * 0.22f)
                ),
                radius = baseRadius + reactiveBoost + size.minDimension * 0.22f,
                center = center
            )

            // Outer ripple ring
            drawCircle(
                color = ringColor.copy(alpha = 0.35f),
                radius = baseRadius + reactiveBoost + 18.dp.toPx(),
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )

            // Mid ripple ring
            drawCircle(
                color = ringColor.copy(alpha = 0.55f),
                radius = baseRadius + reactiveBoost * 0.65f + 8.dp.toPx(),
                center = center,
                style = Stroke(width = 2.5.dp.toPx())
            )

            // Core glowing orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringColor.copy(alpha = 0.95f),
                        ringColor.copy(alpha = 0.65f)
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
            modifier = Modifier.size(38.dp)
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
                "ఆరోగ్యకరమైన ఆహార సలహాలు చెప్పండి"
            )
        } else {
            listOf(
                "నా తాజా ల్యాబ్ రిపోర్టుల గురించి చెప్పండి",
                "నా మందుల షెడ్యూల్ సమీక్షించండి",
                "మంచి నిద్ర మరియు ఆరోగ్య చిట్కాలు చెప్పండి"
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
                "Discuss my latest lab reports",
                "Review my active medications",
                "Let's talk about diet and sleep tips"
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
            color = Color.White.copy(alpha = 0.65f)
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
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color(0xFF5EEAD4).copy(alpha = 0.35f)),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = topic,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
