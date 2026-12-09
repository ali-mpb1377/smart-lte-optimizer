package com.smartlte.optimizer.ui.cells

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartlte.optimizer.domain.analyzer.CellChange
import com.smartlte.optimizer.domain.analyzer.CellStats
import com.smartlte.optimizer.domain.analyzer.SignalQuality
import com.smartlte.optimizer.domain.optimizer.CaInfo
import com.smartlte.optimizer.ui.components.AppCard
import com.smartlte.optimizer.ui.components.Expandable
import com.smartlte.optimizer.ui.components.Hint
import com.smartlte.optimizer.ui.components.InfoRow
import com.smartlte.optimizer.ui.components.SectionTitle
import com.smartlte.optimizer.ui.components.levelColorOrNull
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
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("آنتن‌ها", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Hint("گوشی شما به نزدیک‌ترین دکل وصل می‌شود. اینجا می‌بینید به کدام آنتن و باند وصل هستید.")

        if (snap != null && snap.missingPermissions.isNotEmpty()) {
            AppCard(container = MaterialTheme.colorScheme.primaryContainer) {
                SectionTitle("مجوز لازم است")
                Text("برای خواندن آنتن‌ها، مجوز موقعیت مکانی و وضعیت تلفن را از تب «شبکه» بدهید.")
            }
        }

        AppCard {
            SectionTitle("آنتن فعلی")
            Text(
                bandLabel(serving?.bands?.firstOrNull()),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Hint("باند یعنی محدوده فرکانسی که گوشی با آن به دکل وصل است.")
            InfoRow(
                "قدرت سیگنال (RSRP)", serving?.rsrp?.let { "$it dBm" },
                valueColor = levelColorOrNull(SignalQuality.rsrp(serving?.rsrp))
            )
            InfoRow(
                "کیفیت سیگنال (RSRQ)", serving?.rsrq?.let { "$it dB" },
                valueColor = levelColorOrNull(SignalQuality.rsrq(serving?.rsrq))
            )
            InfoRow(
                "نسبت سیگنال به نویز (SINR)", serving?.sinr?.let { "$it dB" },
                valueColor = levelColorOrNull(SignalQuality.sinr(serving?.sinr))
            )
        }

        Expandable("شناسه‌های آنتن فعلی", "PCI، ECI، EARFCN و …") {
            InfoRow("شناسه فیزیکی (PCI)", serving?.pci?.toString())
            InfoRow("شناسه آنتن (ECI)", serving?.eci?.toString())
            InfoRow(
                "دکل / آنتن (eNB / Cell ID)",
                if (serving?.enbId != null) "${serving.enbId} / ${serving.localCellId}" else null
            )
            InfoRow("کد ناحیه (TAC)", serving?.tac?.toString())
            InfoRow("شماره کانال (EARFCN)", serving?.earfcn?.toString())
        }

        AppCard {
            SectionTitle("ترکیب چند باند (Carrier Aggregation)")
            Hint("بعضی گوشی‌ها هم‌زمان به چند باند وصل می‌شوند تا سرعت بالاتر برود.")
            CaRows(analysis?.ca)
        }

        AppCard {
            SectionTitle("باندهایی که اطرافتان دیده می‌شود")
            val bands = analysis?.bands.orEmpty()
            if (bands.isEmpty()) Text("Unknown")
            bands.forEach { b ->
                InfoRow(
                    bandLabel(b.band) + if (b.hasServing) "  ← فعلی" else "",
                    "${b.cells} آنتن · ${b.bestRsrp?.let { "$it dBm" } ?: "Unknown"}"
                )
            }
        }

        AppCard {
            SectionTitle("بررسی و پیشنهاد")
            Hint("آنتن‌های اطراف که گوشی گزارش داده: ${snap?.neighbors?.size ?: 0}")
            analysis?.messages?.forEach { Text("• $it") }
            if (analysis == null) Text("Unknown")
        }

        AppCard {
            SectionTitle("آنتن‌هایی که تا حالا به آن‌ها وصل بوده‌اید")
            if (ui.stats.isEmpty()) Hint("هنوز داده‌ای ثبت نشده. اپ را باز نگه دارید و تست سرعت بگیرید.")
            ui.stats.forEach { StatsRow(it) }
        }

        AppCard {
            SectionTitle("تغییر آنتن")
            if (ui.changes.isEmpty()) Hint("تغییری ثبت نشده.")
            ui.changes.forEach { ChangeRow(it) }
            Hint("ثبت فقط وقتی اپ باز است انجام می‌شود و دقت آن چند ثانیه است.")
        }

        LockCard(currentBand = serving?.bands?.firstOrNull()?.let { "B$it" } ?: "Unknown")
    }
}

@Composable
private fun LockCard(currentBand: String) {
    val context = LocalContext.current
    var msg by remember { mutableStateOf<String?>(null) }
    AppCard {
        SectionTitle("قفل باند و آنتن")
        Text("باند فعلی شما: $currentBand. قبل از هر تغییر آن را یادداشت کنید.")
        Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
            Text("قفل باند (از داخل اپ ممکن نیست)")
        }
        Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
            Text("قفل آنتن (از داخل اپ ممکن نیست)")
        }
        Hint(
            "اندروید به برنامه‌ها اجازه قفل باند یا آنتن نمی‌دهد (نیاز به دسترسی سیستمی یا Root دارد). " +
                "دکمه‌های زیر فقط منوهای مخفی گوشی را برایتان باز می‌کنند و تغییر را خودتان آنجا انجام می‌دهید."
        )
        Button(
            onClick = {
                msg = EngineerMenu.messageFor(EngineerMenu.openMediaTek(context), EngineerMenu.MTK_CODE)
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("منوی مهندسی MediaTek (Band Mode)") }
        Button(
            onClick = {
                msg = EngineerMenu.messageFor(EngineerMenu.openPhoneInfo(context), EngineerMenu.PHONE_INFO_CODE)
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("اطلاعات تلفن (کد 4636)") }
        msg?.let { Hint(it) }
        Hint(
            "MediaTek: مسیر Telephony ← Band Mode. اطلاعات تلفن: انتخاب نوع شبکه ترجیحی (مثلاً LTE only). " +
                "روی همه گوشی‌ها باز نمی‌شوند. گزینه‌هایی که نمی‌شناسید را تغییر ندهید؛ " +
                "انتخاب باند اشتباه می‌تواند گوشی را بدون سرویس کند."
        )
    }
}

@Composable
private fun CaRows(ca: CaInfo?) {
    when {
        ca == null || !ca.known ->
            Text("اطلاعات این بخش از مودم گوشی شما در دسترس نیست (Unknown).")
        ca.secondary.isNotEmpty() -> {
            Text("فعال: ${ca.secondary.size} باند اضافه")
            Text(
                ca.secondary.joinToString(" + ") { c ->
                    c.bands.firstOrNull()?.let { "B$it" } ?: "Unknown"
                }
            )
        }
        else -> Text("باند اضافه‌ای گزارش نشد (ممکن است فعال نباشد یا مودم گزارش نکند).")
    }
}

@Composable
private fun StatsRow(s: CellStats) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text("آنتن ${s.eci ?: "PCI ${s.pci ?: "Unknown"}"} · ${s.bands ?: "باند Unknown"}", fontWeight = FontWeight.Medium)
        Hint(
            "نمونه: ${s.samples} · میانگین RSRP: ${s.avgRsrp?.let { String.format(Locale.US, "%.0f dBm", it) } ?: "Unknown"}" +
                " · میانگین سرعت: ${s.avgDownloadMbps?.let { String.format(Locale.US, "%.1f Mbps", it) } ?: "Unknown"} (${s.speedTests} تست)"
        )
    }
}

@Composable
private fun ChangeRow(c: CellChange) {
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(clock(c.timestampMs), fontWeight = FontWeight.Medium)
        Hint(
            "ECI ${c.from.eci ?: "?"} (${c.from.bands ?: "?"})  ←  " +
                "ECI ${c.to.eci ?: "?"} (${c.to.bands ?: "?"})"
        )
    }
}
