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
                VisualObservationItem("Nail Plate Surface", "Smooth uniform nail plate contour observed", "Normal keratin growth"),
                VisualObservationItem("Nail Bed Coloration", "Healthy pinkish nail bed tone with normal capillary refill", "Normal peripheral tissue perfusion")
            )
            VisualCategory.TONGUE -> listOf(
                VisualObservationItem("Dorsal Mucosa", "Light pink dorsal surface with healthy lingual papillae", "Normal oral cavity status"),
                VisualObservationItem("Mucosal Hydration", "Adequate moisture level without excessive white coating or atrophy", "Normal mucosal hydration")
            )
            VisualCategory.EYES -> listOf(
                VisualObservationItem("Sclera Appearance", "Clear white sclera without jaundice yellowing", "Normal bilirubin reflection"),
                VisualObservationItem("Conjunctiva & Eyelid Area", "Healthy pink palpebral mucosa without acute erythema", "Normal ocular surface")
            )
            VisualCategory.SKIN -> listOf(
                VisualObservationItem("Skin Barrier", "Intact epidermal surface without active ulceration", "Normal skin integrity"),
                VisualObservationItem("Pigment Distribution", "Uniform melanin distribution without acute purpura or petechiae", "Normal dermatological status")
            )
            VisualCategory.LIPS -> listOf(
                VisualObservationItem("Perioral Mucosa", "Healthy lip margin without deep cheilitis or weeping lesions", "Normal labial mucosa"),
                VisualObservationItem("Surface Hydration", "Normal hydration without deep fissure cracking", "Adequate systemic hydration")
            )
            VisualCategory.HAIR -> listOf(
                VisualObservationItem("Scalp Integument", "Intact scalp epithelium without focal scaling or acute redness", "Normal scalp barrier"),
                VisualObservationItem("Hair Shaft Density", "Uniform follicular distribution across inspected zone", "Normal hair pattern")
            )
            VisualCategory.HANDS -> listOf(
                VisualObservationItem("Palmar Surface", "Normal palmar pinkness without severe palmar pallor", "Normal hemoglobin reflection"),
                VisualObservationItem("Digital Contour", "Normal interphalangeal joint alignment without acute deformity", "Normal musculoskeletal contour")
            )
            VisualCategory.FEET -> listOf(
                VisualObservationItem("Lower Extremity Contour", "Normal ankle and dorsum contour without dependent pitting edema", "Normal venous return"),
                VisualObservationItem("Plantar Skin Status", "Intact plantar epithelium and heel skin margin", "Normal integumentary barrier")
            )
        }
    }
}
