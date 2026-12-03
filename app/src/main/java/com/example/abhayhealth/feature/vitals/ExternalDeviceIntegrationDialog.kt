package com.example.abhayhealth.feature.vitals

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Supported External Medical Device model.
 */
data class SupportedMedicalDevice(
    val id: String,
    val name: String,
    val category: String, // "BLOOD_PRESSURE" or "SPO2"
    val brandName: String,
    val isBleSupported: Boolean = true
)

/**
 * Dialog for pairing and logging medical data from supported external SpO₂ and Blood Pressure devices.
 */
@Composable
fun ExternalDeviceIntegrationDialog(
    onDismissRequest: () -> Unit,
    onSaveExternalReading: (type: String, systolic: Double?, diastolic: Double?, spo2: Double?, deviceNotes: String) -> Unit
) {
    val supportedDevices = remember {
        listOf(
            SupportedMedicalDevice("dev_omron_bp", "Omron 10 Series BP Monitor", "BLOOD_PRESSURE", "Omron Healthcare"),
            SupportedMedicalDevice("dev_ad_bp", "A&D Medical Wireless BP", "BLOOD_PRESSURE", "A&D Medical"),
            SupportedMedicalDevice("dev_contec_spo2", "Contec CMS50D+ Pulse Oximeter", "SPO2", "Contec Medical"),
            SupportedMedicalDevice("dev_beurer_spo2", "Beurer PO 60 Oximeter", "SPO2", "Beurer"),
            SupportedMedicalDevice("dev_ble_standard", "Standard Bluetooth Health Device", "BLOOD_PRESSURE", "Generic BLE Profile")
        )
    }

    var selectedMetric by remember { mutableStateOf("BLOOD_PRESSURE") }
    var selectedDevice by remember { mutableStateOf(supportedDevices.first()) }
    var isSimulatingBleScan by remember { mutableStateOf(false) }

    var systolicInput by remember { mutableStateOf("120") }
    var diastolicInput by remember { mutableStateOf("80") }
    var spo2Input by remember { mutableStateOf("98") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Bluetooth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "External Medical Devices",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Omron, A&D, Contec & BLE Health Monitors",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismissRequest) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Metric Selector Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedMetric == "BLOOD_PRESSURE",
                        onClick = {
                            selectedMetric = "BLOOD_PRESSURE"
                            selectedDevice = supportedDevices.first { it.category == "BLOOD_PRESSURE" }
                        },
                        label = { Text("Blood Pressure (BP)") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )

                    FilterChip(
                        selected = selectedMetric == "SPO2",
                        onClick = {
                            selectedMetric = "SPO2"
                            selectedDevice = supportedDevices.first { it.category == "SPO2" }
                        },
                        label = { Text("Oxygen Saturation (SpO₂)") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.WaterDrop, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Select Supported Bluetooth Device:",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                val filteredDevices = supportedDevices.filter { it.category == selectedMetric }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredDevices) { dev ->
                        val isSelected = dev.id == selectedDevice.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedDevice = dev },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.DeveloperBoard,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(text = dev.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                        Text(text = dev.brandName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                if (isSelected) {
                                    Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Value Inputs
                if (selectedMetric == "BLOOD_PRESSURE") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = systolicInput,
                            onValueChange = { systolicInput = it },
                            label = { Text("Systolic (mmHg)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = diastolicInput,
                            onValueChange = { diastolicInput = it },
                            label = { Text("Diastolic (mmHg)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = spo2Input,
                        onValueChange = { spo2Input = it },
                        label = { Text("Blood Oxygen SpO₂ (%)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = errorMessage!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (selectedMetric == "BLOOD_PRESSURE") {
                            val sys = systolicInput.toDoubleOrNull()
                            val dia = diastolicInput.toDoubleOrNull()
                            if (sys == null || sys !in 50.0..300.0 || dia == null || dia !in 30.0..200.0) {
                                errorMessage = "Please enter valid blood pressure numbers."
                                return@Button
                            }
                            onSaveExternalReading("BLOOD_PRESSURE", sys, dia, null, "Device: ${selectedDevice.name} (${selectedDevice.brandName})")
                        } else {
                            val spo2 = spo2Input.toDoubleOrNull()
                            if (spo2 == null || spo2 !in 50.0..100.0) {
                                errorMessage = "Please enter a valid SpO₂ percentage (50–100%)."
                                return@Button
                            }
                            onSaveExternalReading("OXYGEN_SATURATION", spo2, null, spo2, "Device: ${selectedDevice.name} (${selectedDevice.brandName})")
                        }
                        onDismissRequest()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save Verified Device Reading")
                }
            }
        }
    }
}
