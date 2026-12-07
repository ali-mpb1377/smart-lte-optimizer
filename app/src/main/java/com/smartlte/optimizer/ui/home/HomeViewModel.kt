package com.smartlte.optimizer.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartlte.optimizer.data.connectivity.ConnectivityDataSource
import com.smartlte.optimizer.data.repository.HistoryRepository
import com.smartlte.optimizer.data.speedtest.SpeedStore
import com.smartlte.optimizer.data.telephony.TelephonyDataSource
import com.smartlte.optimizer.domain.analyzer.ProblemDetector
import com.smartlte.optimizer.domain.model.HomeState
import com.smartlte.optimizer.domain.model.OptimizationReport
import com.smartlte.optimizer.domain.model.SpeedResult
import com.smartlte.optimizer.domain.optimizer.OptimizationEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val cellSource = TelephonyDataSource(app)
    private val connSource = ConnectivityDataSource(app)
    private val repo = HistoryRepository.get(app)
    private var lastLoggedMs = 0L

    init {
        viewModelScope.launch { repo.pruneOld() }
    }

    private val _state = MutableStateFlow<HomeState?>(null)
    val state: StateFlow<HomeState?> = _state.asStateFlow()

    private val _report = MutableStateFlow<OptimizationReport?>(null)
    val report: StateFlow<OptimizationReport?> = _report.asStateFlow()

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    private val history = ArrayDeque<HomeState>() // main thread only, ~2 min
    private var job: Job? = null

    private suspend fun readNow(): HomeState = withContext(Dispatchers.Default) {
        HomeState(cellSource.read(), connSource.read())
    }

    /** Only a speed test from the last 10 minutes is relevant to the current state. */
    private fun recentSpeed(): SpeedResult? =
        SpeedStore.last.value?.takeIf { System.currentTimeMillis() - it.timestampMs < 10 * 60_000L }

    private fun record(s: HomeState) {
        _state.value = s
        val now = System.currentTimeMillis()
        if (now - lastLoggedMs >= 30_000L && s.cell.serving != null) {
            lastLoggedMs = now
            viewModelScope.launch { repo.logSample(s.cell) }
        }
        history.addLast(s)
        while (history.size > 40) history.removeFirst()
    }

    fun start() {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            while (isActive) {
                record(readNow())
                delay(3000)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    private suspend fun sample() {
        repeat(3) {
            record(readNow())
            if (it < 2) delay(1000)
        }
    }

    /** Collect data -> detect problems -> build guidance. Never changes any setting. */
    fun runOptimization() {
        if (_running.value) return
        _running.value = true
        viewModelScope.launch {
            try {
                sample()
                val before = history.last()
                val problems = ProblemDetector.detect(before, history.toList(), recentSpeed())
                val report = OptimizationReport(
                    before, problems, OptimizationEngine.advise(before, problems), null, null
                )
                _report.value = report.copy(runId = repo.saveRun(report))
            } finally {
                _running.value = false
            }
        }
    }

    fun recheck() {
        val r = _report.value ?: return
        if (_running.value) return
        _running.value = true
        viewModelScope.launch {
            try {
                sample()
                val after = history.last()
                val updated = r.copy(
                    after = after,
                    problemsAfter = ProblemDetector.detect(after, history.toList(), recentSpeed())
                )
                _report.value = updated
                r.runId?.let { repo.updateRunAfter(it, updated) }
            } finally {
                _running.value = false
            }
        }
    }
}
