package com.smartlte.optimizer.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartlte.optimizer.data.local.OptimizationRunEntity
import com.smartlte.optimizer.data.local.SignalSampleEntity
import com.smartlte.optimizer.data.local.SpeedTestEntity
import com.smartlte.optimizer.data.repository.HistoryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = HistoryRepository.get(app)

    val samples: StateFlow<List<SignalSampleEntity>> =
        repo.samples().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val speedTests: StateFlow<List<SpeedTestEntity>> =
        repo.speedTests().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val runs: StateFlow<List<OptimizationRunEntity>> =
        repo.runs().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun clearAll() {
        viewModelScope.launch { repo.clearAll() }
    }
}
