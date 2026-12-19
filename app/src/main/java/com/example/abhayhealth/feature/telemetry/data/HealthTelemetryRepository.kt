package com.example.abhayhealth.feature.telemetry.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface HealthTelemetryRepository {
    fun getTelemetryByAccount(accountUid: String): Flow<List<HealthTelemetryEntity>>
    fun getTelemetryByMetric(accountUid: String, metricType: String): Flow<List<HealthTelemetryEntity>>
    suspend fun saveTelemetryList(items: List<HealthTelemetryEntity>): List<Long>
    suspend fun saveTelemetry(item: HealthTelemetryEntity): Long
}

class HealthTelemetryRepositoryImpl(
    private val telemetryDao: HealthTelemetryDao? = null
) : HealthTelemetryRepository {

    override fun getTelemetryByAccount(accountUid: String): Flow<List<HealthTelemetryEntity>> {
        return telemetryDao?.getTelemetryByAccount(accountUid) ?: flowOf(emptyList())
    }

    override fun getTelemetryByMetric(accountUid: String, metricType: String): Flow<List<HealthTelemetryEntity>> {
        return telemetryDao?.getTelemetryByMetric(accountUid, metricType) ?: flowOf(emptyList())
    }

    override suspend fun saveTelemetryList(items: List<HealthTelemetryEntity>): List<Long> {
        return telemetryDao?.insertTelemetryList(items) ?: emptyList()
    }

    override suspend fun saveTelemetry(item: HealthTelemetryEntity): Long {
        return telemetryDao?.insertTelemetry(item) ?: 0L
    }
}
