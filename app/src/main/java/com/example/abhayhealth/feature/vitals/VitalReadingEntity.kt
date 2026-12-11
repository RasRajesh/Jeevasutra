package com.example.abhayhealth.feature.vitals

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class VitalType {
    BLOOD_PRESSURE,
    BLOOD_GLUCOSE,
    WEIGHT,
    HEART_RATE,
    OXYGEN_SATURATION
}

@Entity(tableName = "vital_readings")
data class VitalReadingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val accountUid: String,
    val type: String,
    val systolic: Double? = null,
    val diastolic: Double? = null,
    val weightKg: Double? = null,
    val glucoseMgDl: Double? = null,
    val heartRateBpm: Double? = null,
    val spo2Percent: Double? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val notes: String = ""
)
