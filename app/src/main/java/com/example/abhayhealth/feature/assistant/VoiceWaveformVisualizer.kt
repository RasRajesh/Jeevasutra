package com.example.abhayhealth.feature.assistant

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.abhayhealth.R
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

/**
 * Real-time mirrored audio waveform Canvas visualizer driven by rolling microphone amplitude
 * samples (`amplitudeHistory`) and current RMS level (`currentAmplitude`).
 *
 * Uses [DrawScope.size] dynamically so it adapts seamlessly across phones, foldables, and tablets.
 */
@Composable
fun LiveVoiceWaveformCanvas(
    amplitudeHistory: List<Float>,
    currentAmplitude: Float,
    isActive: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    baselineColor: Color,
    modifier: Modifier = Modifier
) {
    val waveformCd = stringResource(id = R.string.ai_waveform_live_cd)
    val smoothCurrent by animateFloatAsState(
        targetValue = if (isActive) currentAmplitude.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "waveformLiveAmp"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "waveformFlow")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveformPhase"
    )

    Canvas(
        modifier = modifier
            .semantics { contentDescription = waveformCd }
            .testTag("ai_live_waveform_canvas")
    ) {
        val barCount = amplitudeHistory.size.coerceAtLeast(24)
        val width = size.width
        val height = size.height
        if (width <= 0f || height <= 0f) return@Canvas

        val centerY = height / 2f

        // Subtle acoustic baseline
        drawLine(
            color = baselineColor,
            start = Offset(0f, centerY),
            end = Offset(width, centerY),
            strokeWidth = 1.dp.toPx()
        )

        val slotWidth = width / barCount.toFloat()
        val barWidth = (slotWidth * 0.56f).coerceIn(2.5.dp.toPx(), 6.dp.toPx())
        val minBarHeight = 5.dp.toPx()
        val maxBarHeight = (height - 4.dp.toPx()).coerceAtLeast(minBarHeight)
        val cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)

        val gradientBrush = Brush.horizontalGradient(
            colors = listOf(
                secondaryColor.copy(alpha = 0.72f),
                primaryColor,
                secondaryColor,
                primaryColor.copy(alpha = 0.85f)
            )
        )

        for (i in 0 until barCount) {
            val sample = amplitudeHistory.getOrElse(i) { 0f }.coerceIn(0f, 1f)
            val normalizedPos = i.toFloat() / (barCount - 1).coerceAtLeast(1).toFloat()

            // Natural bell-shaped envelope so center bars feel expressive while edges taper gracefully
            val envelope = 0.42f + 0.58f * sin(normalizedPos * PI).toFloat()

            // Ambient breathing ripple while actively listening so the user knows the mic is live
            val ambientRipple = if (isActive) {
                val wave = (sin(phase + i * 0.48f) + 1f) * 0.5f
                (0.08f + wave * 0.14f) * envelope
            } else {
                0f
            }

            // Combine historical sample, current RMS energy near the leading edge, and ambient floor
            val edgeBoost = if (normalizedPos > 0.65f) {
                smoothCurrent * ((normalizedPos - 0.65f) / 0.35f) * 0.45f
            } else {
                0f
            }
            val energy = (sample * envelope + edgeBoost + ambientRipple).coerceIn(0f, 1f)
            val barHeight = minBarHeight + (maxBarHeight - minBarHeight) * energy
            val left = i * slotWidth + (slotWidth - barWidth) / 2f
            val top = centerY - barHeight / 2f

            val barAlpha = (0.42f + energy * 0.58f).coerceIn(0.42f, 1f)
            drawRoundRect(
                brush = gradientBrush,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = cornerRadius,
                alpha = barAlpha
            )
        }
    }
}

/**
 * Elevated real-time recording card displayed directly above the AI Chat input bar
 * while the microphone is actively listening or recording.
 */
@Composable
fun ChatRecordingWaveformBanner(
    isListening: Boolean,
    isDirectAudio: Boolean,
    isTelugu: Boolean,
    amplitude: Float,
    amplitudeHistory: List<Float>,
    elapsedSeconds: Int,
    hasLiveTranscript: Boolean,
    statusMessage: String?,
    onCancelListening: () -> Unit,
    onDismissStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isListening) {
        val pulseTransition = rememberInfiniteTransition(label = "recDotPulse")
        val dotAlpha by pulseTransition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "recDotAlpha"
        )

        val minutes = elapsedSeconds / 60
        val seconds = elapsedSeconds % 60
        val formattedTime = String.format(Locale.US, "%d:%02d", minutes, seconds)

        val borderBrush = Brush.horizontalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.error.copy(alpha = 0.55f),
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            )
        )

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.42f),
            border = BorderStroke(1.dp, borderBrush),
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("ai_chat_waveform_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Pulsing live recording badge
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .alpha(dotAlpha)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.error)
                                )
                                Text(
                                    text = stringResource(id = R.string.ai_waveform_rec_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        Text(
                            text = when {
                                isDirectAudio -> stringResource(id = R.string.ai_stt_recording_audio)
                                isTelugu -> stringResource(id = R.string.ai_stt_listening_te)
                                else -> stringResource(id = R.string.ai_stt_listening_en)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Live elapsed recording timer
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("ai_recording_timer")
                    )

                    IconButton(
                        onClick = onCancelListening,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_quick_mic_cancel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(id = R.string.ai_stt_cancel_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Real-time audio amplitude waveform canvas
                LiveVoiceWaveformCanvas(
                    amplitudeHistory = amplitudeHistory,
                    currentAmplitude = amplitude,
                    isActive = true,
                    primaryColor = MaterialTheme.colorScheme.error,
                    secondaryColor = MaterialTheme.colorScheme.primary,
                    baselineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp)
                        .height(42.dp)
                )

                Text(
                    text = stringResource(
                        id = if (hasLiveTranscript) {
                            R.string.ai_waveform_capturing_hint
                        } else {
                            R.string.ai_waveform_speak_hint
                        }
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    } else if (!statusMessage.isNullOrBlank()) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            modifier = modifier
                .fillMaxWidth()
                .testTag("ai_stt_status_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismissStatus,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_stt_status_dismiss_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(id = R.string.ai_stt_dismiss_status_cd),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
