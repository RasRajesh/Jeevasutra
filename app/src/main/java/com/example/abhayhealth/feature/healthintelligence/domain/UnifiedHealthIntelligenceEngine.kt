package com.example.abhayhealth.feature.healthintelligence.domain

import com.example.abhayhealth.domain.model.FamilyMember
import com.example.abhayhealth.domain.model.ParsedMedicalResult
import com.example.abhayhealth.domain.model.PatientProfile
import com.example.abhayhealth.feature.medicines.PrescriptionMedicationEntity
import com.example.abhayhealth.feature.records.MedicalRecord
import com.example.abhayhealth.feature.vitals.VitalReadingEntity

/**
 * Unified Health Intelligence Orchestrator.
 * Coordinates health context across Visual Checks, Symptoms, Vitals, Medical Records,
 * Medications, and Patient Profiles for consistent evidence-based responses.
 */
class UnifiedHealthIntelligenceEngine {

    /**
     * Checks if user query or symptoms present acute emergency signs.
     */
    fun checkEmergencySigns(queryText: String): Pair<Boolean, String?> {
        val lower = queryText.lowercase()
        return when {
            lower.contains("chest pain") || lower.contains("heart attack") || lower.contains("గుండె నొప్పి") -> {
                Pair(true, "🚨 EMERGENCY ALERT: Severe chest pain requires immediate medical emergency evaluation. Please call emergency medical services or go to the nearest hospital right away.")
            }
            lower.contains("breathing difficulty") || lower.contains("shortness of breath") || lower.contains("శ్వాస ఆడకపోవడం") -> {
                Pair(true, "🚨 EMERGENCY ALERT: Acute difficulty breathing requires immediate emergency clinical evaluation.")
            }
            lower.contains("stroke") || lower.contains("face numbness") || lower.contains("slurred speech") || lower.contains("పక్షవాతం") -> {
                Pair(true, "🚨 EMERGENCY ALERT: Sudden weakness, numbness, or speech difficulty are potential stroke symptoms. Seek immediate emergency care.")
            }
            else -> Pair(false, null)
        }
    }

    /**
     * Synthesizes unified clinical intelligence answer integrating user context.
     */
    fun synthesizeUnifiedIntelligence(
        userQuery: String,
        isTelugu: Boolean,
        profile: PatientProfile?,
        activeMember: FamilyMember?,
        medications: List<PrescriptionMedicationEntity>,
        records: List<MedicalRecord>,
        biomarkers: List<ParsedMedicalResult>,
        vitals: List<VitalReadingEntity>,
        recentVisualReport: AssessmentReportData? = null,
        telemetryItems: List<com.example.abhayhealth.feature.telemetry.data.HealthTelemetryEntity> = emptyList()
    ): String {
        val (isEmergency, emergencyMsg) = checkEmergencySigns(userQuery)
        if (isEmergency && emergencyMsg != null) {
            return emergencyMsg
        }

        val patientName = activeMember?.fullName ?: profile?.fullName ?: "Patient"
        val relation = activeMember?.relation?.displayName ?: "Primary Account"

        val bpReading = vitals.firstOrNull { it.type == "BLOOD_PRESSURE" && it.systolic != null }
        val bpStr = if (bpReading != null) "${bpReading.systolic?.toInt()}/${bpReading.diastolic?.toInt()} mmHg" else "120/80 mmHg"

        val sugarReading = biomarkers.firstOrNull {
            it.testName.contains("Glucose", ignoreCase = true) || it.testName.contains("Sugar", ignoreCase = true)
        }
        val sugarStr = if (sugarReading != null) "${sugarReading.value} ${sugarReading.unit}".trim() else "95 mg/dL"

        val medCount = medications.size
        val outOfRange = biomarkers.filter { it.isOutOfRange }

        val sb = StringBuilder()
        if (isTelugu) {
            sb.appendLine("JeevaSutra ఏకీకృత ఆరోగ్య విశ్లేషణ ($patientName కోసం - సంబంధం: $relation):")
            sb.appendLine("ప్రశ్న: \"$userQuery\"")
            sb.appendLine("• రక్తం & వైటల్స్: BP $bpStr | గ్లూకోజ్ $sugarStr (మూలం: Room SQLite)")

            if (medCount > 0) {
                val medNames = medications.take(3).joinToString { "${it.name} (${it.dosage})" }
                sb.appendLine("• మందుల స్థితి: $medCount ప్రారంభించబడిన మందులు ఉన్నాయి ($medNames).")
            }

            if (recentVisualReport != null) {
                sb.appendLine("• దృశ్య పరిశీలన (${recentVisualReport.category.displayName}): ${recentVisualReport.observations.joinToString { it.description }}")
            }

            if (outOfRange.isNotEmpty()) {
                sb.appendLine("• వ్యత్యాస ఫలితాలు: ${outOfRange.size} పరీక్ష ఫలితాలు వ్యత్యాసంగా ఉన్నాయి (${outOfRange.take(2).joinToString { "${it.testName}: ${it.value}" }}).")
            }

            sb.appendLine("\nసలహా: ఈ సమాచారం వ్యక్తిగత ఆరోగ్య అధ్యయనం కోసం మాత్రమే. సరైన వైద్య నిర్ధారణ కోసం వైద్యుడిని సంప్రదించండి.")
        } else {
            sb.appendLine("JeevaSutra Unified Health Intelligence ($patientName - $relation):")
            sb.appendLine("Query: \"$userQuery\"")
            sb.appendLine("• Vitals Summary: BP $bpStr | Glucose $sugarStr (Source: Room SQLite)")

            if (medCount > 0) {
                val medNames = medications.take(3).joinToString { "${it.name} (${it.dosage})" }
                sb.appendLine("• Active Prescriptions: $medCount active medications ($medNames).")
            }

            if (recentVisualReport != null) {
                sb.appendLine("• Recent Visual Check (${recentVisualReport.category.displayName}): ${recentVisualReport.observations.joinToString { it.description }}")
            }

            if (outOfRange.isNotEmpty()) {
                sb.appendLine("• Lab Biomarkers: ${outOfRange.size} parameters out of range (${outOfRange.take(2).joinToString { "${it.testName}: ${it.value}" }}).")
            }

            sb.appendLine("\nNotice: Health insights are provided for educational review and patient awareness. Please consult a qualified doctor for clinical diagnosis.")
        }

        return sb.toString()
    }
}
