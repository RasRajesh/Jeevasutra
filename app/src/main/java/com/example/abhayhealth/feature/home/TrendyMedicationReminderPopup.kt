package com.example.abhayhealth.feature.home

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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
import java.io.File

/**
 * Visual + Bilingual Voice Spoken Medication Reminder Popup.
 * Features pill photo/badge, high-contrast food timing badge, auto-spoken Telugu/English TTS,
 * and 1-tap foolproof action buttons for senior accessibility.
 */
@Composable
fun TrendyMedicationReminderPopup(
    medication: PrescriptionMedicationEntity,
    patientName: String = "Patient",
    isTelugu: Boolean = false,
    onDismissRequest: () -> Unit,
    onMarkTaken: (id: String) -> Unit,
    onSnooze15m: (id: String) -> Unit
) {
    val context = LocalContext.current
    var isSpeaking by remember { mutableStateOf(false) }

    val foodLabel = remember(medication.foodInstruction, isTelugu) {
        val upper = medication.foodInstruction.uppercase()
        when {
            upper.contains("BEFORE") -> if (isTelugu) "🍽️ భోజనానికి ముందు (Before Food)" else "🍽️ Before Food"
            upper.contains("WITH") -> if (isTelugu) "🍽️ భోజనంతో పాటు (With Food)" else "🍽️ With Food"
            upper.contains("ANYTIME") -> if (isTelugu) "🍽️ ఎప్పుడైనా తీసుకోవచ్చు (Anytime)" else "🍽️ Anytime"
            else -> if (isTelugu) "🍽️ భోజనం తర్వాత (After Food)" else "🍽️ After Food"
        }
    }

    val tts = remember(context) {
        AiTextToSpeechEngine(
            context = context,
            callbacks = TextToSpeechCallbacks(
                onAvailabilityChanged = { available ->
                    if (available) {
                        val speechText = if (isTelugu) {
                            "నమస్కారం $patientName, మీ మందు ${medication.name} ${medication.dosage} వేసుకునే సమయం అయింది. దీనిని ${if (medication.foodInstruction.contains("BEFORE", true)) "భోజనానికి ముందు" else "భోజనం తర్వాత"} వేసుకోండి."
                        } else {
                            "Hello $patientName, it is time for your medicine ${medication.name} ${medication.dosage}. Please take it ${if (medication.foodInstruction.contains("BEFORE", true)) "before food" else "after food"}."
                        }
                        // Speak on init
                    }
                },
                onSpeechStarted = { isSpeaking = true },
                onSpeechFinished = { isSpeaking = false },
                onSpeechError = { isSpeaking = false }
            )
        ).apply { initialize() }
    }

    val speakReminder = {
        val speechText = if (isTelugu) {
            "నమస్కారం $patientName, మీ మందు ${medication.name} ${medication.dosage} వేసుకునే సమయం అయింది."
        } else {
            "Hello $patientName, it is time for your medicine ${medication.name} ${medication.dosage}."
        }
        tts.speak("reminder_${medication.id}", speechText, isTelugu = isTelugu)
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

    val pillPhotoBitmap = remember(medication.pillImageUri) {
        val path = medication.pillImageUri
        if (!path.isNullOrBlank() && File(path).exists()) {
            BitmapFactory.decodeFile(path)
        } else null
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
                .fillMaxWidth(0.92f)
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
                            color = Color(0xFF14B8A6).copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = if (isTelugu) "💊 మందుల సమయం" else "💊 Medicine Reminder",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF2DD4BF),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = speakReminder) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Read Aloud",
                                    tint = if (isSpeaking) Color(0xFF2DD4BF) else Color.White,
                                    modifier = Modifier.size(24.dp)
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

                    Spacer(modifier = Modifier.height(14.dp))

                    // Pill Photo or Shape Badge
                    if (pillPhotoBitmap != null) {
                        Image(
                            bitmap = pillPhotoBitmap.asImageBitmap(),
                            contentDescription = "Pill Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF14B8A6).copy(alpha = 0.2f),
                            border = BorderStroke(2.dp, Color(0xFF2DD4BF)),
                            modifier = Modifier.size(80.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = "💊", fontSize = 42.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = medication.name,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "Dosage: ${medication.dosage}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF94A3B8)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Food Timing Badge
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFD97706).copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, Color(0xFFF59E0B))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.Restaurant, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = foodLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFFDE68A)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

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

                    Spacer(modifier = Modifier.height(22.dp))

                    // Foolproof Action Buttons
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // "Taken ✓" Button (Giant Green)
                        Button(
                            onClick = {
                                tts.stop()
                                onMarkTaken(medication.id)
                                onDismissRequest()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF10B981),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isTelugu) "✅ వేసుకున్నాను (I Took It)" else "✅ Mark Taken",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        // "Snooze 15m" Button
                        OutlinedButton(
                            onClick = {
                                tts.stop()
                                onSnooze15m(medication.id)
                                onDismissRequest()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.4f))
                        ) {
                            Icon(imageVector = Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFFFBBF24))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isTelugu) "⏰ 15 నిమిషాలు ఆగండి (Snooze 15m)" else "⏰ Snooze 15 minutes",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }
        }
    }
}
