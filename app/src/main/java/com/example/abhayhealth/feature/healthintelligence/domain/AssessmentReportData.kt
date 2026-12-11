package com.example.abhayhealth.feature.healthintelligence.domain

import java.util.UUID

enum class AssessmentUrgencyLevel(val displayName: String, val badgeColorHex: String) {
    ROUTINE("Routine Self Care", "#10B981"),
    MEDICAL_REVIEW_RECOMMENDED("Medical Review Recommended", "#F59E0B"),
    URGENT("Urgent Clinical Attention", "#EA580C"),
    EMERGENCY("Immediate Emergency Care", "#EF4444")
}

enum class VisualCategory(val displayName: String, val iconEmoji: String) {
    NAILS("Fingernails & Toenails", "💅"),
    TONGUE("Tongue & Oral Cavity", "👅"),
    EYES("Eyes & Sclera", "👁️"),
    SKIN("Skin & Rash Check", "🩺"),
    LIPS("Lips & Perioral", "👄"),
    HAIR("Hair & Scalp", "💈"),
    HANDS("Palms & Hands", "✋"),
    FEET("Feet & Ankle", "🦶")
}

data class VisualObservationItem(
    val featureName: String,
    val description: String,
    val potentialSignificance: String,
    val isUnusual: Boolean = false
)

/**
 * Data contract representing a structured health assessment report.
 */
data class AssessmentReportData(
    val assessmentId: String = UUID.randomUUID().toString(),
    val category: VisualCategory = VisualCategory.NAILS,
    val imageUri: String? = null,
    val imageQualityValid: Boolean = true,
    val observations: List<VisualObservationItem> = emptyList(),
    val reportedSymptoms: List<String> = emptyList(),
    val relevantHealthContext: List<String> = emptyList(),
    val possibleAssociations: List<String> = emptyList(),
    val limitations: List<String> = listOf("Visual check is for patient awareness only and does not replace clinical diagnosis."),
    val missingInformation: List<String> = emptyList(),
    val recommendedNextSteps: List<String> = emptyList(),
    val urgencyLevel: AssessmentUrgencyLevel = AssessmentUrgencyLevel.ROUTINE,
    val clinicalReviewRequired: Boolean = false,
    val createdAtTimestamp: Long = System.currentTimeMillis()
)
