package com.example.abhayhealth.feature.vitals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.abhayhealth.R

/**
 * Accurately validated Clinical Vital Reading Dialog.
 * Enforces standard medical limits and provides real-time clinical classification.
 */
@Composable
fun AddVitalReadingDialog(
    initialMetric: VitalType,
    onDismissRequest: () -> Unit,
    onSaveReading: (
        type: VitalType,
        systolic: Double?,
        diastolic: Double?,
        weightKg: Double?,
        glucoseMgDl: Double?,
        heartRateBpm: Double?,
        spo2Percent: Double?,
        notes: String
    ) -> Unit
) {
    var selectedType by remember(initialMetric) { mutableStateOf(initialMetric) }
    var systolicInput by remember { mutableStateOf("") }
    var diastolicInput by remember { mutableStateOf("") }
    var glucoseInput by remember { mutableStateOf("") }
    var weightInput by remember { mutableStateOf("") }
    var hrInput by remember { mutableStateOf("") }
    var spo2Input by remember { mutableStateOf("") }
    var selectedContextTag by remember { mutableStateOf("Fasting") }
    var notesInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val sys = systolicInput.toDoubleOrNull()
    val dia = diastolicInput.toDoubleOrNull()
    val glucose = glucoseInput.toDoubleOrNull()
    val hr = hrInput.toDoubleOrNull()
    val spo2 = spo2Input.toDoubleOrNull()

    // Live Clinical Status Badge Calculation
    val (statusLabel, statusColor) = remember(selectedType, sys, dia, glucose, hr, spo2, selectedContextTag) {
        when (selectedType) {
            VitalType.BLOOD_PRESSURE -> {
                if (sys != null && dia != null) {
                    when {
                        sys < 120 && dia < 80 -> Pair("✓ Optimal Blood Pressure (సాధారణం)", Color(0xFF10B981))
                        sys in 120.0..129.0 && dia < 80 -> Pair("⚠️ Elevated Blood Pressure", Color(0xFFF59E0B))
                        sys in 130.0..139.0 || dia in 80.0..89.0 -> Pair("⚠️ Stage 1 Hypertension (జాగ్రత్త)", Color(0xFFF97316))
                        sys >= 140 || dia >= 90 -> Pair("🚨 Stage 2 Hypertension (డాక్టర్‌ను సంప్రదించండి)", Color(0xFFEF4444))
                        else -> Pair("Check BP Reading", Color.Gray)
                    }
                } else Pair("Enter Systolic & Diastolic mmHg", Color.Gray)
            }
            VitalType.BLOOD_GLUCOSE -> {
                if (glucose != null) {
                    val isFasting = selectedContextTag.contains("Fasting", ignoreCase = true)
                    when {
                        isFasting && glucose in 70.0..99.0 -> Pair("✓ Normal Fasting Glucose (సాధారణం)", Color(0xFF10B981))
                        !isFasting && glucose in 70.0..139.0 -> Pair("✓ Normal Post-Meal Glucose (సాధారణం)", Color(0xFF10B981))
                        glucose in 100.0..125.0 -> Pair("⚠️ Pre-diabetes Range (జాగ్రత్త)", Color(0xFFF59E0B))
                        glucose >= 126 -> Pair("🚨 Elevated Glucose Level (డాక్టర్‌ను సంప్రదించండి)", Color(0xFFEF4444))
                        else -> Pair("Check Glucose Level", Color.Gray)
                    }
                } else Pair("Enter Blood Glucose mg/dL", Color.Gray)
            }
            VitalType.WEIGHT -> Pair("Enter Weight in Kilograms (kg)", Color.Gray)
            VitalType.HEART_RATE -> {
                if (hr != null) {
                    when {
                        hr in 60.0..100.0 -> Pair("✓ Normal Resting Heart Rate (60-100 BPM)", Color(0xFF10B981))
                        hr < 60 -> Pair("⚠️ Bradycardia - Low Heart Rate (<60 BPM)", Color(0xFFF59E0B))
                        else -> Pair("⚠️ Tachycardia - Elevated Heart Rate (>100 BPM)", Color(0xFFEF4444))
                    }
                } else Pair("Enter Heart Rate / Pulse (BPM)", Color.Gray)
            }
            VitalType.OXYGEN_SATURATION -> {
                if (spo2 != null) {
                    when {
                        spo2 >= 95.0 -> Pair("✓ Normal Oxygen Saturation (95-100%)", Color(0xFF10B981))
                        spo2 in 90.0..94.0 -> Pair("⚠️ Mild Hypoxia - Monitor Closely (90-94%)", Color(0xFFF59E0B))
                        else -> Pair("🚨 Low Oxygen Saturation (<90% - Seek Clinical Care)", Color(0xFFEF4444))
                    }
                } else Pair("Enter SpO2 Oxygen Saturation (%)", Color.Gray)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = Modifier.testTag("dialog_add_vital"),
        title = {
            Text(
                text = stringResource(id = R.string.vitals_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Metric Category Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedType == VitalType.BLOOD_PRESSURE,
                        onClick = {
                            selectedType = VitalType.BLOOD_PRESSURE
                            errorMessage = null
                        },
                        label = { Text(stringResource(id = R.string.vitals_metric_bp)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )

                    FilterChip(
                        selected = selectedType == VitalType.BLOOD_GLUCOSE,
                        onClick = {
                            selectedType = VitalType.BLOOD_GLUCOSE
                            errorMessage = null
                        },
                        label = { Text(stringResource(id = R.string.vitals_metric_glucose)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Bloodtype, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )

                    FilterChip(
                        selected = selectedType == VitalType.HEART_RATE,
                        onClick = {
                            selectedType = VitalType.HEART_RATE
                            errorMessage = null
                        },
                        label = { Text("Heart Rate") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.MonitorHeart, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )

                    FilterChip(
                        selected = selectedType == VitalType.OXYGEN_SATURATION,
                        onClick = {
                            selectedType = VitalType.OXYGEN_SATURATION
                            errorMessage = null
                        },
                        label = { Text("SpO2") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Air, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )

                    FilterChip(
                        selected = selectedType == VitalType.WEIGHT,
                        onClick = {
                            selectedType = VitalType.WEIGHT
                            errorMessage = null
                        },
                        label = { Text(stringResource(id = R.string.vitals_metric_weight)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.FitnessCenter, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Live Clinical Badge Indicator
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = statusColor, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = statusLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = statusColor)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                when (selectedType) {
                    VitalType.BLOOD_PRESSURE -> {
                        OutlinedTextField(
                            value = systolicInput,
                            onValueChange = {
                                systolicInput = it
                                errorMessage = null
                            },
                            label = { Text("${stringResource(id = R.string.vitals_dialog_systolic)} (60–260 mmHg)") },
                            placeholder = { Text("e.g. 120") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = diastolicInput,
                            onValueChange = {
                                diastolicInput = it
                                errorMessage = null
                            },
                            label = { Text("${stringResource(id = R.string.vitals_dialog_diastolic)} (40–180 mmHg)") },
                            placeholder = { Text("e.g. 80") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    VitalType.BLOOD_GLUCOSE -> {
                        Text(
                            text = "Testing Context / సమయం:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Fasting (పరిగడుపున)", "Post-Meal (భోజనం తర్వాత)", "Random (సాధారణ)", "Bedtime (పడుకునే ముందు)").forEach { tag ->
                                FilterChip(
                                    selected = selectedContextTag == tag,
                                    onClick = { selectedContextTag = tag },
                                    label = { Text(tag, fontSize = 11.sp) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = glucoseInput,
                            onValueChange = {
                                glucoseInput = it
                                errorMessage = null
                            },
                            label = { Text("${stringResource(id = R.string.vitals_dialog_glucose)} (30–600 mg/dL)") },
                            placeholder = { Text("e.g. 98") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    VitalType.HEART_RATE -> {
                        OutlinedTextField(
                            value = hrInput,
                            onValueChange = {
                                hrInput = it
                                errorMessage = null
                            },
                            label = { Text("Heart Rate / Pulse (30–220 BPM)") },
                            placeholder = { Text("e.g. 72") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    VitalType.OXYGEN_SATURATION -> {
                        OutlinedTextField(
                            value = spo2Input,
                            onValueChange = {
                                spo2Input = it
                                errorMessage = null
                            },
                            label = { Text("SpO2 Oxygen Saturation (50–100%)") },
                            placeholder = { Text("e.g. 98") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    VitalType.WEIGHT -> {
                        OutlinedTextField(
                            value = weightInput,
                            onValueChange = {
                                weightInput = it
                                errorMessage = null
                            },
                            label = { Text("${stringResource(id = R.string.vitals_dialog_weight)} (10–300 kg)") },
                            placeholder = { Text("e.g. 68.5") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = notesInput,
                    onValueChange = { notesInput = it },
                    label = { Text(stringResource(id = R.string.vitals_dialog_notes)) },
                    placeholder = { Text("e.g. Morning reading / Regular check") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (selectedType) {
                        VitalType.BLOOD_PRESSURE -> {
                            val sysVal = systolicInput.toDoubleOrNull()
                            val diaVal = diastolicInput.toDoubleOrNull()
                            if (sysVal == null || sysVal !in 60.0..260.0) {
                                errorMessage = "Please enter a valid systolic pressure (60–260 mmHg)."
                                return@Button
                            }
                            if (diaVal == null || diaVal !in 40.0..180.0) {
                                errorMessage = "Please enter a valid diastolic pressure (40–180 mmHg)."
                                return@Button
                            }
                            onSaveReading(selectedType, sysVal, diaVal, null, null, null, null, notesInput.trim().ifBlank { "BP Check" })
                        }
                        VitalType.BLOOD_GLUCOSE -> {
                            val gVal = glucoseInput.toDoubleOrNull()
                            if (gVal == null || gVal !in 30.0..600.0) {
                                errorMessage = "Please enter a valid blood glucose (30–600 mg/dL)."
                                return@Button
                            }
                            val combinedNotes = "$selectedContextTag ${notesInput.trim()}".trim()
                            onSaveReading(selectedType, null, null, null, gVal, null, null, combinedNotes)
                        }
                        VitalType.HEART_RATE -> {
                            val hrVal = hrInput.toDoubleOrNull()
                            if (hrVal == null || hrVal !in 30.0..220.0) {
                                errorMessage = "Please enter a valid pulse / heart rate (30–220 BPM)."
                                return@Button
                            }
                            onSaveReading(selectedType, null, null, null, null, hrVal, null, notesInput.trim().ifBlank { "Pulse Check" })
                        }
                        VitalType.OXYGEN_SATURATION -> {
                            val spo2Val = spo2Input.toDoubleOrNull()
                            if (spo2Val == null || spo2Val !in 50.0..100.0) {
                                errorMessage = "Please enter a valid SpO2 level (50–100%)."
                                return@Button
                            }
                            onSaveReading(selectedType, null, null, null, null, null, spo2Val, notesInput.trim().ifBlank { "SpO2 Check" })
                        }
                        VitalType.WEIGHT -> {
                            val wVal = weightInput.toDoubleOrNull()
                            if (wVal == null || wVal !in 10.0..300.0) {
                                errorMessage = "Please enter a valid weight (10–300 kg)."
                                return@Button
                            }
                            onSaveReading(selectedType, null, null, wVal, null, null, null, notesInput.trim().ifBlank { "Weight Check" })
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(id = R.string.vitals_dialog_save))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismissRequest,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(id = R.string.vitals_dialog_cancel))
            }
        }
    )
}
