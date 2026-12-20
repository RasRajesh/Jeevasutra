package com.example.abhayhealth.feature.visualhealth.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Room Entity storing Visual Health Check sessions.
 */
@Entity(tableName = "visual_health_sessions")
data class VisualHealthEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val accountUid: String,
    val categoryName: String,
    val imageUri: String? = null,
    val observationsJson: String = "",
    val symptomsJson: String = "",
    val urgencyLevel: String = "ROUTINE",
    val timestamp: Long = System.currentTimeMillis()
)
