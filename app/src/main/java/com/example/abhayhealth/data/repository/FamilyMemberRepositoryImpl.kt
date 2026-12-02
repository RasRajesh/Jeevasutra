package com.example.abhayhealth.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.abhayhealth.core.storage.datastore.dataStore
import com.example.abhayhealth.domain.model.FamilyMember
import com.example.abhayhealth.domain.model.FamilyRelation
import com.example.abhayhealth.domain.repository.FamilyMemberRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class FamilyMemberRepositoryImpl(
    private val context: Context
) : FamilyMemberRepository {

    private val _activeMemberId = MutableStateFlow(FamilyMember.PRIMARY_MEMBER_ID)
    override val activeMemberId: StateFlow<String> = _activeMemberId.asStateFlow()

    private fun getFamilyKey(primaryAccountUid: String) =
        stringPreferencesKey("family_members_list_$primaryAccountUid")

    override fun switchActiveMember(memberId: String) {
        _activeMemberId.value = memberId.ifBlank { FamilyMember.PRIMARY_MEMBER_ID }
    }

    override fun getAllFamilyMembers(primaryAccountUid: String): Flow<List<FamilyMember>> {
        val key = getFamilyKey(primaryAccountUid)
        return context.dataStore.data.map { prefs ->
            val serialized = prefs[key]
            val members = if (!serialized.isNullOrBlank()) {
                deserializeFamilyMembers(serialized, primaryAccountUid)
            } else {
                emptyList()
            }
            
            // Ensure Primary Member always exists in the roster
            if (members.none { it.isPrimary || it.id == FamilyMember.PRIMARY_MEMBER_ID }) {
                val primaryMember = FamilyMember.createPrimary(primaryAccountUid, "Primary Account")
                listOf(primaryMember) + members
            } else {
                members
            }
        }
    }

    override fun getActiveMember(primaryAccountUid: String): Flow<FamilyMember> {
        return getAllFamilyMembers(primaryAccountUid).map { members ->
            val currentId = _activeMemberId.value
            members.firstOrNull { it.id == currentId }
                ?: members.firstOrNull { it.isPrimary }
                ?: FamilyMember.createPrimary(primaryAccountUid, "Primary Account")
        }
    }

    override suspend fun saveFamilyMember(member: FamilyMember) {
        val key = getFamilyKey(member.primaryAccountUid)
        val currentMembers = getAllFamilyMembers(member.primaryAccountUid).first().toMutableList()
        
        val index = currentMembers.indexOfFirst { it.id == member.id }
        if (index >= 0) {
            currentMembers[index] = member
        } else {
            currentMembers.add(member)
        }

        val serialized = serializeFamilyMembers(currentMembers)
        context.dataStore.edit { prefs ->
            prefs[key] = serialized
        }
    }

    override suspend fun deleteFamilyMember(primaryAccountUid: String, memberId: String) {
        if (memberId == FamilyMember.PRIMARY_MEMBER_ID) return // Primary member cannot be deleted
        
        val key = getFamilyKey(primaryAccountUid)
        val currentMembers = getAllFamilyMembers(primaryAccountUid).first().filterNot { it.id == memberId }

        val serialized = serializeFamilyMembers(currentMembers)
        context.dataStore.edit { prefs ->
            prefs[key] = serialized
        }

        if (_activeMemberId.value == memberId) {
            _activeMemberId.value = FamilyMember.PRIMARY_MEMBER_ID
        }
    }

    override suspend fun getEffectiveAccountUidForActiveMember(primaryAccountUid: String): String {
        val active = getActiveMember(primaryAccountUid).first()
        return active.effectiveAccountUid
    }

    private fun serializeFamilyMembers(members: List<FamilyMember>): String {
        return members.joinToString("###MEMBER###") { member ->
            listOf(
                member.id,
                member.primaryAccountUid,
                member.fullName,
                member.relation.name,
                member.gender ?: "",
                member.dateOfBirthOrAge ?: "",
                member.bloodGroup ?: "",
                member.allergies ?: "",
                member.chronicConditions ?: "",
                member.emergencyContactName ?: "",
                member.emergencyContactPhone ?: "",
                member.photoUri ?: "",
                member.isPrimary.toString(),
                member.updatedAtTimestamp.toString()
            ).joinToString("|||")
        }
    }

    private fun deserializeFamilyMembers(serialized: String, primaryAccountUid: String): List<FamilyMember> {
        if (serialized.isBlank()) return emptyList()
        return serialized.split("###MEMBER###").mapNotNull { item ->
            if (item.isBlank()) return@mapNotNull null
            val parts = item.split("|||")
            val id = parts.getOrNull(0) ?: return@mapNotNull null
            FamilyMember(
                id = id,
                primaryAccountUid = primaryAccountUid,
                fullName = parts.getOrNull(2) ?: "Family Member",
                relation = FamilyRelation.fromString(parts.getOrNull(3)),
                gender = parts.getOrNull(4).takeIf { !it.isNullOrBlank() },
                dateOfBirthOrAge = parts.getOrNull(5).takeIf { !it.isNullOrBlank() },
                bloodGroup = parts.getOrNull(6).takeIf { !it.isNullOrBlank() },
                allergies = parts.getOrNull(7).takeIf { !it.isNullOrBlank() },
                chronicConditions = parts.getOrNull(8).takeIf { !it.isNullOrBlank() },
                emergencyContactName = parts.getOrNull(9).takeIf { !it.isNullOrBlank() },
                emergencyContactPhone = parts.getOrNull(10).takeIf { !it.isNullOrBlank() },
                photoUri = parts.getOrNull(11).takeIf { !it.isNullOrBlank() },
                isPrimary = parts.getOrNull(12)?.toBooleanStrictOrNull() ?: (id == FamilyMember.PRIMARY_MEMBER_ID),
                updatedAtTimestamp = parts.getOrNull(13)?.toLongOrNull() ?: System.currentTimeMillis()
            )
        }
    }
}
