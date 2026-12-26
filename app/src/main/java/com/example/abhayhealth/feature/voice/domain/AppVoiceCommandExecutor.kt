package com.example.abhayhealth.feature.voice.domain

import com.example.abhayhealth.domain.repository.UserPreferencesRepository
import com.example.abhayhealth.feature.medicines.MedicationDao
import com.example.abhayhealth.feature.medicines.PrescriptionMedicationEntity
import com.example.abhayhealth.feature.vitals.VitalReadingRepository
import kotlinx.coroutines.flow.firstOrNull

/**
 * Voice Command Execution Result wrapper containing user message & TTS spoken confirmation.
 */
data class VoiceExecutionResult(
    val handled: Boolean,
    val spokenConfirmation: String,
    val targetNavigationRoute: String? = null
)

class AppVoiceCommandExecutor(
    private val medicationDao: MedicationDao? = null,
    private val vitalReadingRepository: VitalReadingRepository? = null,
    private val userPreferencesRepository: UserPreferencesRepository? = null
) {

    suspend fun executeCommand(
        command: AppVoiceCommand,
        accountUid: String,
        isTelugu: Boolean
    ): VoiceExecutionResult {
        return when (command) {
            is AppVoiceCommand.AddMedication -> {
                if (medicationDao != null && accountUid.isNotBlank()) {
                    val entity = PrescriptionMedicationEntity(
                        accountUid = accountUid,
                        name = command.name,
                        dosage = command.dosage,
                        timeSlot = command.timeSlot
                    )
                    medicationDao.insertOrUpdate(entity)
                    val confirm = if (isTelugu) {
                        "✅ ${command.name} (${command.dosage}) మందు మీ రోజువారీ పట్టికలో జోడించబడింది."
                    } else {
                        "✅ ${command.name} ${command.dosage} added to your daily prescription schedule."
                    }
                    VoiceExecutionResult(handled = true, spokenConfirmation = confirm)
                } else {
                    VoiceExecutionResult(handled = false, spokenConfirmation = "")
                }
            }

            is AppVoiceCommand.SwitchLanguage -> {
                userPreferencesRepository?.setAppLanguage(command.targetLanguage)
                val confirm = if (command.targetLanguage == "Telugu") {
                    "✅ JeevaSutra భాష తెలుగులోకి మార్చబడింది."
                } else {
                    "✅ App language switched to English."
                }
                VoiceExecutionResult(handled = true, spokenConfirmation = confirm)
            }

            is AppVoiceCommand.QueryVital -> {
                val vitals = vitalReadingRepository?.getAllReadings(accountUid)?.firstOrNull() ?: emptyList()
                val confirm = when (command.metricName) {
                    "BLOOD_PRESSURE" -> {
                        val bp = vitals.firstOrNull { it.type.contains("PRESSURE") }
                        if (bp != null) {
                            if (isTelugu) "మీ చివరి రక్తపోటు: ${bp.systolic?.toInt()}/${bp.diastolic?.toInt()} mmHg"
                            else "Your latest Blood Pressure reading is ${bp.systolic?.toInt()}/${bp.diastolic?.toInt()} mmHg."
                        } else {
                            if (isTelugu) "రక్తపోటు రీడింగ్స్ ఇంకా నమోదు కాలేదు." else "No Blood Pressure readings found in your health vault."
                        }
                    }
                    "HEART_RATE" -> {
                        val hr = vitals.firstOrNull { it.type.contains("HEART") }
                        val bpm = hr?.heartRateBpm ?: hr?.systolic
                        if (bpm != null) {
                            if (isTelugu) "మీ చివరి గుండె స్పందన: ${bpm.toInt()} BPM"
                            else "Your latest Heart Rate reading is ${bpm.toInt()} BPM."
                        } else {
                            if (isTelugu) "గుండె స్పందన రీడింగ్స్ ఇంకా నమోదు కాలేదు." else "No Heart Rate readings found in your records."
                        }
                    }
                    "OXYGEN_SATURATION" -> {
                        val spo2 = vitals.firstOrNull { it.type.contains("OXYGEN") || it.spo2Percent != null }
                        if (spo2?.spo2Percent != null) {
                            if (isTelugu) "మీ చివరి ఆక్సిజన్ స్థాయి (SpO₂): ${spo2.spo2Percent.toInt()}%"
                            else "Your latest Blood Oxygen (SpO₂) reading is ${spo2.spo2Percent.toInt()}%."
                        } else {
                            if (isTelugu) "SpO₂ రీడింగ్స్ ఇంకా నమోదు కాలేదు." else "No SpO₂ readings recorded yet."
                        }
                    }
                    else -> {
                        val sugar = vitals.firstOrNull { it.type.contains("GLUCOSE") }
                        if (sugar?.glucoseMgDl != null) {
                            if (isTelugu) "మీ చివరి గ్లూకోజ్ రీడింగ్: ${sugar.glucoseMgDl.toInt()} mg/dL"
                            else "Your latest Blood Glucose reading is ${sugar.glucoseMgDl.toInt()} mg/dL."
                        } else {
                            if (isTelugu) "గ్లూకోజ్ రీడింగ్స్ నమోదు కాలేదు." else "No Blood Glucose readings recorded yet."
                        }
                    }
                }
                VoiceExecutionResult(handled = true, spokenConfirmation = confirm)
            }

            is AppVoiceCommand.HeartCheck -> {
                val confirm = if (isTelugu) "❤️ కెమెరా PPG గుండె స్పందన తనిఖీ తెరుస్తోంది..." else "❤️ Opening 8-Second Camera PPG Heart Check..."
                VoiceExecutionResult(handled = true, spokenConfirmation = confirm, targetNavigationRoute = "heart_check")
            }

            is AppVoiceCommand.ScanReport -> {
                val confirm = if (isTelugu) "📄 ల్యాబ్ రిపోర్ట్ స్కాన్ తెరుస్తోంది..." else "📄 Opening Medical Report OCR Scanner..."
                VoiceExecutionResult(handled = true, spokenConfirmation = confirm, targetNavigationRoute = "scan_report")
            }

            is AppVoiceCommand.DoctorVisitPack -> {
                val confirm = if (isTelugu) "🏥 డాక్టర్ విజిట్ ప్యాక్ తయారీ తెరుస్తోంది..." else "🏥 Opening Doctor Visit Pack A4 PDF Wizard..."
                VoiceExecutionResult(handled = true, spokenConfirmation = confirm, targetNavigationRoute = "doctor_visit_pack")
            }

            is AppVoiceCommand.VisualCheck -> {
                val catName = command.category.displayName
                val confirm = if (isTelugu) "👁️ $catName దృశ్య తనిఖీ తెరుస్తోంది..." else "👁️ Opening Visual Health Check for $catName..."
                VoiceExecutionResult(handled = true, spokenConfirmation = confirm, targetNavigationRoute = "visual_health")
            }

            is AppVoiceCommand.NavigateTab -> {
                if (command.tabRoute == "connected_health") {
                    val confirm = if (isTelugu) "📲 హెల్త్ కనెక్ట్ డాష్‌బోర్డ్ తెరుస్తోంది..." else "📲 Opening Health Connect Telemetry Dashboard..."
                    VoiceExecutionResult(handled = true, spokenConfirmation = confirm, targetNavigationRoute = "connected_health")
                } else {
                    VoiceExecutionResult(handled = false, spokenConfirmation = "")
                }
            }

            else -> VoiceExecutionResult(handled = false, spokenConfirmation = "")
        }
    }
}
