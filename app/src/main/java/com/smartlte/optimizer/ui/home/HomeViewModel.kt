package com.smartlte.optimizer.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartlte.optimizer.data.connectivity.ConnectivityDataSource
import com.smartlte.optimizer.data.telephony.TelephonyDataSource
import com.smartlte.optimizer.domain.model.HomeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val cellSource = TelephonyDataSource(app)
    private val connSource = ConnectivityDataSource(app)
    private val _state = MutableStateFlow<HomeState?>(null)
    val state: StateFlow<HomeState?> = _state.asStateFlow()
    private var job: Job? = null

    fun start() {
        if (job?.isActive == true) return
        job = viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                _state.value = HomeState(cellSource.read(), connSource.read())
                delay(3000)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }
}
