package com.smartlte.optimizer.ui.home

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartlte.optimizer.domain.model.LteCell

@Composable
fun HomeScreen(vm: HomeViewModel = viewModel()) {
    val snap by vm.state.collectAsState()

    LifecycleResumeEffect(Unit) {
        vm.start()
        onPauseOrDispose { vm.stop() }
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("هوشمند آنتن", style = MaterialTheme.typography.headlineMedium) }

        if (snap?.missingPermissions?.isNotEmpty() == true) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("برای خواندن اطلاعات سلول و نوع شبکه، مجوز موقعیت مکانی و وضعیت تلفن لازم است. اطلاعات فقط روی گوشی پردازش می‌شود.")
                        Button(onClick = {
                            launcher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.READ_PHONE_STATE
                                )
                            )
                        }) { Text("اعطای مجوز") }
                    }
                }
            }
        }

        item {
            Section("وضعیت کلی") {
                Info("اپراتور", snap?.operatorName)
                Info("نوع شبکه", snap?.networkType)
            }
        }

        item {
            val c = snap?.serving
            Section("سلول سرویس‌دهنده") { CellRows(c) }
        }

        val neighbors = snap?.neighbors.orEmpty()
        item { Text("سلول‌های مجاور: ${neighbors.size}", style = MaterialTheme.typography.titleMedium) }
        items(neighbors) { n -> Section("PCI ${n.pci ?: "Unknown"}") { CellRows(n) } }
    }
}

@Composable
private fun CellRows(c: LteCell?) {
    Info("RSRP", c?.rsrp?.let { "$it dBm" })
    Info("RSRQ", c?.rsrq?.let { "$it dB" })
    Info("RSSI", c?.rssi?.let { "$it dBm" })
    Info("SINR", c?.sinr?.let { "$it dB" })
    Info("CQI", c?.cqi?.toString())
    Info("PCI", c?.pci?.toString())
    Info("TAC", c?.tac?.toString())
    Info("EARFCN", c?.earfcn?.toString())
    Info("Band", c?.bands?.takeIf { it.isNotEmpty() }?.joinToString { "B$it" }
        ?.let { "$it (${c.bandSource})" })
    Info("ECI", c?.eci?.toString())
    Info("eNB ID", c?.enbId?.toString())
    Info("Cell ID", c?.localCellId?.toString())
    Info("MCC-MNC", if (c?.mcc != null && c.mnc != null) "${c.mcc}-${c.mnc}" else null)
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun Info(label: String, value: String?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text(value ?: "Unknown")
    }
}
