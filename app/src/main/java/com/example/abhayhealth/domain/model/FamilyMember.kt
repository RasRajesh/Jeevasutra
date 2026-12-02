package com.example.abhayhealth.domain.model

/**
 * Relation types for Family Members within JeevaSutra Family Healthcare.
 */
enum class FamilyRelation(val displayName: String, val iconEmoji: String) {
    SELF("Primary (Self)", "👤"),
    SPOUSE("Spouse", "❤️"),
    CHILD("Child", "👶"),
    FATHER("Father", "👨"),
    MOTHER("Mother", "👩"),
    GRANDPARENT("Grandparent", "👵"),
    SIBLING("Sibling", "🧑"),
    OTHER("Relative / Family Member", "🏠");

    companion object {
        fun fromString(value: String?): FamilyRelation {
            if (value.isNullOrBlank()) return SELF
            return entries.firstOrNull { 
                it.name.equals(value, ignoreCase = true) || 
                it.displayName.equals(value, ignoreCase = true) 
            } ?: OTHER
        }
    }
}

/**
 * Domain model representing an individual Family Member profile.
 * Scoped under the primary authenticated account UID.
 */
data class FamilyMember(
    val id: String, // "primary" for main account holder, or "fm_<timestamp>" for added members
    val primaryAccountUid: String,
    val fullName: String,
    val relation: FamilyRelation = FamilyRelation.SELF,
    val gender: String? = null,
    val dateOfBirthOrAge: String? = null,
    val bloodGroup: String? = null,
    val allergies: String? = null,
    val chronicConditions: String? = null,
    val emergencyContactName: String? = null,
    val emergencyContactPhone: String? = null,
    val photoUri: String? = null,
    val isPrimary: Boolean = (id == PRIMARY_MEMBER_ID || relation == FamilyRelation.SELF),
    val updatedAtTimestamp: Long = System.currentTimeMillis()
) {
    /**
     * Unique accountUid passed to Room DAOs and Firestore sync for per-person data isolation.
     * Primary member uses raw `primaryAccountUid`.
     * Family members use `${primaryAccountUid}_fm_${id}`.
     */
    val effectiveAccountUid: String
        get() = if (isPrimary || id == PRIMARY_MEMBER_ID) {
            primaryAccountUid
        } else {
            "${primaryAccountUid}_fm_${id}"
        }

    companion object {
        const val PRIMARY_MEMBER_ID = "primary"

        fun createPrimary(primaryAccountUid: String, fullName: String): FamilyMember {
            return FamilyMember(
                id = PRIMARY_MEMBER_ID,
                primaryAccountUid = primaryAccountUid,
                fullName = fullName.ifBlank { "Primary Member" },
                relation = FamilyRelation.SELF,
                isPrimary = true
            )
        }
    }
}
