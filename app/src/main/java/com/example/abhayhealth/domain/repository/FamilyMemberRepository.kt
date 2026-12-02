package com.example.abhayhealth.domain.repository

import com.example.abhayhealth.domain.model.FamilyMember
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Repository interface for managing Family Healthcare profiles under the Primary Account.
 */
interface FamilyMemberRepository {
    val activeMemberId: StateFlow<String>
    
    fun switchActiveMember(memberId: String)
    fun getActiveMember(primaryAccountUid: String): Flow<FamilyMember>
    fun getAllFamilyMembers(primaryAccountUid: String): Flow<List<FamilyMember>>
    
    suspend fun saveFamilyMember(member: FamilyMember)
    suspend fun deleteFamilyMember(primaryAccountUid: String, memberId: String)
    suspend fun getEffectiveAccountUidForActiveMember(primaryAccountUid: String): String
}
