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
import com.example.abhayhealth.feature.vitals.VitalReadingEntity
import com.example.abhayhealth.feature.vitals.VitalReadingRepository
import java.time.Instant
import java.time.temporal.ChronoUnit

private const val TAG = "HealthConnectSync"

/**
 * Synchronization Engine importing wearable & Health Connect records into Room SQLite.
 * Syncs seamlessly into both telemetry logs and VitalReadingRepository for unified HomeDashboard presentation.
 */
class HealthConnectSyncManager(
    private val healthConnectManager: HealthConnectManager,
    private val telemetryRepository: HealthTelemetryRepository,
    private val vitalReadingRepository: VitalReadingRepository? = null
) {

    suspend fun syncLast30Days(accountUid: String): Int {
        if (accountUid.isBlank()) return 0

        val endTime = Instant.now()
        val startTime = endTime.minus(30, ChronoUnit.DAYS)

        val telemetryList = mutableListOf<HealthTelemetryEntity>()
        val newVitalReadings = mutableListOf<VitalReadingEntity>()

        val vitalRepo = vitalReadingRepository
        val existingVitalTimestamps = if (vitalRepo != null) {
            runCatching {
                vitalRepo.getAllReadingsListSync(accountUid)
                    .map { item -> "${item.type}_${item.timestamp}" }
                    .toSet()
            }.getOrElse { emptySet() }
        } else emptySet()

        try {
            // 1. Heart Rate Records
            val hrRecords = healthConnectManager.readRecords(HeartRateRecord::class, startTime, endTime)
            hrRecords.forEach { record ->
                val appName = record.metadata.dataOrigin.packageName
                record.samples.forEach { sample ->
                    val timestamp = sample.time.toEpochMilli()
                    telemetryList.add(
                        HealthTelemetryEntity(
                            accountUid = accountUid,
                            metricType = "HEART_RATE",
                            value = sample.beatsPerMinute.toDouble(),
                            unit = "BPM",
                            measuredAt = timestamp,
                            sourceType = "HEALTH_CONNECT",
                            sourceApp = appName,
                            sourceRecordId = "${record.metadata.id}_$timestamp"
                        )
                    )

                    val key = "HEART_RATE_$timestamp"
                    if (!existingVitalTimestamps.contains(key)) {
                        newVitalReadings.add(
                            VitalReadingEntity(
                                accountUid = accountUid,
                                type = "HEART_RATE",
                                heartRateBpm = sample.beatsPerMinute.toDouble(),
                                timestamp = timestamp,
                                notes = "Health Connect Sync ($appName)"
                            )
                        )
                    }
                }
            }

            // 2. Resting Heart Rate Records
            val restingHr = healthConnectManager.readRecords(RestingHeartRateRecord::class, startTime, endTime)
            restingHr.forEach { record ->
                val timestamp = record.time.toEpochMilli()
                val appName = record.metadata.dataOrigin.packageName
                telemetryList.add(
                    HealthTelemetryEntity(
                        accountUid = accountUid,
                        metricType = "RESTING_HEART_RATE",
                        value = record.beatsPerMinute.toDouble(),
                        unit = "BPM",
                        measuredAt = timestamp,
                        sourceType = "HEALTH_CONNECT",
                        sourceApp = appName,
                        sourceRecordId = record.metadata.id
                    )
                )

                val key = "HEART_RATE_$timestamp"
                if (!existingVitalTimestamps.contains(key)) {
                    newVitalReadings.add(
                        VitalReadingEntity(
                            accountUid = accountUid,
                            type = "HEART_RATE",
                            heartRateBpm = record.beatsPerMinute.toDouble(),
                            timestamp = timestamp,
                            notes = "Resting HR • Health Connect ($appName)"
                        )
                    )
                }
            }

            // 3. Blood Pressure Records
            val bpRecords = healthConnectManager.readRecords(BloodPressureRecord::class, startTime, endTime)
            bpRecords.forEach { record ->
                val timestamp = record.time.toEpochMilli()
                val appName = record.metadata.dataOrigin.packageName
                val sys = record.systolic.inMillimetersOfMercury
                val dia = record.diastolic.inMillimetersOfMercury

                telemetryList.add(
                    HealthTelemetryEntity(
                        accountUid = accountUid,
                        metricType = "BLOOD_PRESSURE",
                        value = sys,
                        secondaryValue = dia,
                        unit = "mmHg",
                        measuredAt = timestamp,
                        sourceType = "HEALTH_CONNECT",
                        sourceApp = appName,
                        sourceRecordId = record.metadata.id
                    )
                )

                val key = "BLOOD_PRESSURE_$timestamp"
                if (!existingVitalTimestamps.contains(key)) {
                    newVitalReadings.add(
                        VitalReadingEntity(
                            accountUid = accountUid,
                            type = "BLOOD_PRESSURE",
                            systolic = sys,
                            diastolic = dia,
                            timestamp = timestamp,
                            notes = "Health Connect ($appName)"
                        )
                    )
                }
            }

            // 4. Oxygen Saturation (SpO2) Records
            val spo2Records = healthConnectManager.readRecords(OxygenSaturationRecord::class, startTime, endTime)
            spo2Records.forEach { record ->
                val timestamp = record.time.toEpochMilli()
                val appName = record.metadata.dataOrigin.packageName
                val valSpo2 = record.percentage.value

                telemetryList.add(
                    HealthTelemetryEntity(
                        accountUid = accountUid,
                        metricType = "OXYGEN_SATURATION",
                        value = valSpo2,
                        unit = "%",
                        measuredAt = timestamp,
                        sourceType = "HEALTH_CONNECT",
                        sourceApp = appName,
                        sourceRecordId = record.metadata.id
                    )
                )

                val key = "OXYGEN_SATURATION_$timestamp"
                if (!existingVitalTimestamps.contains(key)) {
                    newVitalReadings.add(
                        VitalReadingEntity(
                            accountUid = accountUid,
                            type = "OXYGEN_SATURATION",
                            spo2Percent = valSpo2,
                            timestamp = timestamp,
                            notes = "Health Connect ($appName)"
                        )
                    )
                }
            }

            // 5. Blood Glucose Records
            val bgRecords = healthConnectManager.readRecords(BloodGlucoseRecord::class, startTime, endTime)
            bgRecords.forEach { record ->
                val timestamp = record.time.toEpochMilli()
                val appName = record.metadata.dataOrigin.packageName
                val valGlucose = record.level.inMilligramsPerDeciliter

                telemetryList.add(
                    HealthTelemetryEntity(
                        accountUid = accountUid,
                        metricType = "BLOOD_GLUCOSE",
                        value = valGlucose,
                        unit = "mg/dL",
                        measuredAt = timestamp,
                        sourceType = "HEALTH_CONNECT",
                        sourceApp = appName,
                        sourceRecordId = record.metadata.id
                    )
                )

                val key = "BLOOD_GLUCOSE_$timestamp"
                if (!existingVitalTimestamps.contains(key)) {
                    newVitalReadings.add(
                        VitalReadingEntity(
                            accountUid = accountUid,
                            type = "BLOOD_GLUCOSE",
                            glucoseMgDl = valGlucose,
                            timestamp = timestamp,
                            notes = "Health Connect ($appName)"
                        )
                    )
                }
            }

            // 6. Weight Records
            val weightRecords = healthConnectManager.readRecords(WeightRecord::class, startTime, endTime)
            weightRecords.forEach { record ->
                val timestamp = record.time.toEpochMilli()
                val appName = record.metadata.dataOrigin.packageName
                val valKg = record.weight.inKilograms

                telemetryList.add(
                    HealthTelemetryEntity(
                        accountUid = accountUid,
                        metricType = "WEIGHT",
                        value = valKg,
                        unit = "kg",
                        measuredAt = timestamp,
                        sourceType = "HEALTH_CONNECT",
                        sourceApp = appName,
                        sourceRecordId = record.metadata.id
                    )
                )

                val key = "WEIGHT_$timestamp"
                if (!existingVitalTimestamps.contains(key)) {
                    newVitalReadings.add(
                        VitalReadingEntity(
                            accountUid = accountUid,
                            type = "WEIGHT",
                            weightKg = valKg,
                            timestamp = timestamp,
                            notes = "Health Connect ($appName)"
                        )
                    )
                }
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

            if (newVitalReadings.isNotEmpty() && vitalRepo != null) {
                vitalRepo.insertReadings(newVitalReadings)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error during Health Connect sync", e)
        }

        return telemetryList.size + newVitalReadings.size
    }
}