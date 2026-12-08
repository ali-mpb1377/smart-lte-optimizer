package com.smartlte.optimizer.data.repository

import android.content.Context
import com.smartlte.optimizer.data.local.AppDatabase
import com.smartlte.optimizer.data.local.HistoryDao
import com.smartlte.optimizer.data.local.OptimizationRunEntity
import com.smartlte.optimizer.data.local.SignalSampleEntity
import com.smartlte.optimizer.data.local.SpeedTestEntity
import com.smartlte.optimizer.data.local.SpotMeasurementEntity
import com.smartlte.optimizer.domain.analyzer.AggregatedSignal
import com.smartlte.optimizer.domain.model.CellSnapshot
import com.smartlte.optimizer.domain.model.LteCell
import com.smartlte.optimizer.domain.model.OptimizationReport
import com.smartlte.optimizer.domain.model.SpeedResult
import kotlinx.coroutines.flow.Flow

/** All data stays on the device. Nothing here is sent anywhere. */
class HistoryRepository(private val dao: HistoryDao) {

    fun samples(limit: Int = 200): Flow<List<SignalSampleEntity>> = dao.recentSamples(limit)
    fun speedTests(limit: Int = 30): Flow<List<SpeedTestEntity>> = dao.recentSpeedTests(limit)
    fun runs(limit: Int = 20): Flow<List<OptimizationRunEntity>> = dao.recentRuns(limit)

    suspend fun logSample(cell: CellSnapshot) {
        val c = cell.serving ?: return
        dao.insertSample(Mappers.sample(cell.timestampMs, c, cell.networkType))
    }

    suspend fun saveSpeed(r: SpeedResult, cell: CellSnapshot?) {
        if (r.downloadMbps == null && r.uploadMbps == null && r.pingMs == null) return
        dao.insertSpeed(Mappers.speed(r, cell?.serving, cell?.networkType))
    }

    suspend fun saveRun(report: OptimizationReport): Long =
        dao.insertRun(Mappers.run(report))

    suspend fun updateRunAfter(id: Long, report: OptimizationReport) {
        val run = dao.getRun(id) ?: return
        dao.updateRun(Mappers.withAfter(run, report))
    }

    fun spots(limit: Int = 300): Flow<List<SpotMeasurementEntity>> = dao.recentSpots(limit)
    suspend fun saveSpot(e: SpotMeasurementEntity) { dao.insertSpot(e) }
    suspend fun deleteSpot(id: Long) = dao.deleteSpot(id)

    suspend fun pruneOld(days: Int = 30) {
        dao.deleteSamplesBefore(System.currentTimeMillis() - days * 86_400_000L)
    }

    suspend fun clearAll() {
        dao.clearSamples()
        dao.clearSpeedTests()
        dao.clearRuns()
        dao.clearSpots()
    }

    companion object {
        fun get(context: Context) = HistoryRepository(AppDatabase.get(context).dao())
    }
}

object Mappers {
    private fun bands(c: LteCell?): String? =
        c?.bands?.takeIf { it.isNotEmpty() }?.joinToString(",") { "B$it" }

    fun sample(ts: Long, c: LteCell, networkType: String?) = SignalSampleEntity(
        timestampMs = ts, rsrp = c.rsrp, rsrq = c.rsrq, sinr = c.sinr,
        bands = bands(c), eci = c.eci, pci = c.pci, networkType = networkType
    )

    fun speed(r: SpeedResult, c: LteCell?, networkType: String?) = SpeedTestEntity(
        timestampMs = r.timestampMs, serverName = r.serverName,
        downloadMbps = r.downloadMbps, uploadMbps = r.uploadMbps,
        pingMs = r.pingMs, jitterMs = r.jitterMs, failPercent = r.requestFailPercent,
        bytesUsed = r.bytesUsed,
        rsrp = c?.rsrp, rsrq = c?.rsrq, sinr = c?.sinr,
        bands = bands(c), eci = c?.eci, pci = c?.pci, networkType = networkType
    )

    fun spot(sessionId: Long, name: String, a: AggregatedSignal, r: SpeedResult) = SpotMeasurementEntity(
        sessionId = sessionId, name = name, timestampMs = r.timestampMs,
        rsrp = a.rsrp, rsrq = a.rsrq, sinr = a.sinr, bands = a.bands, eci = a.eci, pci = a.pci,
        downloadMbps = r.downloadMbps, uploadMbps = r.uploadMbps,
        pingMs = r.pingMs, jitterMs = r.jitterMs, bytesUsed = r.bytesUsed
    )

    fun run(report: OptimizationReport): OptimizationRunEntity {
        val c = report.before.cell.serving
        return OptimizationRunEntity(
            timestampMs = report.before.cell.timestampMs,
            beforeRsrp = c?.rsrp, beforeRsrq = c?.rsrq, beforeSinr = c?.sinr,
            beforeInternet = report.before.connectivity.hasInternet,
            beforeProblems = report.problemsBefore.size
        )
    }

    fun withAfter(run: OptimizationRunEntity, report: OptimizationReport): OptimizationRunEntity {
        val after = report.after ?: return run
        val c = after.cell.serving
        return run.copy(
            afterTimestampMs = after.cell.timestampMs,
            afterRsrp = c?.rsrp, afterRsrq = c?.rsrq, afterSinr = c?.sinr,
            afterInternet = after.connectivity.hasInternet,
            afterProblems = report.problemsAfter?.size
        )
    }
}
