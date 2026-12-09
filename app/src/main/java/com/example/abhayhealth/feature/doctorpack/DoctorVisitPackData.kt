package com.example.abhayhealth.feature.doctorpack

import com.example.abhayhealth.domain.model.FamilyMember
import com.example.abhayhealth.domain.model.PatientProfile
import com.example.abhayhealth.feature.medicines.PrescriptionMedicationEntity
import com.example.abhayhealth.feature.records.ExtractedMedicalInfo
import com.example.abhayhealth.feature.records.MedicalRecord
import com.example.abhayhealth.feature.vitals.VitalReadingEntity

/**
 * Domain data model representing a curated, user-approved Doctor Visit Pack summary.
 */
data class DoctorVisitPackData(
    val patientProfile: PatientProfile?,
    val familyMember: FamilyMember?,
    val selectedReports: List<MedicalRecord> = emptyList(),
    val extractedInfoMap: Map<Long, ExtractedMedicalInfo> = emptyMap(),
    val activeMedications: List<PrescriptionMedicationEntity> = emptyList(),
    val selectedVitals: List<VitalReadingEntity> = emptyList(),
    val doctorQuestions: List<String> = emptyList(),
    val userNotes: String = "",
    val generatedAt: Long = System.currentTimeMillis()
)
