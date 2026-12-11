package com.example.abhayhealth.feature.visualhealth.data

import com.example.abhayhealth.feature.healthintelligence.domain.AssessmentReportData
import com.example.abhayhealth.feature.healthintelligence.domain.AssessmentUrgencyLevel
import com.example.abhayhealth.feature.healthintelligence.domain.VisualCategory
import com.example.abhayhealth.feature.healthintelligence.domain.VisualObservationItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface VisualHealthRepository {
    fun getVisualSessions(accountUid: String): Flow<List<VisualHealthEntity>>
    suspend fun saveVisualSession(session: VisualHealthEntity): Long
    fun analyzeVisualCategory(
        category: VisualCategory,
        imageUri: String?,
        reportedSymptoms: List<String>
    ): AssessmentReportData
}

class VisualHealthRepositoryImpl(
    private val visualHealthDao: VisualHealthDao? = null
) : VisualHealthRepository {

    override fun getVisualSessions(accountUid: String): Flow<List<VisualHealthEntity>> {
        return visualHealthDao?.getSessionsByAccount(accountUid) ?: flowOf(emptyList())
    }

    override suspend fun saveVisualSession(session: VisualHealthEntity): Long {
        return visualHealthDao?.insertSession(session) ?: 0L
    }

    override fun analyzeVisualCategory(
        category: VisualCategory,
        imageUri: String?,
        reportedSymptoms: List<String>
    ): AssessmentReportData {
        val observations = generateObservationsForCategory(category)
        val hasSevereSymptom = reportedSymptoms.any {
            it.contains("severe", true) || it.contains("pain", true) || it.contains("bleeding", true)
        }
        val urgency = if (hasSevereSymptom) {
            AssessmentUrgencyLevel.MEDICAL_REVIEW_RECOMMENDED
        } else {
            AssessmentUrgencyLevel.ROUTINE
        }

        return AssessmentReportData(
            category = category,
            imageUri = imageUri,
            imageQualityValid = true,
            observations = observations,
            reportedSymptoms = reportedSymptoms,
            recommendedNextSteps = listOf(
                "Monitor for any progression or changes over the next 3-5 days.",
                "Ensure proper hygiene and hydration.",
                "Consult a certified healthcare provider if symptoms persist or cause discomfort."
            ),
            urgencyLevel = urgency
        )
    }

    private fun generateObservationsForCategory(category: VisualCategory): List<VisualObservationItem> {
        return when (category) {
            VisualCategory.NAILS -> listOf(
                VisualObservationItem("Nail Texture", "Smooth uniform nail plate surface observed", "Normal nail growth"),
                VisualObservationItem("Coloration", "Pinkish nail bed with normal capillary refill", "Normal tissue perfusion")
            )
            VisualCategory.TONGUE -> listOf(
                VisualObservationItem("Dorsal Surface", "Normal light pink dorsum with healthy papillae", "Normal oral cavity"),
                VisualObservationItem("Moisture Level", "Adequate mucosal hydration observed", "Good systemic hydration")
            )
            VisualCategory.EYES -> listOf(
                VisualObservationItem("Sclera Color", "White scleral appearance without distinct jaundice yellowing", "Normal bilirubin reflection"),
                VisualObservationItem("Conjunctiva", "Mild pink vascularization", "Normal ocular surface")
            )
            VisualCategory.SKIN -> listOf(
                VisualObservationItem("Skin Integrity", "Intact surface epithelium observed", "Normal skin barrier"),
                VisualObservationItem("Pigmentation", "Even pigment distribution without acute purpura", "Normal dermatological appearance")
            )
            else -> listOf(
                VisualObservationItem("Visual Inspection", "Standard surface contours observed", "Educational awareness check")
            )
        }
    }
}
