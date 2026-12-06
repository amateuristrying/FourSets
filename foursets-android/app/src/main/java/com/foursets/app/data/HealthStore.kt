package com.foursets.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

data class HealthReading(val value: Double, val date: Instant, val source: String)

/**
 * Read-only Health Connect readings: today's steps and active energy, the latest heart
 * rate and SpO₂ within 30 days, and merged sleep over the last 24 hours. Nothing is
 * written and readings stay in memory, as with Apple Health on iOS.
 */
class HealthStore(private val context: Context, private val preferences: Preferences) {
    var readings by mutableStateOf<Map<String, HealthReading>>(emptyMap()); private set
    var loading by mutableStateOf(false); private set
    var message by mutableStateOf<String?>(null); private set
    val requested: Boolean get() = preferences.healthRequested

    val permissions = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(OxygenSaturationRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
    )

    val permissionContract = PermissionController.createRequestPermissionResultContract()

    val available: Boolean
        get() = HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE

    val needsProviderUpdate: Boolean
        get() = HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED

    private val client: HealthConnectClient? get() = if (available) HealthConnectClient.getOrCreate(context) else null

    fun unavailableMessage() {
        message = if (needsProviderUpdate) "Update Health Connect from Google Play, then try again."
        else "Health Connect is not available on this device."
    }

    /** Called with the permission screen's result. Granting is not required for a refresh. */
    suspend fun onPermissionResult(granted: Set<String>) {
        preferences.markHealthRequested()
        if (granted.isEmpty()) message = "No readings were shared. You can connect again at any time."
        refresh(force = true)
    }

    suspend fun refresh(force: Boolean = false) {
        if ((!requested && !force) || loading) return
        val client = client ?: return
        loading = true
        try {
            message = null
            val granted = client.permissionController.getGrantedPermissions()
            val now = Instant.now()
            val zone = ZoneId.systemDefault()
            val today = now.atZone(zone).toLocalDate().atStartOfDay(zone).toInstant()
            val next = mutableMapOf<String, HealthReading>()
            if (HealthPermission.getReadPermission(StepsRecord::class) in granted) {
                val result = client.aggregate(AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), TimeRangeFilter.between(today, now)))
                result[StepsRecord.COUNT_TOTAL]?.let { next["steps"] = HealthReading(it.toDouble(), now, "Health Connect · today") }
            }
            if (HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) in granted) {
                val result = client.aggregate(
                    AggregateRequest(setOf(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL), TimeRangeFilter.between(today, now)),
                )
                result[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.let {
                    next["energy"] = HealthReading(it.inKilocalories, now, "Health Connect · today")
                }
            }
            val month = TimeRangeFilter.between(now.minus(Duration.ofDays(30)), now)
            if (HealthPermission.getReadPermission(HeartRateRecord::class) in granted) {
                client.readRecords(ReadRecordsRequest(HeartRateRecord::class, month, ascendingOrder = false, pageSize = 1))
                    .records.firstOrNull()?.let { record ->
                        record.samples.maxByOrNull { it.time }?.let {
                            next["heart"] = HealthReading(it.beatsPerMinute.toDouble(), it.time, appName(record.metadata.dataOrigin.packageName))
                        }
                    }
            }
            if (HealthPermission.getReadPermission(OxygenSaturationRecord::class) in granted) {
                client.readRecords(ReadRecordsRequest(OxygenSaturationRecord::class, month, ascendingOrder = false, pageSize = 1))
                    .records.firstOrNull()?.let {
                        next["oxygen"] = HealthReading(it.percentage.value / 100.0, it.time, appName(it.metadata.dataOrigin.packageName))
                    }
            }
            if (HealthPermission.getReadPermission(SleepSessionRecord::class) in granted) {
                val start = now.minus(Duration.ofHours(24))
                val sessions = client.readRecords(ReadRecordsRequest(SleepSessionRecord::class, TimeRangeFilter.between(start, now))).records
                val asleep = setOf(
                    SleepSessionRecord.STAGE_TYPE_SLEEPING, SleepSessionRecord.STAGE_TYPE_LIGHT,
                    SleepSessionRecord.STAGE_TYPE_DEEP, SleepSessionRecord.STAGE_TYPE_REM,
                )
                val intervals = sessions.flatMap { session ->
                    if (session.stages.isEmpty()) listOf(session.startTime to session.endTime)
                    else session.stages.filter { it.stage in asleep }.map { it.startTime to it.endTime }
                }.map { (a, b) -> maxOf(a, start).toEpochMilli() to minOf(b, now).toEpochMilli() }
                val millis = mergedDuration(intervals)
                if (millis > 0) next["sleep"] = HealthReading(millis / 3_600_000.0, now, "Health Connect · last 24 hours")
            }
            readings = next
        } catch (_: Throwable) {
            message = "Some readings could not be refreshed. Try again in a moment."
        } finally {
            loading = false
        }
    }

    @Suppress("DEPRECATION") // The flags overload needs API 33; minSdk is 26.
    private fun appName(packageName: String): String = try {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    } catch (_: Throwable) {
        packageName
    }

    companion object {
        /** Multiple devices and stages can overlap. Count each sleeping minute once. */
        fun mergedDuration(intervals: List<Pair<Long, Long>>): Long {
            val sorted = intervals.filter { it.second > it.first }.sortedBy { it.first }
            if (sorted.isEmpty()) return 0
            var total = 0L
            var (start, end) = sorted.first()
            for ((s, e) in sorted.drop(1)) {
                if (s <= end) end = maxOf(end, e) else { total += end - start; start = s; end = e }
            }
            return total + end - start
        }
    }
}
