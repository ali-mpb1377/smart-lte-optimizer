package com.smartlte.optimizer.ui.history

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartlte.optimizer.data.local.OptimizationRunEntity
import com.smartlte.optimizer.data.local.SpeedTestEntity
import com.smartlte.optimizer.util.ChartMath
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun time(ms: Long): String = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(ms))
private fun num(v: Double?, unit: String) = v?.let { String.format(Locale.US, "%.1f %s", it, unit) } ?: "Unknown"
private fun int(v: Int?, unit: String) = v?.let { "$it $unit" } ?: "Unknown"

@Composable
fun HistoryScreen(vm: HistoryViewModel = viewModel()) {
    val samples by vm.samples.collectAsState()
    val speeds by vm.speedTests.collectAsState()
    val runs by vm.runs.collectAsState()
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    // DAO returns newest first; charts need oldest first
    val s = ChartMath.downsample(samples.reversed(), 120)
    val sp = speeds.reversed()

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("تاریخچه", style = MaterialTheme.typography.headlineMedium)
        Text("داده‌ها فقط روی همین گوشی ذخیره می‌شوند. نمونه‌های سیگنال هر ۳۰ ثانیه (فقط وقتی اپ باز است) ثبت و بعد از ۳۰ روز حذف می‌شوند.")

        ChartCard(
            "RSRP (dBm)", s.map { it.rsrp?.toDouble() },
            s.firstOrNull()?.timestampMs, s.lastOrNull()?.timestampMs
        )
        ChartCard(
            "SINR (dB)", s.map { it.sinr?.toDouble() },
            s.firstOrNull()?.timestampMs, s.lastOrNull()?.timestampMs
        )
        ChartCard(
            "سرعت دانلود (Mbps)", sp.map { it.downloadMbps },
            sp.firstOrNull()?.timestampMs, sp.lastOrNull()?.timestampMs
        )

        Text("تست‌های سرعت", style = MaterialTheme.typography.titleMedium)
        if (speeds.isEmpty()) Text("هنوز تستی ثبت نشده.")
        speeds.take(10).forEach { SpeedCard(it) }

        Text("بهبود شبکه (قبل و بعد)", style = MaterialTheme.typography.titleMedium)
        if (runs.isEmpty()) Text("هنوز موردی ثبت نشده.")
        runs.take(10).forEach { RunCard(it) }

        OutlinedButton(
            onClick = { confirmClear = true },
            enabled = samples.isNotEmpty() || speeds.isNotEmpty() || runs.isNotEmpty()
        ) { Text("پاک کردن تاریخچه") }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("پاک کردن تاریخچه") },
            text = { Text("همه نمونه‌های سیگنال، تست‌های سرعت و گزارش‌ها حذف می‌شوند.") },
            confirmButton = { Button(onClick = { confirmClear = false; vm.clearAll() }) { Text("حذف") } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("انصراف") } }
        )
    }
}

@Composable
private fun ChartCard(title: String, values: List<Double?>, firstMs: Long?, lastMs: Long?) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            val nonNull = values.filterNotNull()
            if (nonNull.size < 2) {
                Text("داده کافی نیست (حداقل ۲ نمونه لازم است).")
            } else {
                LineChart(values)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("min ${String.format(Locale.US, "%.1f", nonNull.min())}")
                    Text("max ${String.format(Locale.US, "%.1f", nonNull.max())}")
                }
                if (firstMs != null && lastMs != null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(time(firstMs), style = MaterialTheme.typography.bodySmall)
                        Text(time(lastMs), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

/** Simple line chart; null values break the line (no invented points). */
@Composable
private fun LineChart(values: List<Double?>) {
    val color = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val nonNull = values.filterNotNull()
    var min = nonNull.min()
    var max = nonNull.max()
    if (max - min < 1e-9) { min -= 1.0; max += 1.0 }
    val lo = min
    val hi = max

    Canvas(Modifier.fillMaxWidth().height(140.dp)) {
        val w = size.width
        val h = size.height
        for (i in 0..2) {
            val y = h * i / 2f
            drawLine(grid, Offset(0f, y), Offset(w, y), 1f)
        }
        val n = values.size
        var prev: Offset? = null
        values.forEachIndexed { i, v ->
            if (v == null) {
                prev = null
            } else {
                val x = if (n <= 1) 0f else w * i / (n - 1).toFloat()
                val frac = ((v - lo) / (hi - lo)).toFloat()
                val p = Offset(x, h - frac * h)
                prev?.let { drawLine(color, it, p, 3f) }
                drawCircle(color, 3f, p)
                prev = p
            }
        }
    }
}

@Composable
private fun SpeedCard(t: SpeedTestEntity) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("${time(t.timestampMs)} · ${t.serverName}", style = MaterialTheme.typography.titleSmall)
            Text("Download ${num(t.downloadMbps, "Mbps")} · Upload ${num(t.uploadMbps, "Mbps")}")
            Text("Ping ${num(t.pingMs, "ms")} · Jitter ${num(t.jitterMs, "ms")}")
            Text("RSRP ${int(t.rsrp, "dBm")} · Band ${t.bands ?: "Unknown"} · ${t.networkType ?: "Unknown"}")
        }
    }
}

@Composable
private fun RunCard(r: OptimizationRunEntity) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(time(r.timestampMs), style = MaterialTheme.typography.titleSmall)
            RunRow("RSRP", int(r.beforeRsrp, "dBm"), r.afterTimestampMs?.let { int(r.afterRsrp, "dBm") })
            RunRow("SINR", int(r.beforeSinr, "dB"), r.afterTimestampMs?.let { int(r.afterSinr, "dB") })
            RunRow("تعداد مشکل", r.beforeProblems.toString(), r.afterProblems?.toString())
            if (r.afterTimestampMs == null) Text("بررسی مجدد انجام نشده.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun RunRow(label: String, before: String, after: String?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text("قبل: $before  |  بعد: ${after ?: "—"}")
    }
}
