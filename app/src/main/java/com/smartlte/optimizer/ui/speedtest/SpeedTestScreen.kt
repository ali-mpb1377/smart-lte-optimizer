package com.smartlte.optimizer.ui.speedtest

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartlte.optimizer.data.speedtest.SpeedPhase
import com.smartlte.optimizer.data.speedtest.SpeedServers
import com.smartlte.optimizer.domain.model.SpeedResult
import com.smartlte.optimizer.ui.components.AppCard
import com.smartlte.optimizer.ui.components.Hint
import com.smartlte.optimizer.ui.components.InfoRow
import com.smartlte.optimizer.ui.components.SectionTitle
import java.util.Locale

private fun num(v: Double?): String = v?.let { String.format(Locale.US, "%.1f", it) } ?: "Unknown"

private fun validateCustom(dl: String, ul: String, ping: String): String? {
    if (dl.isBlank() || ping.isBlank()) return "آدرس دانلود و آدرس Ping الزامی است."
    val all = listOf(dl, ul, ping).filter { it.isNotBlank() }
    if (all.any { !it.startsWith("https://") }) return "همه آدرس‌ها باید با https:// شروع شوند."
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
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("تست سرعت", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Hint("سرعت واقعی دانلود و آپلود و تأخیر (Ping) اینترنت شما را می‌سنجد.")

        if (!running) {
            Button(
                onClick = { showConsent = true },
                enabled = customError == null,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().height(64.dp)
            ) { Text("شروع تست سرعت", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        } else {
            AppCard {
                val label = when (ui.phase) {
                    SpeedPhase.PING -> "در حال سنجش تأخیر (${ui.pingDone} از ${ui.pingTotal})"
                    SpeedPhase.DOWNLOAD -> "در حال تست دانلود"
                    SpeedPhase.UPLOAD -> "در حال تست آپلود"
                    SpeedPhase.IDLE -> ""
                }
                SectionTitle(label)
                if (ui.phase != SpeedPhase.PING) {
                    Text(
                        "${num(ui.liveMbps)} Mbps",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedButton(onClick = { vm.cancel() }) { Text("لغو") }
            }
        }

        ui.message?.let { Text(it) }
        ui.result?.let { ResultCards(it) }

        AppCard {
            SectionTitle("سرور تست")
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = !useCustom, onClick = { useCustom = false }, enabled = !running)
                Text("Cloudflare (پیش‌فرض)")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = useCustom, onClick = { useCustom = true }, enabled = !running)
                Text("سرور دلخواه (فقط https)")
            }
            if (useCustom) {
                OutlinedTextField(
                    dl, { dl = it }, label = { Text("آدرس دانلود (می‌تواند {bytes} داشته باشد)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    ul, { ul = it }, label = { Text("آدرس آپلود (POST، اختیاری)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    pg, { pg = it }, label = { Text("آدرس Ping (پاسخ کوچک)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                customError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
            Hint("اگر Cloudflare روی اینترنت شما باز نمی‌شود، سرور دلخواه بگذارید.")
        }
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
private fun ResultCards(r: SpeedResult) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Tile("دانلود", num(r.downloadMbps), "Mbps")
        Tile("آپلود", num(r.uploadMbps), "Mbps")
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Tile("تأخیر (Ping)", num(r.pingMs), "ms")
        Tile("نوسان تأخیر (Jitter)", num(r.jitterMs), "ms")
    }
    AppCard {
        Hint("سرور: ${r.serverName}")
        InfoRow("خطای درخواست‌ها (تقریب Packet Loss)", r.requestFailPercent?.let { String.format(Locale.US, "%.1f%%", it) })
        InfoRow("مصرف اینترنت این تست", String.format(Locale.US, "%.1f MB", r.bytesUsed / 1_000_000.0))
        r.errors.forEach { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun RowScope.Tile(title: String, value: String, unit: String) {
    AppCard(Modifier.weight(1f)) {
        Hint(title)
        Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Hint(unit)
    }
}
