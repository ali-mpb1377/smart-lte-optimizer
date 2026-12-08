package com.smartlte.optimizer.ui.speedtest

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartlte.optimizer.data.connectivity.ConnectivityDataSource
import com.smartlte.optimizer.data.repository.HistoryRepository
import com.smartlte.optimizer.data.speedtest.SpeedPhase
import com.smartlte.optimizer.data.speedtest.SpeedServer
import com.smartlte.optimizer.data.speedtest.SpeedStore
import com.smartlte.optimizer.data.speedtest.SpeedTestEngine
import com.smartlte.optimizer.data.telephony.TelephonyDataSource
import com.smartlte.optimizer.domain.model.SpeedResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SpeedUiState(
    val phase: SpeedPhase = SpeedPhase.IDLE,
    val pingDone: Int = 0,
    val pingTotal: Int = 0,
    val liveMbps: Double? = null,
    val result: SpeedResult? = null,
    val message: String? = null
)

class SpeedTestViewModel(app: Application) : AndroidViewModel(app) {
    private val engine = SpeedTestEngine()
    private val conn = ConnectivityDataSource(app)
    private val cellSource = TelephonyDataSource(app)
    private val repo = HistoryRepository.get(app)

    val maxDataMb: Long = engine.maxTotalMb

    private val _ui = MutableStateFlow(SpeedUiState())
    val ui: StateFlow<SpeedUiState> = _ui.asStateFlow()
    private var job: Job? = null

    fun currentWarnings(): List<String> {
        val c = conn.read()
        val w = mutableListOf<String>()
        if (c.transport == null) w += "اتصال فعالی وجود ندارد."
        if (c.vpnActive == true) w += "VPN فعال است؛ نتیجه، مسیر VPN را می‌سنجد، نه خود اتصال LTE."
        if (c.transport == "Wi-Fi") w += "به Wi-Fi وصل هستید؛ نتیجه مربوط به Wi-Fi است."
        return w
    }

    fun start(server: SpeedServer) {
        if (job?.isActive == true) return
        SpeedStore.lastServer = server
        _ui.value = SpeedUiState(phase = SpeedPhase.PING)
        job = viewModelScope.launch {
            try {
                val r = engine.run(server) { p ->
                    when (p) {
                        is SpeedTestEngine.Progress.PhaseStart ->
                            _ui.update { it.copy(phase = p.phase, liveMbps = null) }
                        is SpeedTestEngine.Progress.PingStep ->
                            _ui.update { it.copy(pingDone = p.done, pingTotal = p.total) }
                        is SpeedTestEngine.Progress.Live ->
                            _ui.update { it.copy(liveMbps = p.mbps) }
                    }
                }
                SpeedStore.set(r)
                val cell = withContext(Dispatchers.IO) { cellSource.read() }
                repo.saveSpeed(r, cell)
                _ui.value = SpeedUiState(result = r)
            } catch (e: CancellationException) {
                _ui.value = SpeedUiState(message = "تست لغو شد.")
                throw e
            } catch (e: Exception) {
                _ui.value = SpeedUiState(message = e.message ?: "خطای نامشخص")
            }
        }
    }

    fun cancel() {
        job?.cancel()
    }
}
