package com.example.abhayhealth.feature.home

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import android.graphics.BitmapFactory
import java.io.File
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Air
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.abhayhealth.R
import com.example.abhayhealth.core.designsystem.components.AbhayHealthBrandLogo
import com.example.abhayhealth.core.designsystem.components.AbhayPrimaryButton
import com.example.abhayhealth.core.designsystem.components.EmptyStateContent
import com.example.abhayhealth.domain.model.ParsedMedicalResult
import com.example.abhayhealth.domain.model.BiomarkerStatus
import com.example.abhayhealth.feature.medicines.PrescriptionMedicationEntity
import com.example.abhayhealth.feature.medicines.MedicationAdvisoryHelper
import com.example.abhayhealth.feature.medicines.MedicationDailyTimelineGraph
import com.example.abhayhealth.feature.records.ExtractedMedicalInfo
import com.example.abhayhealth.feature.vitals.AddVitalReadingDialog
import com.example.abhayhealth.feature.vitals.CameraHeartRateScannerDialog
import com.example.abhayhealth.feature.vitals.HealthTrendsChartCard
import com.example.abhayhealth.feature.vitals.VitalType
import com.example.abhayhealth.feature.vitals.FingerprintVitalsScannerDialog

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    modifier: Modifier = Modifier,
    onAddRecordClick: () -> Unit = {},
    onOpenHealthDashboard: () -> Unit = {},
    onOpenDoctorVisitPack: () -> Unit = {},
    onOpenDoctorMetricsPdf: () -> Unit = onOpenDoctorVisitPack,
    onOpenVisualHealth: () -> Unit = {}
) {
    val context = LocalContext.current
    var showManualAddVitalDialog by remember { mutableStateOf(false) }

    val patientProfile by viewModel.patientProfile.collectAsState()
    val patientName by viewModel.patientName.collectAsState()
    val appLanguage by viewModel.appLanguage.collectAsState()
    val isTelugu = appLanguage == "Telugu"
    val isAiEnabled by viewModel.isAiEnabled.collectAsState()
    val aiSummaryState by viewModel.aiSummaryState.collectAsState()
    val activeDialog by viewModel.activeDialog.collectAsState()
    val doctorBriefText by viewModel.doctorBriefText.collectAsState()
    val medicationSafetyReport by viewModel.medicationSafetyReport.collectAsState()
    val vitalReadings by viewModel.vitalReadings.collectAsState()
    val selectedVitalMetric by viewModel.selectedVitalMetric.collectAsState()
    val showAddVitalDialog by viewModel.showAddVitalDialog.collectAsState()
    val extractedInfos by viewModel.extractedInfos.collectAsState()
    val extractedBiomarkers by viewModel.extractedBiomarkers.collectAsState()
    val todayMedications by viewModel.todayMedications.collectAsState()
    var selectedBiomarkerModal by remember { mutableStateOf<SelectedBiomarkerModal?>(null) }
    var selectedMedicationForPopup by remember { mutableStateOf<PrescriptionMedicationEntity?>(null) }
    var showCameraPulseScanner by remember { mutableStateOf(false) }

    val greetingText = if (!patientName.isNullOrBlank()) {
        stringResource(id = R.string.home_greeting_user, patientName!!)
    } else {
        stringResource(id = R.string.home_greeting_default)
    }

    val latestBp = remember(vitalReadings, extractedBiomarkers) {
        val bp = vitalReadings
            .filter { (it.type == VitalType.BLOOD_PRESSURE.name || it.type == "BLOOD_PRESSURE" || it.type == "BP") && it.systolic != null && it.diastolic != null }
            .maxByOrNull { it.timestamp }
        if (bp != null) {
            "${bp.systolic?.toInt()}/${bp.diastolic?.toInt()} mmHg"
        } else {
            val bpBio = extractedBiomarkers.firstOrNull {
                it.testName.contains("Blood Pressure", ignoreCase = true) || it.testName.equals("BP", ignoreCase = true)
            }
            if (bpBio != null) "${bpBio.value} ${bpBio.unit}".trim() else "120/80 mmHg"
        }
    }
    val latestSugar = remember(vitalReadings, extractedBiomarkers) {
        val glu = vitalReadings
            .filter { (it.type == VitalType.BLOOD_GLUCOSE.name || it.type == "BLOOD_GLUCOSE" || it.type == "GLUCOSE") && it.glucoseMgDl != null }
            .maxByOrNull { it.timestamp }
        if (glu != null) {
            "${glu.glucoseMgDl?.toInt()} mg/dL"
        } else {
            val sugar = extractedBiomarkers.firstOrNull {
                it.testName.contains("Glucose", ignoreCase = true) || it.testName.contains("Sugar", ignoreCase = true) || it.testName.contains("FBS", ignoreCase = true)
            }
            if (sugar != null) "${sugar.value} ${sugar.unit}".trim() else "95 mg/dL"
        }
    }
    val latestHr = remember(extractedBiomarkers, vitalReadings) {
        val hrReading = vitalReadings
            .filter { (it.type == VitalType.HEART_RATE.name || it.type == "HEART_RATE" || it.type == "PULSE") && (it.heartRateBpm != null || it.systolic != null) }
            .maxByOrNull { it.timestamp }
        if (hrReading != null) {
            val bpm = hrReading.heartRateBpm ?: hrReading.systolic ?: 72.0
            "${bpm.toInt()} BPM"
        } else {
            val hr = extractedBiomarkers.firstOrNull {
                it.testName.contains("Heart", ignoreCase = true) || it.testName.contains("Pulse", ignoreCase = true)
            }
            if (hr != null) "${hr.value} BPM".trim() else "72 BPM"
        }
    }
    val latestSpo2 = remember(extractedBiomarkers, vitalReadings) {
        val spo2Reading = vitalReadings
            .filter { (it.type == VitalType.OXYGEN_SATURATION.name || it.type == "OXYGEN_SATURATION" || it.type == "SPO2") && (it.spo2Percent != null || it.systolic != null) }
            .maxByOrNull { it.timestamp }
        if (spo2Reading != null) {
            val sat = spo2Reading.spo2Percent ?: spo2Reading.systolic ?: 98.0
            "${sat.toInt()}%"
        } else {
            val spo2 = extractedBiomarkers.firstOrNull {
                it.testName.contains("SpO2", ignoreCase = true) || it.testName.contains("Oxygen", ignoreCase = true)
            }
            if (spo2 != null) {
                val raw = spo2.value.trim()
                if (raw.endsWith("%")) raw else "$raw%"
            } else "98%"
        }
    }


    val nextPendingMed = remember(todayMedications) { todayMedications.firstOrNull { !it.isTaken } }
    var hasAutoTriggeredLaunchPopup by remember { mutableStateOf(false) }

    LaunchedEffect(todayMedications) {
        if (!hasAutoTriggeredLaunchPopup && nextPendingMed != null) {
            hasAutoTriggeredLaunchPopup = true
            selectedMedicationForPopup = nextPendingMed
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Greeting & Brand / Profile Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greetingText,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(id = R.string.home_header_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Surface(
                    onClick = {
                        val nextLang = if (isTelugu) "English" else "Telugu"
                        viewModel.setAppLanguage(nextLang)
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.testTag("home_language_pill")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isTelugu) "తెలుగు" else "EN",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                val photoPath = patientProfile?.photoUri
                val profileBitmap = remember(photoPath) {
                    if (!photoPath.isNullOrBlank() && File(photoPath).exists()) {
                        BitmapFactory.decodeFile(photoPath)
                    } else null
                }
                if (profileBitmap != null) {
                    Image(
                        bitmap = profileBitmap.asImageBitmap(),
                        contentDescription = "Profile Photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    )
                } else {
                    AbhayHealthBrandLogo(
                        size = 46.dp,
                        elevation = 2.dp
                    )
                }
            }
        }


        // 2. HERO CARD: Next Medicine Due
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_hero_next_medicine_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (nextPendingMed != null) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                    }
                ),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    if (nextPendingMed != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = if (isTelugu) "🔔 రాబోయే మందు (Next Dose)" else "🔔 Next Medicine Due",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Text(
                                text = nextPendingMed.timeSlot,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = "💊", fontSize = 28.sp)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = nextPendingMed.name,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Dosage: ${nextPendingMed.dosage} • ${nextPendingMed.foodInstruction}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = { viewModel.toggleMedicationTaken(nextPendingMed.id) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isTelugu) "వేసుకున్నాను ✅ (Mark Taken)" else "Mark Taken ✅",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(32.dp)
                            )
                            Column {
                                Text(
                                    text = if (isTelugu) "నేటి మందులన్నీ పూర్తయ్యాయి! ✅" else "All Daily Medicines Taken! ✅",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isTelugu) "ఆరోగ్య క్రమశిక్షణతో ముందుకు సాగండి." else "Great health discipline today.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2b. 3 GIANT ACTION TILES GRID (2-Column Top + Full-Width Bottom)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Tile 1: Scan Report
                    Card(
                        onClick = onAddRecordClick,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(imageVector = Icons.Default.DocumentScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isTelugu) "📄 రిపోర్ట్ స్కాన్" else "📄 Scan Report",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (isTelugu) "OCR డిటెక్షన్" else "ML Kit OCR",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Tile 2: 8-Sec Heart Check
                    Card(
                        onClick = { showCameraPulseScanner = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(imageVector = Icons.Default.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(24.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isTelugu) "❤️ గుండె స్పందన" else "❤️ 8-Sec Heart Check",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (isTelugu) "కెమెరా PPG" else "Camera PPG",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Tile 3: Doctor Progress Report & PDF Download
                Card(
                    onClick = onOpenDoctorMetricsPdf,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_doctor_progress_pdf_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.PictureAsPdf,
                                        contentDescription = "Doctor Progress PDF",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isTelugu) "📄 డాక్టర్ ప్రొగ్రెస్ PDF నివేదిక" else "📄 Doctor Progress PDF Report",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isTelugu) "వైటల్స్, ల్యాబ్ ట్రెండ్స్ & మందుల క్లౌడ్ PDF నివేదికను డౌన్‌లోడ్ / షేర్ చేయండి" else "Download & Generate Clinical PDF Summary for Doctor Visit",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Primary 1-Tap PDF Download CTA
                            Button(
                                onClick = onOpenDoctorMetricsPdf,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isTelugu) "PDF డౌన్‌లోడ్ చేయండి" else "Download PDF",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            // Secondary 4-Step Custom Visit Pack Wizard CTA
                            OutlinedButton(
                                onClick = onOpenDoctorVisitPack,
                                modifier = Modifier.height(38.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MedicalServices,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isTelugu) "4-అంచెల ప్యాక్" else "Custom Pack",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Tile 4: Visual Health Check
                Card(
                    onClick = onOpenVisualHealth,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = "👁️", fontSize = 24.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isTelugu) "👁️ దృశ్య ఆరోగ్య తనిఖీ (Visual Check)" else "👁️ Visual Health Check",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (isTelugu) "గోళ్ళు, నాలుక, కళ్ళు, చర్మం తనిఖీ" else "Inspect nails, tongue, eyes, skin & hair features",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 3. Biometric Health Telemeter (Central Medical Infographic Silhouette & Clinical Telemetry)
        item {
            MedicalInfographicCard(
                bloodPressure = latestBp,
                bloodSugar = latestSugar,
                heartRate = latestHr,
                spO2 = latestSpo2,
                extractedBiomarkers = extractedBiomarkers,
                onLogVitalClick = {
                    viewModel.showAddVitalDialog(true)
                },
                onMetricClick = { name, bio ->
                    val lower = name.lowercase()
                    when {
                        lower.contains("heart") || lower.contains("pulse") -> {
                            showCameraPulseScanner = true
                        }
                        lower.contains("pressure") || lower == "bp" -> {
                            viewModel.showAddVitalDialog(true)
                        }
                        lower.contains("sugar") || lower.contains("glucose") -> {
                            viewModel.showAddVitalDialog(true)
                        }
                        lower.contains("spo2") || lower.contains("oxygen") -> {
                            viewModel.showAddVitalDialog(true)
                        }
                        else -> {
                            val displayVal = when (lower) {
                                "blood pressure" -> latestBp
                                "blood sugar" -> latestSugar
                                "heart rate" -> latestHr
                                "spo2" -> latestSpo2
                                else -> bio?.let { "${it.value} ${it.unit}".trim() }
                            }
                            selectedBiomarkerModal = SelectedBiomarkerModal(name, bio, displayVal)
                        }
                    }
                }
            )
        }

        // 3b. Health Analytics Dashboard Entry Card (Aarogya Setu 2.0 Style Over-Time Trends)
        item {
            OutlinedCard(
                onClick = onOpenHealthDashboard,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_health_dashboard_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ShowChart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = if (isTelugu) "ఆరోగ్య విశ్లేషణల డాష్‌బోర్డ్" else "Health Analytics Dashboard",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isTelugu) "రక్తపోటు, గ్లూకోజ్ మరియు బరువు ట్రెండ్ చార్ట్‌లు" else "Interactive blood pressure, glucose & weight trend charts",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onOpenHealthDashboard,
                        modifier = Modifier.testTag("home_open_dashboard_btn"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (isTelugu) "చూడండి" else "Open",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }





        // 4. Emergency Medical SOS & Paramedic ICE Identification Card
        item {
            EmergencyMedicalCard(patientProfile = patientProfile)
        }



        // 4. Today's Medications Section with Daily Dose Timeline Graph
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(id = R.string.home_section_meds),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (todayMedications.isNotEmpty()) {
                        val takenCount = todayMedications.count { it.isTaken }
                        Text(
                            text = "$takenCount/${todayMedications.size} taken",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Daily Medication Dose Timeline Visualization
                MedicationDailyTimelineGraph(
                    medications = todayMedications,
                    onToggleTaken = { id ->
                        val med = todayMedications.find { it.id == id }
                        if (med != null) {
                            selectedMedicationForPopup = med
                        } else {
                            viewModel.toggleMedicationTaken(id)
                        }
                    }
                )
            }
        }
    }

    if (selectedMedicationForPopup != null) {
        TrendyMedicationReminderPopup(
            medication = selectedMedicationForPopup!!,
            patientName = patientName ?: "Patient",
            isTelugu = isTelugu,
            onDismissRequest = { selectedMedicationForPopup = null },
            onMarkTaken = { id ->
                viewModel.toggleMedicationTaken(id)
            },
            onSnooze15m = { _ ->
                selectedMedicationForPopup = null
            }
        )
    }

    if (showCameraPulseScanner) {
        CameraHeartRateScannerDialog(
            onDismissRequest = { showCameraPulseScanner = false },
            onHeartRateScanned = { bpm, sys, dia, _ ->
                viewModel.addVitalReading(
                    type = "HEART_RATE",
                    systolic = null,
                    diastolic = null,
                    weightKg = null,
                    notes = "Camera Optical PPG Pulse Scan",
                    glucoseMgDl = null,
                    heartRateBpm = bpm,
                    spo2Percent = null
                )
                viewModel.addVitalReading(
                    type = "BLOOD_PRESSURE",
                    systolic = sys,
                    diastolic = dia,
                    weightKg = null,
                    notes = "Camera Optical PPG Pulse Wave Estimate",
                    glucoseMgDl = null,
                    heartRateBpm = null,
                    spo2Percent = null
                )
            },
            onSwitchToExternalDevice = {
                showCameraPulseScanner = false
                viewModel.showAddVitalDialog(true)
            }
        )
    }

    // Interactive AI Dialogs
    when (activeDialog) {
        AiDialogType.AI_ASSISTANT_MODAL -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissDialog() },
                icon = {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(28.dp)
                    )
                },
                title = {
                    Text(
                        text = "AI Health Assistant",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Health Status: ${aiSummaryState.statusTier.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = "Score: ${aiSummaryState.healthScore}/100",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = aiSummaryState.summarySubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Text(
                            text = "Specialized AI Actions",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // 1. Doctor Brief Action
                        FilledTonalButton(
                            onClick = { viewModel.showDialog(AiDialogType.DOCTOR_BRIEF) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.HealthAndSafety, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate Doctor Consult Brief", fontWeight = FontWeight.SemiBold)
                        }

                        // 2. Medication Safety Action
                        FilledTonalButton(
                            onClick = { viewModel.showDialog(AiDialogType.MEDICATION_SAFETY) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Medication Safety Audit", fontWeight = FontWeight.SemiBold)
                        }

                        // 3. Lab Explainer Action
                        FilledTonalButton(
                            onClick = { viewModel.showDialog(AiDialogType.LAB_EXPLAINER) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Explain Medical Lab Reports", fontWeight = FontWeight.SemiBold)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.refreshAiSummary()
                            viewModel.dismissDialog()
                        }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Refresh AI Analysis")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissDialog() }) {
                        Text("Close")
                    }
                }
            )
        }

        AiDialogType.DOCTOR_BRIEF -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissDialog() },
                icon = {
                    Icon(
                        imageVector = Icons.Default.HealthAndSafety,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                title = {
                    Text(
                        text = stringResource(id = R.string.home_ai_chip_brief),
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
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = doctorBriefText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 18.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Doctor Consult Brief", doctorBriefText)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, R.string.home_ai_dialog_copied, Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(id = R.string.home_ai_dialog_copy))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissDialog() }) {
                        Text(stringResource(id = R.string.home_ai_dialog_close))
                    }
                }
            )
        }

        AiDialogType.MEDICATION_SAFETY -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissDialog() },
                icon = {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                },
                title = {
                    Text(
                        text = stringResource(id = R.string.home_ai_chip_interaction),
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
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = medicationSafetyReport,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 18.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { viewModel.dismissDialog() }) {
                        Text(stringResource(id = R.string.home_ai_dialog_close))
                    }
                }
            )
        }

        AiDialogType.LAB_EXPLAINER -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissDialog() },
                icon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ShowChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                title = {
                    Text(
                        text = stringResource(id = R.string.home_ai_chip_explainer),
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
                        LabExplainerItem(
                            title = "Fasting Blood Sugar (FBS)",
                            normalRange = "70 – 99 mg/dL",
                            meaning = "Measures circulating glucose after an 8-hour fast. Crucial indicator for prediabetes and glycemic stability."
                        )
                        LabExplainerItem(
                            title = "HbA1c (Glycated Hemoglobin)",
                            normalRange = "< 5.7% (Normal), 5.7–6.4% (Pre-diabetic)",
                            meaning = "Reflects average blood sugar control over the preceding 2 to 3 months."
                        )
                        LabExplainerItem(
                            title = "Blood Pressure (BP)",
                            normalRange = "< 120/80 mmHg",
                            meaning = "Systolic over diastolic arterial pressure. Key for cardiovascular and renal risk surveillance."
                        )
                        LabExplainerItem(
                            title = "Hemoglobin (Hb)",
                            normalRange = "12.0 – 17.5 g/dL",
                            meaning = "Oxygen-carrying protein in red blood cells. Low values signify anemia; high values suggest dehydration or polycythemia."
                        )
                        LabExplainerItem(
                            title = "Serum Creatinine",
                            normalRange = "0.7 – 1.3 mg/dL",
                            meaning = "Filtration waste byproduct evaluated to assess kidney health and glomerular filtration efficacy."
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = { viewModel.dismissDialog() }) {
                        Text(stringResource(id = R.string.home_ai_dialog_close))
                    }
                }
            )
        }

        AiDialogType.NONE -> { /* No dialog shown */ }
    }

    if (showAddVitalDialog) {
        FingerprintVitalsScannerDialog(
            onDismissRequest = { viewModel.showAddVitalDialog(false) },
            onSaveVital = { type, sys, dia, hr, spo2, notes ->
                viewModel.addVitalReading(
                    type = type,
                    systolic = sys,
                    diastolic = dia,
                    weightKg = null,
                    notes = notes,
                    glucoseMgDl = null,
                    heartRateBpm = hr,
                    spo2Percent = spo2
                )
                viewModel.showAddVitalDialog(false)
            },
            onSwitchToManual = {
                viewModel.showAddVitalDialog(false)
                showManualAddVitalDialog = true
            }
        )
    }

    if (showManualAddVitalDialog) {
        AddVitalReadingDialog(
            initialMetric = selectedVitalMetric,
            onDismissRequest = { showManualAddVitalDialog = false },
            onSaveReading = { type, systolic, diastolic, weightKg, glucoseMgDl, heartRateBpm, spo2Percent, notes ->
                viewModel.addVitalReading(
                    type = type.name,
                    systolic = systolic,
                    diastolic = diastolic,
                    weightKg = weightKg,
                    notes = notes,
                    glucoseMgDl = glucoseMgDl,
                    heartRateBpm = heartRateBpm,
                    spo2Percent = spo2Percent
                )
                showManualAddVitalDialog = false
            }
        )
    }

    selectedBiomarkerModal?.let { modal ->
        BiomarkerDetailDialog(
            modal = modal,
            onDismiss = { selectedBiomarkerModal = null },
            onLogVital = {
                val metricType = when {
                    modal.name.contains("weight", ignoreCase = true) -> VitalType.WEIGHT
                    modal.name.contains("sugar", ignoreCase = true) ||
                        modal.name.contains("glucose", ignoreCase = true) -> VitalType.BLOOD_GLUCOSE
                    else -> VitalType.BLOOD_PRESSURE
                }
                viewModel.selectVitalMetric(metricType)
                selectedBiomarkerModal = null
                if (metricType == VitalType.BLOOD_PRESSURE) {
                    viewModel.showAddVitalDialog(true)
                } else {
                    showManualAddVitalDialog = true
                }
            }
        )
    }
}

data class SelectedBiomarkerModal(
    val name: String,
    val biomarker: ParsedMedicalResult? = null,
    val displayValue: String? = null
)

@Composable
fun BiomarkerDetailDialog(
    modal: SelectedBiomarkerModal,
    onDismiss: () -> Unit,
    onLogVital: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bio = modal.biomarker
    val valueStr = modal.displayValue ?: bio?.let { "${it.value} ${it.unit}".trim() } ?: "--"
    
    val status = bio?.status ?: when (modal.name.lowercase()) {
        "blood pressure" -> BiomarkerStatus.NORMAL
        "blood sugar" -> BiomarkerStatus.NORMAL
        "heart rate" -> BiomarkerStatus.NORMAL
        "spo2" -> BiomarkerStatus.NORMAL
        else -> BiomarkerStatus.UNKNOWN
    }

    val statusColor = when (status) {
        BiomarkerStatus.CRITICAL_HIGH, BiomarkerStatus.CRITICAL_LOW -> MaterialTheme.colorScheme.error
        BiomarkerStatus.HIGH, BiomarkerStatus.LOW, BiomarkerStatus.QUALITATIVE_ABNORMAL -> Color(0xFFF59E0B)
        BiomarkerStatus.NORMAL -> Color(0xFF10B981)
        BiomarkerStatus.UNKNOWN -> MaterialTheme.colorScheme.outline
    }

    val statusLabel = when (status) {
        BiomarkerStatus.CRITICAL_HIGH -> "Critical High ▲"
        BiomarkerStatus.CRITICAL_LOW -> "Critical Low ▼"
        BiomarkerStatus.HIGH -> "High / Elevated ▲"
        BiomarkerStatus.LOW -> "Low ▼"
        BiomarkerStatus.QUALITATIVE_ABNORMAL -> "Abnormal ⚠"
        BiomarkerStatus.NORMAL -> "Normal / Optimal ✓"
        BiomarkerStatus.UNKNOWN -> "Reported"
    }

    val referenceRange = bio?.referenceRange?.ifBlank { null } ?: when (modal.name.lowercase()) {
        "blood pressure", "bp" -> "< 120/80 mmHg (Normal adult)"
        "blood sugar", "glucose", "fbs" -> "70 – 99 mg/dL (Fasting), < 140 mg/dL (Post-Meal)"
        "heart rate", "pulse" -> "60 – 100 BPM (Resting)"
        "spo2", "oxygen" -> "95% – 100% (Arterial saturation)"
        else -> "Standard physiological clinical reference range"
    }

    val organSystemName = bio?.organSystem?.displayName ?: when (modal.name.lowercase()) {
        "blood pressure", "bp", "heart rate", "pulse" -> "Cardiovascular System"
        "blood sugar", "glucose", "fbs" -> "Endocrine & Metabolic"
        "spo2", "oxygen" -> "Respiratory System"
        else -> "General Health Telemetry"
    }

    val clinicalMeaning = when {
        modal.name.contains("Pressure", ignoreCase = true) || modal.name.equals("BP", ignoreCase = true) ->
            "Blood pressure measures arterial tension during cardiac contraction (systolic) and resting diastole. Keeping BP within target limits protects against cardiovascular events and preserves renal microvasculature."
        modal.name.contains("Sugar", ignoreCase = true) || modal.name.contains("Glucose", ignoreCase = true) || modal.name.contains("FBS", ignoreCase = true) ->
            "Blood glucose indicates carbohydrate metabolism and insulin sensitivity. Well-controlled levels prevent microvascular damage to eyes, kidneys, and peripheral nerves."
        modal.name.contains("Heart", ignoreCase = true) || modal.name.contains("Pulse", ignoreCase = true) ->
            "Resting pulse rate evaluates cardiac rhythm stability, autonomic tone, and cardiovascular fitness. Regular aerobic exercise supports lower resting heart rates."
        modal.name.contains("SpO2", ignoreCase = true) || modal.name.contains("Oxygen", ignoreCase = true) ->
            "SpO2 measures the percentage of hemoglobin carrying oxygen. Maintaining readings above 95% ensures organs and skeletal muscles receive optimal oxygen delivery."
        modal.name.contains("Creatinine", ignoreCase = true) ->
            "Serum creatinine is a waste product filtered by the kidneys. Normal values confirm healthy glomerular filtration rate (eGFR)."
        modal.name.contains("HbA1c", ignoreCase = true) ->
            "HbA1c measures the percentage of glycated hemoglobin, providing a 3-month retrospective index of glycemic control without daily fluctuation bias."
        modal.name.contains("Hemoglobin", ignoreCase = true) || modal.name.equals("Hb", ignoreCase = true) ->
            "Hemoglobin is the vital protein in red blood cells that transports oxygen from your lungs throughout the body. Healthy levels prevent fatigue and anemia."
        else ->
            "This biomarker was extracted from your diagnostic laboratory reports. Tracking it over time provides your healthcare provider with actionable clinical trajectory data."
    }

    val isLoggableVital = modal.name.lowercase() in listOf("blood pressure", "bp", "blood sugar", "glucose", "weight")

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier.testTag("biomarker_detail_dialog"),
        icon = {
            Surface(
                shape = CircleShape,
                color = statusColor.copy(alpha = 0.15f),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when {
                            modal.name.contains("Pressure", ignoreCase = true) || modal.name.equals("BP", ignoreCase = true) -> Icons.Default.Speed
                            modal.name.contains("Sugar", ignoreCase = true) || modal.name.contains("Glucose", ignoreCase = true) -> Icons.Default.Science
                            modal.name.contains("Heart", ignoreCase = true) || modal.name.contains("Pulse", ignoreCase = true) -> Icons.Default.Favorite
                            modal.name.contains("SpO2", ignoreCase = true) || modal.name.contains("Oxygen", ignoreCase = true) -> Icons.Default.Air
                            else -> Icons.Default.HealthAndSafety
                        },
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        },
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = modal.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = organSystemName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Primary Value & Status Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "CURRENT MEASUREMENT",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = valueStr,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = statusColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Reference Range Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Reference Range",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = referenceRange,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Clinical Meaning & Plain Language Guide
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Clinical Significance",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = clinicalMeaning,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )
                }
            }
        },
        confirmButton = {
            if (isLoggableVital) {
                Button(
                    onClick = onLogVital,
                    modifier = Modifier.testTag("biomarker_log_reading_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+ Log Vital")
                }
            } else {
                Button(onClick = onDismiss) {
                    Text("OK")
                }
            }
        },
        dismissButton = {
            if (isLoggableVital) {
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
    )
}

@Composable
private fun AiHealthSummaryCard(
    state: AiHealthSummaryUiState,
    onRefresh: () -> Unit,
    onOpenSafetyAudit: () -> Unit,
    onOpenDoctorBrief: () -> Unit,
    onOpenLabExplainer: () -> Unit,
    modifier: Modifier = Modifier,
    onSelectScope: (AiSummaryScope, Long?) -> Unit = { _, _ -> }
) {
    OutlinedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_health_summary_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Row: AI Branding + Timestamp + Refresh Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = R.string.home_ai_summary_heading),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = state.lastAnalyzedTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.size(32.dp)
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(id = R.string.home_ai_refresh),
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Scope Selector Chips (Total Health vs Specific Report)
            if (state.availableReports.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.selectedScope == AiSummaryScope.TOTAL_HEALTH,
                        onClick = { onSelectScope(AiSummaryScope.TOTAL_HEALTH, null) },
                        label = { Text("Total Health") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    state.availableReports.forEach { report ->
                        val isSelected = state.selectedScope == AiSummaryScope.SPECIFIC_REPORT && state.selectedReportId == report.recordId
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectScope(AiSummaryScope.SPECIFIC_REPORT, report.recordId) },
                            label = { Text(report.title.take(18)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (report.isPrescription) Icons.Default.Medication else Icons.Default.Description,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            // Health Score & Stability Banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(id = R.string.home_ai_score_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${state.healthScore}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = " / 100",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                                    modifier = Modifier.padding(bottom = 3.dp)
                                )
                            }
                        }

                        // Status Pill Badge
                        val pillColor = when (state.statusTier) {
                            HealthStatusTier.OPTIMAL -> MaterialTheme.colorScheme.primary
                            HealthStatusTier.STABLE -> MaterialTheme.colorScheme.tertiary
                            HealthStatusTier.ATTENTION_NEEDED -> MaterialTheme.colorScheme.error
                        }
                        val pillText = when (state.statusTier) {
                            HealthStatusTier.OPTIMAL -> stringResource(id = R.string.home_ai_pill_optimal)
                            HealthStatusTier.STABLE -> stringResource(id = R.string.home_ai_pill_stable)
                            HealthStatusTier.ATTENTION_NEEDED -> stringResource(id = R.string.home_ai_pill_attention)
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = pillColor
                        ) {
                            Text(
                                text = pillText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // Medication Adherence Progress Bar
                    if (state.totalMedications > 0) {
                        val progress = state.takenMedications.toFloat() / state.totalMedications.toFloat()
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Today's Intake: ${state.takenMedications} of ${state.totalMedications} doses taken",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${(progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            )
                        }
                    }
                }
            }

            // Key Observations List
            if (state.insights.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(id = R.string.home_ai_sec_observations),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    state.insights.forEach { insight ->
                        AiInsightRow(insight = insight)
                    }
                }
            }

            // Action Care Guidance (if available)
            if (state.actionRecommendations.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(id = R.string.home_ai_sec_actions),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    state.actionRecommendations.forEach { rec ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            Text(
                                text = "• ",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = rec,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Interactive AI Action Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = onOpenSafetyAudit,
                    label = { Text(stringResource(id = R.string.home_ai_chip_interaction)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)
                    )
                )

                AssistChip(
                    onClick = onOpenDoctorBrief,
                    label = { Text(stringResource(id = R.string.home_ai_chip_brief)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.HealthAndSafety,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    )
                )

                AssistChip(
                    onClick = onOpenLabExplainer,
                    label = { Text(stringResource(id = R.string.home_ai_chip_explainer)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ShowChart,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                    )
                )
            }
        }
    }
}

@Composable
private fun AiInsightRow(
    insight: AiInsightItem,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            val (icon, iconTint) = when (insight.category) {
                AiInsightCategory.MEDICATION -> Pair(Icons.Default.Medication, MaterialTheme.colorScheme.primary)
                AiInsightCategory.LAB_VITAL -> Pair(Icons.AutoMirrored.Filled.ShowChart, MaterialTheme.colorScheme.tertiary)
                AiInsightCategory.ALLERGY_SAFETY -> Pair(Icons.Default.Shield, MaterialTheme.colorScheme.error)
                AiInsightCategory.CARE_ADVICE -> Pair(Icons.Default.Favorite, MaterialTheme.colorScheme.secondary)
            }

            Surface(
                shape = CircleShape,
                color = iconTint.copy(alpha = 0.15f),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = insight.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = insight.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LabExplainerItem(
    title: String,
    normalRange: String,
    meaning: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Target / Normal: $normalRange",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = meaning,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ExtractedInformationSection(
    extractedInfos: List<ExtractedMedicalInfo>,
    biomarkers: List<ParsedMedicalResult>,
    modifier: Modifier = Modifier
) {
    val outOfRangeBiomarkers = remember(biomarkers) {
        biomarkers.filter { it.isOutOfRange }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Science,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Out-of-Range Clinical Parameters",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (outOfRangeBiomarkers.isNotEmpty()) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = if (outOfRangeBiomarkers.isNotEmpty()) "${outOfRangeBiomarkers.size} Need Attention" else "All Normal ✓",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (outOfRangeBiomarkers.isNotEmpty()) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            val latestDoc = extractedInfos.maxByOrNull { it.updatedAtTimestamp }
            if (latestDoc != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Source: ${latestDoc.documentTitle} • ${latestDoc.reportDate ?: "Recent"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (outOfRangeBiomarkers.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (biomarkers.isEmpty()) "No extracted biomarkers recorded yet." else "All ${biomarkers.size} extracted biomarkers are within normal reference range.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    outOfRangeBiomarkers.forEach { biomarker ->
                        ExtractedBiomarkerRow(biomarker = biomarker)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExtractedBiomarkerRow(biomarker: ParsedMedicalResult) {
    val status = biomarker.status
    val statusColor = when (status) {
        BiomarkerStatus.CRITICAL_HIGH, BiomarkerStatus.CRITICAL_LOW -> androidx.compose.ui.graphics.Color(0xFFEF4444)
        BiomarkerStatus.HIGH, BiomarkerStatus.LOW, BiomarkerStatus.QUALITATIVE_ABNORMAL -> androidx.compose.ui.graphics.Color(0xFFF59E0B)
        BiomarkerStatus.NORMAL -> androidx.compose.ui.graphics.Color(0xFF10B981)
        else -> MaterialTheme.colorScheme.primary
    }

    val statusBadge = when (status) {
        BiomarkerStatus.CRITICAL_HIGH -> "CRIT ▲"
        BiomarkerStatus.CRITICAL_LOW -> "CRIT ▼"
        BiomarkerStatus.HIGH -> "HIGH ▲"
        BiomarkerStatus.LOW -> "LOW ▼"
        BiomarkerStatus.QUALITATIVE_ABNORMAL -> "ABN ⚠"
        BiomarkerStatus.NORMAL -> "NORM ✓"
        else -> ""
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            if (biomarker.isOutOfRange) 1.dp else 0.5.dp,
            if (biomarker.isOutOfRange) statusColor.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = biomarker.testName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (statusBadge.isNotEmpty()) {
                        Text(
                            text = statusBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = statusColor
                        )
                    }
                }
                if (biomarker.referenceRange.isNotBlank()) {
                    Text(
                        text = "Ref: ${biomarker.referenceRange}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${biomarker.value} ${biomarker.unit}".trim(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (biomarker.isOutOfRange) statusColor else MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun HomeMedicationItemRow(
    medication: PrescriptionMedicationEntity,
    onToggleTaken: () -> Unit,
    modifier: Modifier = Modifier
) {
    val guidance = remember(medication.name) { MedicationAdvisoryHelper.getGuidance(medication.name) }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_medication_row_${medication.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (medication.isTaken) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(
                            1.dp,
                            if (medication.isTaken) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                            else MaterialTheme.colorScheme.outlineVariant,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (medication.isTaken) Icons.Default.CheckCircle else Icons.Default.Medication,
                        contentDescription = null,
                        tint = if (medication.isTaken) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = medication.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (medication.isTaken) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f) else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = medication.dosage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            text = medication.timeSlot,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onToggleTaken,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (medication.isTaken) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (medication.isTaken) "Taken ✓" else "Take",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (guidance != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "💡 ${guidance.foodInstruction}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

