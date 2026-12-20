package com.example.abhayhealth.feature.telemetry.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Room Entity storing Health Connect, wearable, and clinical health telemetry measurements.
 * Enforces per-patient account isolation via accountUid.
 */
@Entity(
    tableName = "health_telemetry",
    indices = [
        Index(value = ["accountUid"]),
        Index(value = ["accountUid", "metricType"]),
        Index(value = ["accountUid", "sourceRecordId"], unique = true)
    ]
)
data class HealthTelemetryEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val accountUid: String,
    val metricType: String, // HEART_RATE, RESTING_HEART_RATE, BLOOD_PRESSURE, OXYGEN_SATURATION, BLOOD_GLUCOSE, WEIGHT, STEPS, SLEEP, BODY_TEMPERATURE, RESPIRATORY_RATE
    val value: Double,
    val secondaryValue: Double? = null, // e.g. Diastolic BP
    val unit: String,
    val measuredAt: Long,
    val sourceType: String = "HEALTH_CONNECT", // HEALTH_CONNECT, WEARABLE, OPTICAL_PPG, MANUAL_PATIENT, CLINICAL_LAB
    val sourceApp: String = "Health Connect",
    val sourceRecordId: String = UUID.randomUUID().toString(),
    val isVerified: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)
