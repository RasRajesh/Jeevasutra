package com.example.abhayhealth.feature.doctorpack

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.abhayhealth.core.common.DefaultDispatcherProvider
import com.example.abhayhealth.core.common.DispatcherProvider
import com.example.abhayhealth.domain.model.AuthState
import com.example.abhayhealth.domain.model.FamilyMember
import com.example.abhayhealth.domain.model.PatientProfile
import com.example.abhayhealth.domain.repository.AuthRepository
import com.example.abhayhealth.domain.repository.FamilyMemberRepository
import com.example.abhayhealth.domain.repository.PatientProfileRepository
import com.example.abhayhealth.feature.medicines.MedicationDao
import com.example.abhayhealth.feature.medicines.PrescriptionMedicationEntity
import com.example.abhayhealth.feature.records.ExtractedMedicalInfo
import com.example.abhayhealth.feature.records.MedicalRecord
import com.example.abhayhealth.feature.records.MedicalRecordRepository
import com.example.abhayhealth.feature.vitals.VitalReadingEntity
import com.example.abhayhealth.feature.vitals.VitalReadingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class DoctorVisitPackUiState(
    val currentStep: Int = 1, // 1 = Select Reports & Vitals, 2 = Select Medicines, 3 = Doctor Questions, 4 = Preview & Approve
    val primaryAccountUid: String = "",
    val activeMemberId: String = FamilyMember.PRIMARY_MEMBER_ID,
    val familyMembers: List<FamilyMember> = emptyList(),
    val activeFamilyMember: FamilyMember? = null,
    val patientProfile: PatientProfile? = null,
    val availableReports: List<MedicalRecord> = emptyList(),
    val extractedInfoMap: Map<Long, ExtractedMedicalInfo> = emptyMap(),
    val selectedReportIds: Set<Long> = emptySet(),
    val availableMedications: List<PrescriptionMedicationEntity> = emptyList(),
    val selectedMedicationIds: Set<String> = emptySet(),
    val availableVitals: List<VitalReadingEntity> = emptyList(),
    val selectedVitalIds: Set<Long> = emptySet(),
    val doctorQuestions: List<String> = emptyList(),
    val userNotes: String = "",
    val isPatientApproved: Boolean = true,
    val isGeneratingPdf: Boolean = false,
    val generatedPdfFile: File? = null,
    val errorMessage: String? = null
)

class DoctorVisitPackViewModel(
    private val medicalRecordRepository: MedicalRecordRepository?,
    private val medicationDao: MedicationDao?,
    private val vitalReadingRepository: VitalReadingRepository?,
    private val patientProfileRepository: PatientProfileRepository?,
    private val familyMemberRepository: FamilyMemberRepository?,
    private val authRepository: AuthRepository?,
    private val firestoreHealthRepository: com.example.abhayhealth.data.remote.FirestoreHealthRepository? = null,
    private val dispatcherProvider: DispatcherProvider = DefaultDispatcherProvider()
) : ViewModel() {

    private val _uiState = MutableStateFlow(DoctorVisitPackUiState())
    val uiState: StateFlow<DoctorVisitPackUiState> = _uiState.asStateFlow()

    init {
        observeData()
    }

    private fun observeData() {
        viewModelScope.launch(dispatcherProvider.main) {
            val authFlow = authRepository?.authState ?: MutableStateFlow(AuthState.Initial)
            authFlow.collectLatest { authState ->
                val primaryUid = if (authState is AuthState.Authenticated) {
                    authState.user.uid
                } else {
                    authRepository?.currentUser?.uid?.ifBlank { null }
                }

                if (primaryUid.isNullOrBlank()) {
                    _uiState.value = DoctorVisitPackUiState()
                    return@collectLatest
                }

                val membersRepo = familyMemberRepository ?: return@collectLatest

                combine(
                    membersRepo.getAllFamilyMembers(primaryUid),
                    membersRepo.activeMemberId
                ) { members, activeId ->
                    Pair(members, activeId)
                }.collectLatest { (members, activeId) ->
                    val activeMember = members.firstOrNull { it.id == activeId }
                        ?: members.firstOrNull { it.isPrimary }
                    val effectiveUid = activeMember?.effectiveAccountUid ?: primaryUid

                    _uiState.value = _uiState.value.copy(
                        primaryAccountUid = primaryUid,
                        activeMemberId = activeId,
                        familyMembers = members,
                        activeFamilyMember = activeMember
                    )

                    loadMemberData(primaryUid, effectiveUid)
                }
            }
        }
    }

    private suspend fun loadMemberData(primaryUid: String, effectiveUid: String) = withContext(dispatcherProvider.io) {
        val profile = patientProfileRepository?.getProfile(effectiveUid)?.firstOrNull()
        val reports = medicalRecordRepository?.getRecords(effectiveUid)?.firstOrNull() ?: emptyList()
        val extractedList = medicalRecordRepository?.getAllExtractedInfo(effectiveUid)?.firstOrNull() ?: emptyList()
        val extractedMap = extractedList.associateBy { it.recordId }
        val meds = medicationDao?.getMedicationsByAccount(effectiveUid)?.firstOrNull() ?: emptyList()
        val vitals = vitalReadingRepository?.getAllReadings(effectiveUid)?.firstOrNull() ?: emptyList()

        withContext(dispatcherProvider.main) {
            _uiState.value = _uiState.value.copy(
                patientProfile = profile,
                availableReports = reports,
                extractedInfoMap = extractedMap,
                selectedReportIds = reports.map { it.id }.toSet(), // Default select all recent
                availableMedications = meds,
                selectedMedicationIds = meds.map { it.id }.toSet(),
                availableVitals = vitals,
                selectedVitalIds = vitals.map { it.id }.toSet()
            )
        }
    }

    fun switchFamilyMember(memberId: String) {
        familyMemberRepository?.switchActiveMember(memberId)
    }

    fun toggleReportSelection(reportId: Long) {
        val current = _uiState.value.selectedReportIds.toMutableSet()
        if (current.contains(reportId)) current.remove(reportId) else current.add(reportId)
        _uiState.value = _uiState.value.copy(selectedReportIds = current)
    }

    fun toggleMedicationSelection(medId: String) {
        val current = _uiState.value.selectedMedicationIds.toMutableSet()
        if (current.contains(medId)) current.remove(medId) else current.add(medId)
        _uiState.value = _uiState.value.copy(selectedMedicationIds = current)
    }

    fun toggleVitalSelection(vitalId: Long) {
        val current = _uiState.value.selectedVitalIds.toMutableSet()
        if (current.contains(vitalId)) current.remove(vitalId) else current.add(vitalId)
        _uiState.value = _uiState.value.copy(selectedVitalIds = current)
    }

    fun addDoctorQuestion(question: String) {
        if (question.isBlank()) return
        val list = _uiState.value.doctorQuestions.toMutableList()
        list.add(question.trim())
        _uiState.value = _uiState.value.copy(doctorQuestions = list)
    }

    fun removeDoctorQuestion(index: Int) {
        val list = _uiState.value.doctorQuestions.toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            _uiState.value = _uiState.value.copy(doctorQuestions = list)
        }
    }

    fun setUserNotes(notes: String) {
        _uiState.value = _uiState.value.copy(userNotes = notes)
    }

    fun setPatientApproved(approved: Boolean) {
        _uiState.value = _uiState.value.copy(isPatientApproved = approved)
    }

    fun nextStep() {
        val next = (_uiState.value.currentStep + 1).coerceAtMost(4)
        _uiState.value = _uiState.value.copy(currentStep = next)
    }

    fun previousStep() {
        val prev = (_uiState.value.currentStep - 1).coerceAtLeast(1)
        _uiState.value = _uiState.value.copy(currentStep = prev)
    }

    fun setStep(step: Int) {
        _uiState.value = _uiState.value.copy(currentStep = step.coerceIn(1, 4))
    }

    fun generatePdf(context: Context) {
        if (_uiState.value.isGeneratingPdf) return

        viewModelScope.launch(dispatcherProvider.main) {
            _uiState.value = _uiState.value.copy(isGeneratingPdf = true, errorMessage = null)

            val state = _uiState.value
            val selectedReports = state.availableReports.filter { state.selectedReportIds.contains(it.id) }.ifEmpty { state.availableReports }
            val selectedMeds = state.availableMedications.filter { state.selectedMedicationIds.contains(it.id) }.ifEmpty { state.availableMedications }
            val selectedVitals = state.availableVitals.filter { state.selectedVitalIds.contains(it.id) }.ifEmpty { state.availableVitals }

            val packData = DoctorVisitPackData(
                patientProfile = state.patientProfile,
                familyMember = state.activeFamilyMember,
                selectedReports = selectedReports,
                extractedInfoMap = state.extractedInfoMap,
                activeMedications = selectedMeds,
                selectedVitals = selectedVitals,
                doctorQuestions = state.doctorQuestions,
                userNotes = state.userNotes
            )

            val outputFile = File(context.cacheDir, "Doctor_Visit_Pack_${System.currentTimeMillis()}.pdf")

            val file = withContext(dispatcherProvider.io) {
                try {
                    val generator = DoctorVisitPackPdfGenerator(context)
                    generator.generatePdf(packData, outputFile)
                } catch (e: Exception) {
                    null
                }
            }

            if (file != null && file.exists()) {
                _uiState.value = _uiState.value.copy(isGeneratingPdf = false, generatedPdfFile = file)
            } else {
                _uiState.value = _uiState.value.copy(isGeneratingPdf = false, errorMessage = "Failed to generate Doctor Visit Pack PDF.")
            }
        }
    }
}
