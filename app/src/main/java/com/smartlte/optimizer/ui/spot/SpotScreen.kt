package com.smartlte.optimizer.ui.spot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartlte.optimizer.domain.optimizer.ScoredSpot
import com.smartlte.optimizer.ui.components.AppCard
import com.smartlte.optimizer.ui.components.Hint
import com.smartlte.optimizer.ui.components.SectionTitle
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
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("بهترین جای آنتن در خانه", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Hint("سیگنال در هر جای خانه فرق می‌کند. اینجا چند جا را امتحان می‌کنید تا بهترین جا مشخص شود.")

        AppCard {
            SectionTitle("چطور کار می‌کند؟")
            Text("1. در جایی که می‌خواهید امتحان کنید بایستید و گوشی را ثابت نگه دارید.")
            Text("2. یک نام برای آن جا بنویسید (مثلاً «اتاق خواب، کنار پنجره»).")
            Text("3. «اندازه‌گیری این جا» را بزنید و صبر کنید.")
            Text("4. همین کار را در حداقل 2 جای دیگر تکرار کنید تا مقایسه انجام شود.")
        }

        AppCard {
            OutlinedTextField(
                name, { name = it }, label = { Text("نام این جا") },
                singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth()
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("شامل تست آپلود (مصرف بیشتر)")
                Switch(checked = includeUpload, onCheckedChange = { includeUpload = it }, enabled = !busy)
            }
            Hint("سرور: ${vm.serverName} (همان سرور آخرین تست سرعت)")
            if (!busy) {
                Button(
                    onClick = { showConsent = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) { Text("اندازه‌گیری این جا", fontWeight = FontWeight.Bold) }
            } else {
                Text(
                    when (ui.phase) {
                        SpotPhase.SIGNAL -> "در حال خواندن سیگنال (5 ثانیه)…"
                        SpotPhase.SPEED -> "در حال تست سرعت: ${f(ui.liveMbps, "Mbps")}"
                        SpotPhase.IDLE -> ""
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedButton(onClick = { vm.cancel() }) { Text("لغو") }
            }
        }

        ui.message?.let { Text(it) }

        val ranking = ui.ranking
        if (ranking != null) {
            Text("جاهای امتحان‌شده", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (ranking.best != null) {
                AppCard(container = Color(0xFF2E7D32).copy(alpha = 0.12f)) {
                    Hint("⭐ بهترین جا")
                    Text(
                        ranking.best.spot.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            ranking.ranked.forEachIndexed { i, s ->
                SpotCard(i + 1, s, s.spot.id == bestId, busy) { vm.delete(s.spot.id) }
            }
            ranking.messages.forEach { Hint("• $it") }
        }

        OutlinedButton(onClick = { vm.newSession() }, enabled = !busy && ui.spots.isNotEmpty()) {
            Text("شروع جلسه جدید")
        }
    }

    if (showConsent) {
        val warnings = remember { vm.currentWarnings() }
        AlertDialog(
            onDismissRequest = { showConsent = false },
            title = { Text("اندازه‌گیری این جا") },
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
    AppCard {
        Text(
            "#$rank ${if (isBest) "⭐ " else ""}${sp.name}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text("امتیاز: " + (s.score?.let { String.format(Locale.US, "%.0f از 100", it) } ?: "Unknown"))
        Hint("قدرت سیگنال (RSRP): ${sp.rsrp?.let { "$it dBm" } ?: "Unknown"}  ·  SINR: ${sp.sinr?.let { "$it dB" } ?: "Unknown"}")
        Hint("دانلود: ${f(sp.downloadMbps, "Mbps")}  ·  Ping: ${f(sp.pingMs, "ms")}")
        Hint("باند: ${sp.bands ?: "Unknown"}  ·  شناسه آنتن (ECI): ${sp.eci ?: "Unknown"}")
        if (!s.complete) Hint("داده ناقص است؛ در انتخاب بهترین جا حساب نمی‌شود.")
        TextButton(onClick = onDelete, enabled = !busy) { Text("حذف") }
    }
}
