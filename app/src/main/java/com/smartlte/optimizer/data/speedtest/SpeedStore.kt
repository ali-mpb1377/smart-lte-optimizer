package com.smartlte.optimizer.data.speedtest

import com.smartlte.optimizer.domain.model.SpeedResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** In-memory holder of the latest result. Replaced by Room in the history step. */
object SpeedStore {
    private val _last = MutableStateFlow<SpeedResult?>(null)
    val last: StateFlow<SpeedResult?> = _last.asStateFlow()
    fun set(r: SpeedResult) { _last.value = r }

    /** Server of the latest test; the spot finder reuses it. */
    @Volatile var lastServer: SpeedServer = SpeedServers.cloudflare
}
