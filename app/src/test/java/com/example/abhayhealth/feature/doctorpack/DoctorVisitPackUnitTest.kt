package com.example.abhayhealth.feature.doctorpack

import com.example.abhayhealth.domain.model.FamilyMember
import com.example.abhayhealth.domain.model.FamilyRelation
import com.example.abhayhealth.domain.model.PatientProfile
import com.example.abhayhealth.feature.medicines.PrescriptionMedicationEntity
import com.example.abhayhealth.feature.records.MedicalRecord
import com.example.abhayhealth.feature.vitals.VitalReadingEntity
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DoctorVisitPackUnitTest {

    @Test
    fun doctorVisitPackData_defaultInitialization_isCorrect() {
        val pack = DoctorVisitPackData(
            patientProfile = null,
            familyMember = null
        )

        assertThat(pack.selectedReports).isEmpty()
        assertThat(pack.activeMedications).isEmpty()
        assertThat(pack.selectedVitals).isEmpty()
        assertThat(pack.doctorQuestions).isEmpty()
        assertThat(pack.userNotes).isEmpty()
        assertThat(pack.generatedAt).isGreaterThan(0L)
    }

    @Test
    fun doctorVisitPackData_populatesCorrectly() {
        val profile = PatientProfile(
            accountUid = "test_user_123",
            fullName = "John Doe",
            bloodGroup = "O+",
            allergies = "Penicillin"
        )
        val member = FamilyMember.createPrimary("test_user_123", "John Doe")

        val med = PrescriptionMedicationEntity(
            id = "med_1",
            accountUid = "test_user_123",
            name = "Metformin",
            dosage = "500mg",
            timeSlot = "MORNING"
        )

        val report = MedicalRecord(
            id = 101L,
            accountUid = "test_user_123",
            title = "Blood Glucose Test",
            category = "LABS",
            recordDate = System.currentTimeMillis()
        )

        val vital = VitalReadingEntity(
            id = 201L,
            accountUid = "test_user_123",
            type = "BLOOD_PRESSURE",
            systolic = 120.0,
            diastolic = 80.0
        )

        val questions = listOf("Can I reduce my dosage?", "Is my blood pressure optimal?")

        val pack = DoctorVisitPackData(
            patientProfile = profile,
            familyMember = member,
            selectedReports = listOf(report),
            activeMedications = listOf(med),
            selectedVitals = listOf(vital),
            doctorQuestions = questions
        )

        assertThat(pack.patientProfile?.fullName).isEqualTo("John Doe")
        assertThat(pack.familyMember?.relation).isEqualTo(FamilyRelation.SELF)
        assertThat(pack.selectedReports).hasSize(1)
        assertThat(pack.activeMedications).hasSize(1)
        assertThat(pack.selectedVitals).hasSize(1)
        assertThat(pack.doctorQuestions).hasSize(2)
    }
}
