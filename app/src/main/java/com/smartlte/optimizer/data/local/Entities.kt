package com.smartlte.optimizer.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "signal_samples", indices = [Index("timestampMs")])
data class SignalSampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val rsrp: Int?,
    val rsrq: Int?,
    val sinr: Int?,
    val bands: String?,
    val eci: Int?,
    val pci: Int?,
    val networkType: String?
)

@Entity(tableName = "speed_tests", indices = [Index("timestampMs")])
data class SpeedTestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val serverName: String,
    val downloadMbps: Double?,
    val uploadMbps: Double?,
    val pingMs: Double?,
    val jitterMs: Double?,
    val failPercent: Double?,
    val bytesUsed: Long,
    // cell context at the end of the test (null = not reported)
    val rsrp: Int?,
    val rsrq: Int?,
    val sinr: Int?,
    val bands: String?,
    val eci: Int?,
    val pci: Int?,
    val networkType: String?
)

@Entity(tableName = "optimization_runs", indices = [Index("timestampMs")])
data class OptimizationRunEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val beforeRsrp: Int?,
    val beforeRsrq: Int?,
    val beforeSinr: Int?,
    val beforeInternet: Boolean?,
    val beforeProblems: Int,
    val afterTimestampMs: Long? = null,
    val afterRsrp: Int? = null,
    val afterRsrq: Int? = null,
    val afterSinr: Int? = null,
    val afterInternet: Boolean? = null,
    val afterProblems: Int? = null
)

@Entity(tableName = "spot_measurements", indices = [Index("sessionId")])
data class SpotMeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val name: String,
    val timestampMs: Long,
    val rsrp: Int?,
    val rsrq: Int?,
    val sinr: Int?,
    val bands: String?,
    val eci: Int?,
    val pci: Int?,
    val downloadMbps: Double?,
    val uploadMbps: Double?,
    val pingMs: Double?,
    val jitterMs: Double?,
    val bytesUsed: Long
)
