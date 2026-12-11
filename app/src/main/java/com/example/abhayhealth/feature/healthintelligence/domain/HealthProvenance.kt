package com.example.abhayhealth.feature.healthintelligence.domain

/**
 * Health information data provenance enum specifying the authoritative origin of every data point.
 */
enum class MeasurementSource(val displayName: String) {
    USER_REPORTED("User Reported"),
    IMAGE_OBSERVED("Visual Camera Observed"),
    DEVICE_MEASURED("External Device Measured"),
    LAB_REPORTED("Laboratory Verified"),
    CLINICIAN_ENTERED("Clinician Entered"),
    AI_INTERPRETED("AI Interpreted")
}

/**
 * Data provenance wrapper attaching source, timestamp, unit, and verification status.
 */
data class HealthDataPoint<T>(
    val value: T,
    val source: MeasurementSource,
    val timestamp: Long = System.currentTimeMillis(),
    val unit: String = "",
    val isVerified: Boolean = false,
    val referenceRange: String? = null
)
