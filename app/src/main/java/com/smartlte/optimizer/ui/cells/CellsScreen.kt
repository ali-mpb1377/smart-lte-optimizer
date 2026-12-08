package com.smartlte.optimizer.ui.cells

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartlte.optimizer.domain.analyzer.CellChange
import com.smartlte.optimizer.domain.analyzer.CellStats
import com.smartlte.optimizer.domain.optimizer.CaInfo
import com.smartlte.optimizer.util.LteBands
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun bandLabel(band: Int?): String =
    if (band == null) "Unknown"
    else LteBands.frequencyMhz(band)?.let { "B$band ($it MHz)" } ?: "B$band"

private fun clock(ms: Long): String = SimpleDateFormat("MM-dd HH:mm:ss", Locale.US).format(Date(ms))

@Composable
fun CellsScreen(vm: CellsViewModel = viewModel()) {
    val ui by vm.ui.collectAsState()

    LifecycleResumeEffect(Unit) {
        vm.start()
        onPauseOrDispose { vm.stop() }
    }

    val snap = ui.snapshot
    val serving = snap?.serving
    val analysis = ui.analysis

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("باند و سلول", style = MaterialTheme.typography.headlineMedium)

        if (snap != null && snap.missingPermissions.isNotEmpty()) {
            Section("مجوز لازم است") {
                Text("برای خواندن سلول‌ها، مجوز موقعیت مکانی و وضعیت تلفن را از تب «شبکه» بدهید.")
            }
        }

        Section("سلول فعلی") {
            Line("Band", bandLabel(serving?.bands?.firstOrNull()))
            Line("PCI", serving?.pci?.toString())
            Line("ECI", serving?.eci?.toString())
            Line("eNB ID / Cell ID", if (serving?.enbId != null) "${serving.enbId} / ${serving.localCellId}" else null)
            Line("RSRP", serving?.rsrp?.let { "$it dBm" })
            Line("SINR", serving?.sinr?.let { "$it dB" })
        }

        Section("Carrier Aggregation") { CaRows(analysis?.ca) }

        Section("باندهای قابل مشاهده") {
            val bands = analysis?.bands.orEmpty()
            if (bands.isEmpty()) Text("Unknown")
            bands.forEach { b ->
                Line(
                    bandLabel(b.band) + if (b.hasServing) " ← فعلی" else "",
                    "${b.cells} سلول · بهترین RSRP: ${b.bestRsrp?.let { "$it dBm" } ?: "Unknown"}"
                )
            }
        }

        Section("بررسی و پیشنهاد") {
            Text("سلول‌های مجاور گزارش‌شده: ${snap?.neighbors?.size ?: 0}")
            analysis?.messages?.forEach { Text("• $it") }
            if (analysis == null) Text("Unknown")
        }

        Section("سلول‌هایی که به آن‌ها وصل بوده‌اید") {
            if (ui.stats.isEmpty()) Text("هنوز داده‌ای ثبت نشده. اپ را باز نگه دارید و تست سرعت بگیرید.")
            ui.stats.forEach { StatsRow(it) }
        }

        Section("تغییرات سلول (Cell ID)") {
            if (ui.changes.isEmpty()) Text("تغییری ثبت نشده.")
            ui.changes.forEach { ChangeRow(it) }
            Text(
                "ثبت فقط وقتی اپ باز است انجام می‌شود و دقت آن چند ثانیه است.",
                style = MaterialTheme.typography.bodySmall
            )
        }

        Section("قفل باند / قفل سلول") {
            val context = LocalContext.current
            var engineerMsg by remember { mutableStateOf<String?>(null) }
            val currentBand = serving?.bands?.firstOrNull()?.let { "B$it" } ?: "Unknown"
            Text("باند فعلی شما: $currentBand. قبل از هر تغییر آن را یادداشت کنید.")
            Button(
                onClick = {
                    engineerMsg = EngineerMenu.messageFor(
                        EngineerMenu.openMediaTek(context), EngineerMenu.MTK_CODE
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("منوی مهندسی MediaTek (Band Mode)") }
            Button(
                onClick = {
                    engineerMsg = EngineerMenu.messageFor(
                        EngineerMenu.openPhoneInfo(context), EngineerMenu.PHONE_INFO_CODE
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("اطلاعات تلفن (Phone info، کد 4636)") }
            engineerMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            Text(
                "این‌ها فقط میانبرند: منو را باز می‌کنند و تغییر را خودتان آنجا انجام می‌دهید. " +
                    "MediaTek: Telephony ← Band Mode. اطلاعات تلفن: انتخاب نوع شبکه ترجیحی (مثلاً LTE only). " +
                    "روی همه گوشی‌ها باز نمی‌شوند و گزینه‌های ناشناس را تغییر ندهید.",
                style = MaterialTheme.typography.bodySmall
            )
            Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                Text("قفل باند (غیرقابل اجرا)")
            }
            Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                Text("قفل سلول (غیرقابل اجرا)")
            }
            Text(
                "اندروید API عمومی برای قفل باند یا سلول ندارد؛ این کار به دسترسی سیستمی (مثل Root) نیاز دارد " +
                    "و این اپ بدون Root کار می‌کند. بعضی مدل‌ها منوی مهندسی دارند که خارج از این اپ است؛ " +
                    "وجود آن در مدل شما را نمی‌دانم."
            )
        }
    }
}

@Composable
private fun CaRows(ca: CaInfo?) {
    when {
        ca == null || !ca.known ->
            Text("اطلاعات CA از مودم این دستگاه در دسترس نیست (Unknown).")
        ca.secondary.isNotEmpty() -> {
            Text("فعال: ${ca.secondary.size} سلول ثانویه")
            Text(
                ca.secondary.joinToString(" + ") { c ->
                    c.bands.firstOrNull()?.let { "B$it" } ?: "Unknown"
                }
            )
        }
        else -> Text("سلول ثانویه‌ای گزارش نشد (ممکن است CA فعال نباشد یا مودم گزارش نکند).")
    }
}

@Composable
private fun StatsRow(s: CellStats) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text("ECI ${s.eci ?: "Unknown"} · PCI ${s.pci ?: "Unknown"} · ${s.bands ?: "Band Unknown"}")
        Text(
            "نمونه: ${s.samples} · RSRP میانگین: ${s.avgRsrp?.let { String.format(Locale.US, "%.0f dBm", it) } ?: "Unknown"}" +
                " · سرعت میانگین: ${s.avgDownloadMbps?.let { String.format(Locale.US, "%.1f Mbps", it) } ?: "Unknown"} (${s.speedTests} تست)",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun ChangeRow(c: CellChange) {
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(clock(c.timestampMs), style = MaterialTheme.typography.titleSmall)
        Text(
            "ECI ${c.from.eci ?: "?"} (PCI ${c.from.pci ?: "?"}, ${c.from.bands ?: "?"}) ← " +
                "ECI ${c.to.eci ?: "?"} (PCI ${c.to.pci ?: "?"}, ${c.to.bands ?: "?"})",
            style = MaterialTheme.typography.bodySmall
        )
    }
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
private fun Line(label: String, value: String?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text(value ?: "Unknown")
    }
}
