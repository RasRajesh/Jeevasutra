package com.example.abhayhealth.feature.family

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.abhayhealth.core.common.DefaultDispatcherProvider
import com.example.abhayhealth.core.common.DispatcherProvider
import com.example.abhayhealth.data.remote.FirestoreHealthRepository
import com.example.abhayhealth.domain.model.AuthState
import com.example.abhayhealth.domain.model.FamilyMember
import com.example.abhayhealth.domain.model.FamilyRelation
import com.example.abhayhealth.domain.model.PatientProfile
import com.example.abhayhealth.domain.repository.AuthRepository
import com.example.abhayhealth.domain.repository.FamilyMemberRepository
import com.example.abhayhealth.domain.repository.PatientProfileRepository
import com.example.abhayhealth.feature.medicines.MedicationDao
import com.example.abhayhealth.feature.medicines.PrescriptionMedicationEntity
import com.example.abhayhealth.feature.vitals.VitalReadingEntity
import com.example.abhayhealth.feature.vitals.VitalReadingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Item representing a scheduled medication for a family member.
 */
data class FamilyMedicationItem(
    val medication: PrescriptionMedicationEntity,
    val memberName: String,
    val memberRelation: FamilyRelation,
    val memberId: String
)

/**
 * Item representing a vital reading for a family member.
 */
data class FamilyVitalItem(
    val vital: VitalReadingEntity,
    val memberName: String,
    val memberRelation: FamilyRelation,
    val memberId: String
)

/**
 * Overall Family Healthcare Dashboard UI State.
 */
data class FamilyHealthcareUiState(
    val primaryAccountUid: String = "",
    val familyMembers: List<FamilyMember> = emptyList(),
    val activeMemberId: String = FamilyMember.PRIMARY_MEMBER_ID,
    val familyMedications: List<FamilyMedicationItem> = emptyList(),
    val familyVitals: List<FamilyVitalItem> = emptyList(),
    val overallFamilyScore: Int = 92,
    val totalActivePrescriptions: Int = 0,
    val pendingDosesToday: Int = 0,
    val isLoading: Boolean = false
)

class FamilyHealthcareViewModel(
    private val familyMemberRepository: FamilyMemberRepository,
    private val authRepository: AuthRepository?,
    private val medicationDao: MedicationDao?,
    private val vitalReadingRepository: VitalReadingRepository?,
    private val firestoreHealthRepository: FirestoreHealthRepository?,
    private val patientProfileRepository: PatientProfileRepository? = null,
    private val dispatcherProvider: DispatcherProvider = DefaultDispatcherProvider()
) : ViewModel() {

    private val _uiState = MutableStateFlow(FamilyHealthcareUiState())
    val uiState: StateFlow<FamilyHealthcareUiState> = _uiState.asStateFlow()

    private val _showAddEditMemberDialog = MutableStateFlow(false)
    val showAddEditMemberDialog: StateFlow<Boolean> = _showAddEditMemberDialog.asStateFlow()

    private val _editingMember = MutableStateFlow<FamilyMember?>(null)
    val editingMember: StateFlow<FamilyMember?> = _editingMember.asStateFlow()

    init {
        observeFamilyData()
    }

    private fun observeFamilyData() {
        viewModelScope.launch(dispatcherProvider.main) {
            val authFlow = authRepository?.authState ?: MutableStateFlow(AuthState.Initial)
            authFlow.collectLatest { authState ->
                val primaryUid = if (authState is AuthState.Authenticated) {
                    authState.user.uid
                } else {
                    authRepository?.currentUser?.uid?.ifBlank { null }
                }

                if (primaryUid.isNullOrBlank()) {
                    _uiState.value = FamilyHealthcareUiState()
                    return@collectLatest
                }

                combine(
                    familyMemberRepository.getAllFamilyMembers(primaryUid),
                    familyMemberRepository.activeMemberId
                ) { members, activeId ->
                    Pair(members, activeId)
                }.collectLatest { (members, activeId) ->
                    _uiState.value = _uiState.value.copy(
                        primaryAccountUid = primaryUid,
                        familyMembers = members,
                        activeMemberId = activeId,
                        isLoading = true
                    )

                    aggregateFamilyMetrics(primaryUid, members, activeId)
                }
            }
        }
    }

    private suspend fun aggregateFamilyMetrics(
        primaryUid: String,
        members: List<FamilyMember>,
        activeId: String
    ) = withContext(dispatcherProvider.io) {
        val familyMedsList = mutableListOf<FamilyMedicationItem>()
        val familyVitalsList = mutableListOf<FamilyVitalItem>()

        members.forEach { member ->
            val effectiveUid = member.effectiveAccountUid
            
            // Query medications
            val meds = medicationDao?.getMedicationsByAccount(effectiveUid)?.first() ?: emptyList()
            meds.forEach { med ->
                familyMedsList.add(
                    FamilyMedicationItem(
                        medication = med,
                        memberName = member.fullName,
                        memberRelation = member.relation,
                        memberId = member.id
                    )
                )
            }

            // Query vitals
            val vitals = vitalReadingRepository?.getAllReadings(effectiveUid)?.first() ?: emptyList()
            vitals.take(5).forEach { vital ->
                familyVitalsList.add(
                    FamilyVitalItem(
                        vital = vital,
                        memberName = member.fullName,
                        memberRelation = member.relation,
                        memberId = member.id
                    )
                )
            }
        }

        val sortedMeds = familyMedsList.sortedBy { it.medication.isTaken }
        val sortedVitals = familyVitalsList.sortedByDescending { it.vital.timestamp }
        val totalMeds = familyMedsList.size
        val pendingMeds = familyMedsList.count { !it.medication.isTaken }

        var familyScore = 94 - (pendingMeds * 3)
        if (members.size > 1) familyScore += 3
        familyScore = familyScore.coerceIn(60, 98)

        withContext(dispatcherProvider.main) {
            _uiState.value = _uiState.value.copy(
                primaryAccountUid = primaryUid,
                familyMembers = members,
                activeMemberId = activeId,
                familyMedications = sortedMeds,
                familyVitals = sortedVitals,
                overallFamilyScore = familyScore,
                totalActivePrescriptions = totalMeds,
                pendingDosesToday = pendingMeds,
                isLoading = false
            )
        }
    }

    fun switchActiveMember(memberId: String) {
        familyMemberRepository.switchActiveMember(memberId)
    }

    fun openAddMemberDialog() {
        _editingMember.value = null
        _showAddEditMemberDialog.value = true
    }

    fun openEditMemberDialog(member: FamilyMember) {
        _editingMember.value = member
        _showAddEditMemberDialog.value = true
    }

    fun closeAddEditDialog() {
        _showAddEditMemberDialog.value = false
        _editingMember.value = null
    }

    fun saveFamilyMember(
        fullName: String,
        relation: FamilyRelation,
        gender: String?,
        ageOrDob: String?,
        bloodGroup: String?,
        allergies: String?,
        chronicConditions: String?,
        emergencyPhone: String?
    ) {
        viewModelScope.launch(dispatcherProvider.main) {
            val primaryUid = _uiState.value.primaryAccountUid.ifBlank {
                authRepository?.currentUser?.uid?.ifBlank { null } ?: return@launch
            }

            val existing = _editingMember.value
            val newMember = FamilyMember(
                id = existing?.id ?: "fm_${System.currentTimeMillis()}",
                primaryAccountUid = primaryUid,
                fullName = fullName.trim().ifBlank { "Family Member" },
                relation = relation,
                gender = gender?.trim()?.ifBlank { null },
                dateOfBirthOrAge = ageOrDob?.trim()?.ifBlank { null },
                bloodGroup = bloodGroup?.trim()?.ifBlank { null },
                allergies = allergies?.trim()?.ifBlank { null },
                chronicConditions = chronicConditions?.trim()?.ifBlank { null },
                emergencyContactPhone = emergencyPhone?.trim()?.ifBlank { null },
                isPrimary = (relation == FamilyRelation.SELF)
            )

            withContext(dispatcherProvider.io) {
                familyMemberRepository.saveFamilyMember(newMember)
                val familyProfile = PatientProfile(
                    accountUid = newMember.effectiveAccountUid,
                    fullName = newMember.fullName,
                    gender = newMember.gender,
                    dateOfBirth = newMember.dateOfBirthOrAge,
                    bloodGroup = newMember.bloodGroup,
                    allergies = newMember.allergies,
                    healthConditions = newMember.chronicConditions,
                    emergencyContactPhone = newMember.emergencyContactPhone
                )
                patientProfileRepository?.saveProfile(familyProfile)
            }

            closeAddEditDialog()
        }
    }

    fun deleteFamilyMember(memberId: String) {
        viewModelScope.launch(dispatcherProvider.main) {
            val primaryUid = _uiState.value.primaryAccountUid
            if (primaryUid.isNotBlank()) {
                withContext(dispatcherProvider.io) {
                    familyMemberRepository.deleteFamilyMember(primaryUid, memberId)
                }
            }
        }
    }
}
