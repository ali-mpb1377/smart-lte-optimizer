package com.smartlte.optimizer.ui.speedtest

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
import androidx.compose.material3.RadioButton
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
import com.smartlte.optimizer.data.speedtest.SpeedPhase
import com.smartlte.optimizer.data.speedtest.SpeedServers
import com.smartlte.optimizer.domain.model.SpeedResult
import java.util.Locale

private fun fmt(v: Double?, unit: String): String =
    v?.let { String.format(Locale.US, "%.1f %s", it, unit) } ?: "Unknown"

private fun validateCustom(dl: String, ul: String, ping: String): String? {
    if (dl.isBlank() || ping.isBlank()) return "آدرس دانلود و Ping الزامی است."
    val all = listOf(dl, ul, ping).filter { it.isNotBlank() }
    if (all.any { !it.startsWith("https://") }) return "آدرس‌ها باید با https:// شروع شوند."
    return null
}

@Composable
fun SpeedTestScreen(vm: SpeedTestViewModel = viewModel()) {
    val ui by vm.ui.collectAsState()

    var useCustom by rememberSaveable { mutableStateOf(false) }
    var dl by rememberSaveable { mutableStateOf("") }
    var ul by rememberSaveable { mutableStateOf("") }
    var pg by rememberSaveable { mutableStateOf("") }
    var showConsent by rememberSaveable { mutableStateOf(false) }

    val running = ui.phase != SpeedPhase.IDLE
    val customError = if (useCustom) validateCustom(dl, ul, pg) else null
    val server = if (useCustom) SpeedServers.custom(dl, ul.ifBlank { null }, pg) else SpeedServers.cloudflare

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("تست سرعت", style = MaterialTheme.typography.headlineMedium)

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("سرور تست", style = MaterialTheme.typography.titleMedium)
                Row { RadioButton(selected = !useCustom, onClick = { useCustom = false }, enabled = !running); Text("Cloudflare") }
                Row { RadioButton(selected = useCustom, onClick = { useCustom = true }, enabled = !running); Text("سرور دلخواه (https)") }
                if (useCustom) {
                    OutlinedTextField(dl, { dl = it }, label = { Text("آدرس دانلود (می‌تواند {bytes} داشته باشد)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(ul, { ul = it }, label = { Text("آدرس آپلود POST (اختیاری)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(pg, { pg = it }, label = { Text("آدرس Ping (پاسخ کوچک)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    customError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            }
        }

        if (!running) {
            Button(
                onClick = { showConsent = true },
                enabled = customError == null,
                modifier = Modifier.fillMaxWidth().height(64.dp)
            ) { Text("شروع تست سرعت", style = MaterialTheme.typography.titleLarge) }
        } else {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val label = when (ui.phase) {
                        SpeedPhase.PING -> "Ping (${ui.pingDone}/${ui.pingTotal})"
                        SpeedPhase.DOWNLOAD -> "در حال تست دانلود"
                        SpeedPhase.UPLOAD -> "در حال تست آپلود"
                        SpeedPhase.IDLE -> ""
                    }
                    Text(label, style = MaterialTheme.typography.titleMedium)
                    if (ui.phase != SpeedPhase.PING) {
                        Text(fmt(ui.liveMbps, "Mbps"), style = MaterialTheme.typography.headlineLarge)
                    }
                    OutlinedButton(onClick = { vm.cancel() }) { Text("لغو") }
                }
            }
        }

        ui.message?.let { Text(it) }
        ui.result?.let { ResultCard(it) }
    }

    if (showConsent) {
        val warnings = remember { vm.currentWarnings() }
        AlertDialog(
            onDismissRequest = { showConsent = false },
            title = { Text("شروع تست سرعت") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("این تست حداکثر حدود ${vm.maxDataMb} مگابایت از اینترنت شما مصرف می‌کند و به سرور «${server.name}» وصل می‌شود.")
                    warnings.forEach { Text("• $it") }
                }
            },
            confirmButton = {
                Button(onClick = { showConsent = false; vm.start(server) }) { Text("شروع") }
            },
            dismissButton = {
                TextButton(onClick = { showConsent = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun ResultCard(r: SpeedResult) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("نتیجه (${r.serverName})", style = MaterialTheme.typography.titleMedium)
            Row_("Download", fmt(r.downloadMbps, "Mbps"))
            Row_("Upload", fmt(r.uploadMbps, "Mbps"))
            Row_("Ping", fmt(r.pingMs, "ms"))
            Row_("Jitter", fmt(r.jitterMs, "ms"))
            Row_("خطای درخواست‌ها (تقریب Packet Loss)", fmt(r.requestFailPercent, "%"))
            Row_("مصرف اینترنت", fmt(r.bytesUsed / 1_000_000.0, "MB"))
            r.errors.forEach { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun Row_(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text(value)
    }
}
