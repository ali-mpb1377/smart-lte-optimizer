package com.smartlte.optimizer.ui.spot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartlte.optimizer.domain.optimizer.ScoredSpot
import java.util.Locale

private fun f(v: Double?, unit: String) =
    v?.let { String.format(Locale.US, "%.1f %s", it, unit) } ?: "Unknown"

@Composable
fun SpotScreen(vm: SpotViewModel = viewModel()) {
    val ui by vm.ui.collectAsState()
    var name by rememberSaveable { mutableStateOf("") }
    var includeUpload by rememberSaveable { mutableStateOf(false) }
    var showConsent by rememberSaveable { mutableStateOf(false) }
    val busy = ui.phase != SpotPhase.IDLE
    val bestId = ui.ranking?.best?.spot?.id

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("بهترین نقطه آنتن", style = MaterialTheme.typography.headlineMedium)

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "در هر نقطه از خانه بایستید، گوشی را در همان حالت و ارتفاع ثابت نگه دارید، " +
                        "نام نقطه را بنویسید و اندازه‌گیری کنید. بعد از ۲ نقطه یا بیشتر مقایسه انجام می‌شود."
                )
                OutlinedTextField(
                    name, { name = it }, label = { Text("نام نقطه (مثلاً اتاق خواب، کنار پنجره)") },
                    singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth()
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("شامل تست آپلود (مصرف بیشتر)")
                    Switch(checked = includeUpload, onCheckedChange = { includeUpload = it }, enabled = !busy)
                }
                Text("سرور: ${vm.serverName} (همان سرور آخرین تست سرعت)", style = MaterialTheme.typography.bodySmall)
                if (!busy) {
                    Button(
                        onClick = { showConsent = true },
                        modifier = Modifier.fillMaxWidth().height(56.dp)
                    ) { Text("اندازه‌گیری این نقطه") }
                } else {
                    Text(
                        when (ui.phase) {
                            SpotPhase.SIGNAL -> "در حال خواندن سیگنال (۵ ثانیه)..."
                            SpotPhase.SPEED -> "در حال تست سرعت: ${f(ui.liveMbps, "Mbps")}"
                            SpotPhase.IDLE -> ""
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedButton(onClick = { vm.cancel() }) { Text("لغو") }
                }
            }
        }

        ui.message?.let { Text(it) }

        val ranking = ui.ranking
        if (ranking != null) {
            Text("نقاط این جلسه", style = MaterialTheme.typography.titleMedium)
            if (ranking.best != null) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("⭐ بهترین نقطه", style = MaterialTheme.typography.titleSmall)
                        Text(ranking.best.spot.name, style = MaterialTheme.typography.headlineSmall)
                    }
                }
            }
            ranking.ranked.forEachIndexed { i, s ->
                SpotCard(i + 1, s, s.spot.id == bestId, busy) { vm.delete(s.spot.id) }
            }
            ranking.messages.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
        }

        OutlinedButton(onClick = { vm.newSession() }, enabled = !busy && ui.spots.isNotEmpty()) {
            Text("شروع جلسه جدید")
        }
    }

    if (showConsent) {
        val warnings = remember { vm.currentWarnings() }
        AlertDialog(
            onDismissRequest = { showConsent = false },
            title = { Text("اندازه‌گیری نقطه") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("این اندازه‌گیری حداکثر حدود ${vm.maxDataMb(includeUpload)} مگابایت اینترنت مصرف می‌کند و به سرور «${vm.serverName}» وصل می‌شود.")
                    warnings.forEach { Text("• $it") }
                }
            },
            confirmButton = {
                Button(onClick = { showConsent = false; vm.measure(name, includeUpload); name = "" }) { Text("شروع") }
            },
            dismissButton = { TextButton(onClick = { showConsent = false }) { Text("انصراف") } }
        )
    }
}

@Composable
private fun SpotCard(rank: Int, s: ScoredSpot, isBest: Boolean, busy: Boolean, onDelete: () -> Unit) {
    val sp = s.spot
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "#$rank ${if (isBest) "⭐ " else ""}${sp.name} · امتیاز: " +
                    (s.score?.let { String.format(Locale.US, "%.0f", it) } ?: "Unknown"),
                style = MaterialTheme.typography.titleSmall
            )
            Text("RSRP ${sp.rsrp?.let { "$it dBm" } ?: "Unknown"} · SINR ${sp.sinr?.let { "$it dB" } ?: "Unknown"}")
            Text("Download ${f(sp.downloadMbps, "Mbps")} · Ping ${f(sp.pingMs, "ms")}")
            Text("Band ${sp.bands ?: "Unknown"} · ECI ${sp.eci ?: "Unknown"}", style = MaterialTheme.typography.bodySmall)
            if (!s.complete) Text("داده ناقص؛ در پیشنهاد نهایی حساب نمی‌شود.", style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = onDelete, enabled = !busy) { Text("حذف") }
        }
    }
}
