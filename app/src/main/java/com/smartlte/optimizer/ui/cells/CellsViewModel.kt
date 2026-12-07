package com.smartlte.optimizer.ui.cells

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartlte.optimizer.data.local.SignalSampleEntity
import com.smartlte.optimizer.data.local.SpeedTestEntity
import com.smartlte.optimizer.data.repository.HistoryRepository
import com.smartlte.optimizer.data.repository.SampleLogger
import com.smartlte.optimizer.data.telephony.TelephonyDataSource
import com.smartlte.optimizer.domain.analyzer.CellChange
import com.smartlte.optimizer.domain.analyzer.CellHistory
import com.smartlte.optimizer.domain.analyzer.CellSample
import com.smartlte.optimizer.domain.analyzer.CellStats
import com.smartlte.optimizer.domain.analyzer.SpeedPoint
import com.smartlte.optimizer.domain.model.CellSnapshot
import com.smartlte.optimizer.domain.optimizer.BestCellAdvisor
import com.smartlte.optimizer.domain.optimizer.CellAnalysis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CellsUi(
    val snapshot: CellSnapshot? = null,
    val analysis: CellAnalysis? = null,
    val changes: List<CellChange> = emptyList(),
    val stats: List<CellStats> = emptyList()
)

private fun SignalSampleEntity.toCellSample() =
    CellSample(timestampMs, eci, pci, bands, rsrp, sinr)

private fun SpeedTestEntity.toSpeedPoint() = SpeedPoint(eci, pci, downloadMbps)

class CellsViewModel(app: Application) : AndroidViewModel(app) {
    private val source = TelephonyDataSource(app)
    private val repo = HistoryRepository.get(app)
    private val logger = SampleLogger.get(app)

    private val snapshot = MutableStateFlow<CellSnapshot?>(null)
    private var job: Job? = null

    val ui: StateFlow<CellsUi> = combine(
        snapshot, repo.samples(500), repo.speedTests(100)
    ) { snap, samples, speeds ->
        val chronological = samples.reversed().map { it.toCellSample() }
        val stats = CellHistory.stats(chronological, speeds.map { it.toSpeedPoint() })
        CellsUi(
            snapshot = snap,
            analysis = snap?.let { BestCellAdvisor.analyze(it, stats) },
            changes = CellHistory.changes(chronological).takeLast(15).reversed(),
            stats = stats.sortedByDescending { it.samples + it.speedTests }.take(6)
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CellsUi())

    fun start() {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            while (isActive) {
                val s = withContext(Dispatchers.Default) { source.read() }
                snapshot.value = s
                logger.offer(s)
                delay(3000)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }
}
