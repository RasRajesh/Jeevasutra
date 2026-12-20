package com.example.abhayhealth.feature.telemetry.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HealthTelemetryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertTelemetryList(items: List<HealthTelemetryEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertTelemetry(item: HealthTelemetryEntity): Long

    @Query("SELECT * FROM health_telemetry WHERE accountUid = :accountUid ORDER BY measuredAt DESC")
    fun getTelemetryByAccount(accountUid: String): Flow<List<HealthTelemetryEntity>>

    @Query("SELECT * FROM health_telemetry WHERE accountUid = :accountUid AND metricType = :metricType ORDER BY measuredAt DESC")
    fun getTelemetryByMetric(accountUid: String, metricType: String): Flow<List<HealthTelemetryEntity>>

    @Query("SELECT * FROM health_telemetry WHERE accountUid = :accountUid AND metricType = :metricType ORDER BY measuredAt DESC LIMIT 1")
    fun getLatestByMetric(accountUid: String, metricType: String): HealthTelemetryEntity?

    @Query("DELETE FROM health_telemetry WHERE accountUid = :accountUid")
    fun deleteAllByAccount(accountUid: String): Int
}
