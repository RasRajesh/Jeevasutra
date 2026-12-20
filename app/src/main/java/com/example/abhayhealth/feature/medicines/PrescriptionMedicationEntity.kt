package com.example.abhayhealth.feature.medicines

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Room Entity for persistent daily prescription medication schedule.
 */
@Entity(tableName = "prescription_medications")
data class PrescriptionMedicationEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val accountUid: String,
    val name: String,
    val dosage: String,
    val timeSlot: String, // MORNING (08:30), AFTERNOON (13:30), EVENING (19:00), NIGHT (21:30)
    val isTaken: Boolean = false,
    val pillImageUri: String? = null,
    val foodInstruction: String = "AFTER_FOOD", // "BEFORE_FOOD", "AFTER_FOOD", "WITH_FOOD", "ANYTIME"
    val pillColorHex: String = "#16877F",
    val pillShape: String = "CAPSULE", // "CAPSULE", "ROUND", "OVAL", "SYRUP", "INJECTION"
    val createdAtTimestamp: Long = System.currentTimeMillis()
)
