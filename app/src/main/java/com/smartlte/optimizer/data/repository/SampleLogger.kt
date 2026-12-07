package com.smartlte.optimizer.data.repository

import android.content.Context
import com.smartlte.optimizer.domain.analyzer.CellKey
import com.smartlte.optimizer.domain.model.CellSnapshot

/**
 * Logs a sample every 30 s, plus immediately when the serving cell changes
 * (so cell changes are visible in the history). Call from the main thread only.
 */
class SampleLogger private constructor(private val repo: HistoryRepository) {
    private var lastLoggedMs = 0L
    private var lastKey: String? = null

    suspend fun offer(cell: CellSnapshot) {
        val c = cell.serving ?: return
        val key = CellKey.of(c.eci, c.pci)
        val changed = key != null && lastKey != null && key != lastKey
        if (key != null) lastKey = key
        val due = cell.timestampMs - lastLoggedMs >= 30_000L
        if (changed || due) {
            lastLoggedMs = cell.timestampMs
            repo.logSample(cell)
        }
    }

    companion object {
        @Volatile private var instance: SampleLogger? = null
        fun get(context: Context): SampleLogger = instance ?: synchronized(this) {
            instance ?: SampleLogger(HistoryRepository.get(context)).also { instance = it }
        }
    }
}
