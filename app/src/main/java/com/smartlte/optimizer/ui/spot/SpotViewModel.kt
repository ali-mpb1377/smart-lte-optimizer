package com.smartlte.optimizer.ui.spot

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartlte.optimizer.data.connectivity.ConnectivityDataSource
import com.smartlte.optimizer.data.local.SpotMeasurementEntity
import com.smartlte.optimizer.data.repository.HistoryRepository
import com.smartlte.optimizer.data.repository.Mappers
import com.smartlte.optimizer.data.speedtest.SpeedStore
import com.smartlte.optimizer.data.speedtest.SpeedTestEngine
import com.smartlte.optimizer.data.telephony.TelephonyDataSource
import com.smartlte.optimizer.domain.analyzer.SignalAggregate
import com.smartlte.optimizer.domain.model.LteCell
import com.smartlte.optimizer.domain.optimizer.SpotData
import com.smartlte.optimizer.domain.optimizer.SpotRanking
import com.smartlte.optimizer.domain.optimizer.SpotScorer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SpotPhase { IDLE, SIGNAL, SPEED }

private data class Busy(
    val phase: SpotPhase = SpotPhase.IDLE,
    val live: Double? = null,
    val message: String? = null
)

data class SpotUi(
    val phase: SpotPhase = SpotPhase.IDLE,
    val liveMbps: Double? = null,
    val message: String? = null,
    val sessionId: Long = 0,
    val spots: List<SpotMeasurementEntity> = emptyList(),
    val ranking: SpotRanking? = null
)

class SpotViewModel(app: Application) : AndroidViewModel(app) {
    private val source = TelephonyDataSource(app)
    private val conn = ConnectivityDataSource(app)
    private val repo = HistoryRepository.get(app)

    // Lighter than the main speed test: shorter, smaller caps
    private val cfg = SpeedTestEngine.Config(
        pingCount = 8, downloadMillis = 5000, uploadMillis = 4000,
        maxDownloadBytes = 15_000_000, maxUploadBytes = 5_000_000
    )
    private val engine = SpeedTestEngine(cfg)

    private val busy = MutableStateFlow(Busy())
    private val sessionOverride = MutableStateFlow<Long?>(null)
    private var job: Job? = null

    val serverName: String get() = SpeedStore.lastServer.name

    fun maxDataMb(includeUpload: Boolean): Long =
        (cfg.maxDownloadBytes + if (includeUpload) cfg.maxUploadBytes else 0L) / 1_000_000

    val ui: StateFlow<SpotUi> = combine(repo.spots(300), sessionOverride, busy) { all, override, b ->
        val sid = override ?: all.firstOrNull()?.sessionId ?: 0L
        val inSession = all.filter { it.sessionId == sid }.sortedBy { it.timestampMs }
        SpotUi(
            phase = b.phase,
            liveMbps = b.live,
            message = b.message,
            sessionId = sid,
            spots = inSession,
            ranking = if (inSession.isEmpty()) null else SpotScorer.rank(inSession.map {
                SpotData(it.id, it.name, it.rsrp, it.sinr, it.bands, it.eci, it.downloadMbps, it.pingMs)
            })
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SpotUi())

    fun currentWarnings(): List<String> {
        val c = conn.read()
        val w = mutableListOf<String>()
        if (c.transport == null) w += "اتصال فعالی وجود ندارد."
        if (c.vpnActive == true) w += "VPN فعال است؛ نتیجه، مسیر VPN را می‌سنجد، نه خود اتصال LTE."
        if (c.transport == "Wi-Fi") w += "به Wi-Fi وصل هستید؛ برای سنجش آنتن موبایل، Wi-Fi را خاموش کنید."
        return w
    }

    fun newSession() {
        if (busy.value.phase != SpotPhase.IDLE) return
        sessionOverride.value = System.currentTimeMillis()
        busy.value = Busy()
    }

    fun delete(id: Long) {
        viewModelScope.launch { repo.deleteSpot(id) }
    }

    fun cancel() {
        job?.cancel()
    }

    fun measure(name: String, includeUpload: Boolean) {
        if (job?.isActive == true) return
        val current = ui.value
        val cleanName = name.trim().ifBlank { "جای ${current.spots.size + 1}" }
        val server = SpeedStore.lastServer.let { if (includeUpload) it else it.copy(uploadUrl = null) }

        job = viewModelScope.launch {
            try {
                val sid = current.sessionId.takeIf { it != 0L }
                    ?: System.currentTimeMillis().also { sessionOverride.value = it }

                busy.value = Busy(SpotPhase.SIGNAL)
                val cells = mutableListOf<LteCell?>()
                repeat(5) { i ->
                    cells.add(withContext(Dispatchers.Default) { source.read() }.serving)
                    if (i < 4) delay(1000)
                }
                val agg = SignalAggregate.of(cells)

                busy.value = Busy(SpotPhase.SPEED)
                val r = engine.run(server) { p ->
                    when (p) {
                        is SpeedTestEngine.Progress.PhaseStart -> busy.update { it.copy(live = null) }
                        is SpeedTestEngine.Progress.PingStep -> Unit
                        is SpeedTestEngine.Progress.Live -> busy.update { it.copy(live = p.mbps) }
                    }
                }
                repo.saveSpot(Mappers.spot(sid, cleanName, agg, r))

                val note = when {
                    cells.all { it == null } -> " (اطلاعات آنتن در دسترس نبود؛ مجوزها را بررسی کنید)"
                    r.errors.isNotEmpty() -> " (${r.errors.first()})"
                    else -> ""
                }
                busy.value = Busy(message = "«$cleanName» ذخیره شد$note")
            } catch (e: CancellationException) {
                busy.value = Busy(message = "اندازه‌گیری لغو شد.")
                throw e
            } catch (e: Exception) {
                busy.value = Busy(message = e.message ?: "خطای نامشخص")
            }
        }
    }
}
