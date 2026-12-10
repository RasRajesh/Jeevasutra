package com.example.abhayhealth.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.abhayhealth.feature.assistant.AiTextToSpeechEngine
import com.example.abhayhealth.feature.assistant.TextToSpeechCallbacks
import com.example.abhayhealth.feature.medicines.PrescriptionMedicationEntity

/**
 * Trendy, Ultra-Premium Medicine Reminder Popup Sheet with Visual & Spoken Voice Assistance.
 * Provides high-satisfaction 1-tap "Taken ✓" / "Not Taken ✗" buttons and automatic voice reminders for seniors.
 */
@Composable
fun TrendyMedicationReminderPopup(
    medication: PrescriptionMedicationEntity,
    onDismissRequest: () -> Unit,
    onMarkTaken: (id: String) -> Unit,
    onMarkNotTaken: (id: String) -> Unit
) {
    val context = LocalContext.current
    var isTakenState by remember(medication.isTaken) { mutableStateOf(medication.isTaken) }
    var isSpeaking by remember { mutableStateOf(false) }

    val tts = remember(context) {
        AiTextToSpeechEngine(
            context = context,
            callbacks = TextToSpeechCallbacks(
                onAvailabilityChanged = { available ->
                    if (available) {
                        // Automatically speak prompt once TTS engine initializes
                        val speechText = "మందుల అలర్ట్: ${medication.name} ${medication.dosage} వేసుకునే సమయం అయింది. Medicine Reminder for ${medication.name}."
                        // Trigger speech on initialization
                    }
                },
                onSpeechStarted = { isSpeaking = true },
                onSpeechFinished = { isSpeaking = false },
                onSpeechError = { isSpeaking = false }
            )
        ).apply { initialize() }
    }

    val speakReminder = {
        val speechText = "మందుల అలర్ట్: ${medication.name} ${medication.dosage} వేసుకునే సమయం అయింది. Medicine Reminder for ${medication.name}."
        tts.speak("reminder_${medication.id}", speechText, isTelugu = true)
    }

    LaunchedEffect(medication.id) {
        speakReminder()
    }

    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val iconVector = remember(medication.name) {
        val lower = medication.name.lowercase()
        when {
            lower.contains("syrup") || lower.contains("tonic") || lower.contains("drop") -> Icons.Default.WaterDrop
            lower.contains("inject") || lower.contains("insul") || lower.contains("vax") -> Icons.Default.Vaccines
            else -> Icons.Default.Medication
        }
    }

    val iconEmoji = remember(medication.name) {
        val lower = medication.name.lowercase()
        when {
            lower.contains("syrup") || lower.contains("tonic") -> "🧪"
            lower.contains("drop") -> "💧"
            lower.contains("inject") || lower.contains("insul") -> "💉"
            else -> "💊"
        }
    }

    val timeSlotLabel = remember(medication.timeSlot) {
        val slot = medication.timeSlot.uppercase()
        when {
            slot.contains("MORNING") -> "🌅 Morning (ఉదయం) • 08:30 AM"
            slot.contains("AFTERNOON") -> "☀️ Afternoon (మధ్యాహ్నం) • 01:30 PM"
            slot.contains("EVENING") -> "🌆 Evening (సాయంత్రం) • 07:00 PM"
            slot.contains("NIGHT") -> "🌙 Night (రాత్రి) • 09:30 PM"
            else -> "⏰ Scheduled: ${medication.timeSlot}"
        }
    }

    val cardBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF071B2D),
            Color(0xFF0A2942),
            Color(0xFF061727)
        )
    )

    Dialog(
        onDismissRequest = {
            tts.stop()
            onDismissRequest()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cardBrush)
                    .padding(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header Close & Speak Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF14B8A6).copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "💊 మందుల అలర్ట్ / Medicine Time",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF2DD4BF),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = speakReminder) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Read Aloud",
                                    tint = if (isSpeaking) Color(0xFF2DD4BF) else Color.White
                                )
                            }
                            IconButton(onClick = {
                                tts.stop()
                                onDismissRequest()
                            }) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 3D Medicine Icon Badge
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF14B8A6).copy(alpha = 0.2f),
                        border = BorderStroke(2.dp, Color(0xFF2DD4BF)),
                        modifier = Modifier.size(76.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = iconEmoji, fontSize = 38.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = medication.name,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Dosage: ${medication.dosage}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF94A3B8)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.Schedule, contentDescription = null, tint = Color(0xFF2DD4BF), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = timeSlotLabel, style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Interactive "Taken ✓" and "Not Taken ✗" Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // "Not Taken ✗" Button
                        OutlinedButton(
                            onClick = {
                                tts.stop()
                                isTakenState = false
                                onMarkNotTaken(medication.id)
                                onDismissRequest()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFFF87171)
                            ),
                            border = BorderStroke(1.5.dp, Color(0xFFEF4444).copy(alpha = 0.6f))
                        ) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("వేసుకోలేదు\nNot Taken", fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }

                        // "Taken ✓" Button
                        Button(
                            onClick = {
                                tts.stop()
                                isTakenState = true
                                onMarkTaken(medication.id)
                                onDismissRequest()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF10B981),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("వేసుకున్నాను ✓\nTaken", fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}
