package com.example.abhayhealth.feature.healthconnect

import android.util.Log
import androidx.health.connect.client.records.BloodGlucoseRecord
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.BodyTemperatureRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import com.example.abhayhealth.feature.telemetry.data.HealthTelemetryEntity
import com.example.abhayhealth.feature.telemetry.data.HealthTelemetryRepository
import java.time.Instant
import java.time.temporal.ChronoUnit

private const val TAG = "HealthConnectSync"

/**
 * Synchronization Engine importing wearable & Health Connect records into Room SQLite.
 */
class HealthConnectSyncManager(
    private val healthConnectManager: HealthConnectManager,
    private val telemetryRepository: HealthTelemetryRepository
) {

    suspend fun syncLast30Days(accountUid: String): Int {
        if (accountUid.isBlank()) return 0

        val endTime = Instant.now()
        val startTime = endTime.minus(30, ChronoUnit.DAYS)

        val telemetryList = mutableListOf<HealthTelemetryEntity>()

        try {
            // 1. Heart Rate Records
            val hrRecords = healthConnectManager.readRecords(HeartRateRecord::class, startTime, endTime)
            hrRecords.forEach { record ->
                val appName = record.metadata.dataOrigin.packageName
                record.samples.forEach { sample ->
                    telemetryList.add(
                        HealthTelemetryEntity(
                            accountUid = accountUid,
                            metricType = "HEART_RATE",
                            value = sample.beatsPerMinute.toDouble(),
                            unit = "BPM",
                            measuredAt = sample.time.toEpochMilli(),
                            sourceType = "HEALTH_CONNECT",
                            sourceApp = appName,
                            sourceRecordId = "${record.metadata.id}_${sample.time.toEpochMilli()}"
                        )
                    )
                }
            }

            // 2. Resting Heart Rate Records
            val restingHr = healthConnectManager.readRecords(RestingHeartRateRecord::class, startTime, endTime)
            restingHr.forEach { record ->
                telemetryList.add(
                    HealthTelemetryEntity(
                        accountUid = accountUid,
                        metricType = "RESTING_HEART_RATE",
                        value = record.beatsPerMinute.toDouble(),
                        unit = "BPM",
                        measuredAt = record.time.toEpochMilli(),
                        sourceType = "HEALTH_CONNECT",
                        sourceApp = record.metadata.dataOrigin.packageName,
                        sourceRecordId = record.metadata.id
                    )
                )
            }

            // 3. Blood Pressure Records
            val bpRecords = healthConnectManager.readRecords(BloodPressureRecord::class, startTime, endTime)
            bpRecords.forEach { record ->
                telemetryList.add(
                    HealthTelemetryEntity(
                        accountUid = accountUid,
                        metricType = "BLOOD_PRESSURE",
                        value = record.systolic.inMillimetersOfMercury,
                        secondaryValue = record.diastolic.inMillimetersOfMercury,
                        unit = "mmHg",
                        measuredAt = record.time.toEpochMilli(),
                        sourceType = "HEALTH_CONNECT",
                        sourceApp = record.metadata.dataOrigin.packageName,
                        sourceRecordId = record.metadata.id
                    )
                )
            }

            // 4. Oxygen Saturation (SpO2) Records
            val spo2Records = healthConnectManager.readRecords(OxygenSaturationRecord::class, startTime, endTime)
            spo2Records.forEach { record ->
                telemetryList.add(
                    HealthTelemetryEntity(
                        accountUid = accountUid,
                        metricType = "OXYGEN_SATURATION",
                        value = record.percentage.value,
                        unit = "%",
                        measuredAt = record.time.toEpochMilli(),
                        sourceType = "HEALTH_CONNECT",
                        sourceApp = record.metadata.dataOrigin.packageName,
                        sourceRecordId = record.metadata.id
                    )
                )
            }

            // 5. Blood Glucose Records
            val bgRecords = healthConnectManager.readRecords(BloodGlucoseRecord::class, startTime, endTime)
            bgRecords.forEach { record ->
                telemetryList.add(
                    HealthTelemetryEntity(
                        accountUid = accountUid,
                        metricType = "BLOOD_GLUCOSE",
                        value = record.level.inMilligramsPerDeciliter,
                        unit = "mg/dL",
                        measuredAt = record.time.toEpochMilli(),
                        sourceType = "HEALTH_CONNECT",
                        sourceApp = record.metadata.dataOrigin.packageName,
                        sourceRecordId = record.metadata.id
                    )
                )
            }

            // 6. Weight Records
            val weightRecords = healthConnectManager.readRecords(WeightRecord::class, startTime, endTime)
            weightRecords.forEach { record ->
                telemetryList.add(
                    HealthTelemetryEntity(
                        accountUid = accountUid,
                        metricType = "WEIGHT",
                        value = record.weight.inKilograms,
                        unit = "kg",
                        measuredAt = record.time.toEpochMilli(),
                        sourceType = "HEALTH_CONNECT",
                        sourceApp = record.metadata.dataOrigin.packageName,
                        sourceRecordId = record.metadata.id
                    )
                )
            }

            // 7. Steps Records
            val stepsRecords = healthConnectManager.readRecords(StepsRecord::class, startTime, endTime)
            stepsRecords.forEach { record ->
                telemetryList.add(
                    HealthTelemetryEntity(
                        accountUid = accountUid,
                        metricType = "STEPS",
                        value = record.count.toDouble(),
                        unit = "steps",
                        measuredAt = record.endTime.toEpochMilli(),
                        sourceType = "HEALTH_CONNECT",
                        sourceApp = record.metadata.dataOrigin.packageName,
                        sourceRecordId = record.metadata.id
                    )
                )
            }

            // Save all telemetry records to Room SQLite
            if (telemetryList.isNotEmpty()) {
                telemetryRepository.saveTelemetryList(telemetryList)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error during Health Connect sync", e)
        }

        return telemetryList.size
    }
}
