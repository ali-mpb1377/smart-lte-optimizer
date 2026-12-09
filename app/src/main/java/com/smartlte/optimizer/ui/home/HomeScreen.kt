package com.smartlte.optimizer.ui.home

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartlte.optimizer.domain.analyzer.SignalLevel
import com.smartlte.optimizer.domain.analyzer.SignalQuality
import com.smartlte.optimizer.domain.model.CellSnapshot
import com.smartlte.optimizer.domain.model.ConnectivityInfo
import com.smartlte.optimizer.domain.model.DataSaver
import com.smartlte.optimizer.domain.model.LteCell
import com.smartlte.optimizer.domain.model.SettingsTarget
import com.smartlte.optimizer.ui.components.AppCard
import com.smartlte.optimizer.ui.components.Expandable
import com.smartlte.optimizer.ui.components.Hint
import com.smartlte.optimizer.ui.components.InfoRow
import com.smartlte.optimizer.ui.components.SectionTitle
import com.smartlte.optimizer.ui.components.SignalBars
import com.smartlte.optimizer.ui.components.levelColor
import com.smartlte.optimizer.ui.components.levelColorOrNull

private fun levelSentence(l: SignalLevel) = when (l) {
    SignalLevel.EXCELLENT -> "سیگنال عالی است؛ اینترنت باید روان باشد."
    SignalLevel.GOOD -> "سیگنال خوب است."
    SignalLevel.FAIR -> "سیگنال متوسط است؛ گاهی ممکن است اینترنت کند شود."
    SignalLevel.POOR -> "سیگنال ضعیف است و اینترنت احتمالاً کند یا ناپایدار است. جای دیگری از خانه را امتحان کنید."
    SignalLevel.UNKNOWN -> "اطلاعات سیگنال در دسترس نیست."
}

private fun transportLabel(t: String?): String? = when (t) {
    null -> null
    "Cellular" -> "داده همراه"
    "Wi-Fi" -> "Wi-Fi"
    "Ethernet" -> "کابل شبکه"
    else -> t
}

@Composable
fun HomeScreen(vm: HomeViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val report by vm.report.collectAsState()
    val running by vm.running.collectAsState()

    LifecycleResumeEffect(Unit) {
        vm.start()
        onPauseOrDispose { vm.stop() }
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    val cell = state?.cell
    val serving = cell?.serving
    val level = SignalQuality.rsrp(serving?.rsrp)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Header() }

        if (cell != null && cell.missingPermissions.isNotEmpty()) {
            item {
                PermissionCard {
                    launcher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.READ_PHONE_STATE
                        )
                    )
                }
            }
        }

        if (cell != null && cell.missingPermissions.isEmpty() && cell.serving == null) {
            item { NoAntennaCard(cell) }
        }

        item { HeroCard(level, cell, serving) }
        item { ImproveButton(running) { vm.runOptimization() } }

        reportItems(report, running, vm::recheck)

        item { ConnectivityCard(state?.connectivity) }

        item {
            Expandable("جزئیات فنی", "برای کاربران حرفه‌ای؛ اطلاعات کامل آنتن فعلی") {
                TechnicalRows(serving)
                Hint("آنتن‌های اطراف: ${cell?.neighbors?.size ?: 0} (فهرست کامل در تب «آنتن»)")
            }
        }
    }
}

@Composable
private fun Header() {
    val context = LocalContext.current
    val version = remember {
        try {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        } catch (e: Exception) {
            null
        }
    }
    Column {
        Text("آنتن هوشمند", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Hint(listOfNotNull("وضعیت اینترنت موبایل شما", version?.let { "نسخه $it" }).joinToString(" · "))
    }
}

@Composable
private fun PermissionCard(onGrant: () -> Unit) {
    AppCard(container = MaterialTheme.colorScheme.primaryContainer) {
        SectionTitle("برای شروع، مجوز لازم است")
        Text(
            "اپ برای خواندن اطلاعات آنتن به دو مجوز نیاز دارد: «موقعیت مکانی» (فقط چون اندروید برای خواندن آنتن‌ها " +
                "آن را لازم می‌داند؛ مکان شما ذخیره نمی‌شود) و «وضعیت تلفن». همه داده‌ها فقط روی گوشی می‌ماند."
        )
        Button(onClick = onGrant) { Text("اعطای مجوز") }
    }
}

@Composable
private fun HeroCard(level: SignalLevel, cell: CellSnapshot?, serving: LteCell?) {
    val color = levelColor(level)
    val tint = color.copy(alpha = 0.12f).compositeOver(MaterialTheme.colorScheme.surface)
    AppCard(container = tint) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SignalBars(level)
            Column {
                Text("کیفیت سیگنال", style = MaterialTheme.typography.bodyMedium)
                Text(
                    level.label,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
        }
        Text(levelSentence(level), style = MaterialTheme.typography.bodyLarge)
        Hint(
            "قدرت سیگنال (RSRP): ${serving?.rsrp?.let { "$it dBm" } ?: "Unknown"}  ·  " +
                "${cell?.operatorName ?: "Unknown"}  ·  ${cell?.networkType ?: "Unknown"}  ·  " +
                (serving?.bands?.firstOrNull()?.let { "B$it" } ?: "Unknown")
        )
        cell?.servingSource?.takeIf { it != "CellInfo" }?.let {
            Hint("منبع داده: $it (برخی شناسه‌ها مثل PCI و باند ممکن است Unknown باشند)")
        }
    }
}

@Composable
private fun ImproveButton(running: Boolean, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Button(
            onClick = onClick,
            enabled = !running,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().height(64.dp)
        ) {
            Text(
                if (running) "در حال بررسی…" else "بهبود خودکار شبکه",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        Hint("مشکل اتصال را پیدا می‌کند و راه‌حل پیشنهاد می‌دهد. خودش هیچ تنظیمی را تغییر نمی‌دهد.")
    }
}

@Composable
private fun ConnectivityCard(c: ConnectivityInfo?) {
    AppCard {
        SectionTitle("وضعیت اتصال")
        InfoRow(
            "اینترنت",
            c?.hasInternet?.let { if (it) "متصل" else "قطع" },
            valueColor = c?.hasInternet?.let { if (it) Color(0xFF2E7D32) else Color(0xFFC62828) }
        )
        InfoRow("اتصال فعال", transportLabel(c?.transport))
        InfoRow("داده همراه (Mobile Data)", c?.mobileDataEnabled?.let { if (it) "روشن" else "خاموش" })
        InfoRow("VPN", c?.vpnActive?.let { if (it) "فعال" else "غیرفعال" })
        InfoRow(
            "صرفه‌جویی داده",
            when (c?.dataSaver) {
                DataSaver.OFF -> "خاموش"
                DataSaver.ON -> "روشن"
                DataSaver.ON_APP_ALLOWED -> "روشن (این اپ مجاز است)"
                else -> null
            }
        )
    }
}

@Composable
private fun TechnicalRows(c: LteCell?) {
    InfoRow(
        "قدرت سیگنال (RSRP)", c?.rsrp?.let { "$it dBm" },
        hint = "هرچه به صفر نزدیک‌تر، بهتر", valueColor = levelColorOrNull(SignalQuality.rsrp(c?.rsrp))
    )
    InfoRow(
        "کیفیت سیگنال (RSRQ)", c?.rsrq?.let { "$it dB" },
        hint = "هرچه به صفر نزدیک‌تر، بهتر", valueColor = levelColorOrNull(SignalQuality.rsrq(c?.rsrq))
    )
    InfoRow(
        "نسبت سیگنال به نویز (SINR)", c?.sinr?.let { "$it dB" },
        hint = "عدد بزرگ‌تر بهتر است", valueColor = levelColorOrNull(SignalQuality.sinr(c?.sinr))
    )
    InfoRow("قدرت کل (RSSI)", c?.rssi?.let { "$it dBm" })
    InfoRow("شاخص کیفیت (CQI)", c?.cqi?.toString())
    InfoRow(
        "باند فرکانسی",
        c?.bands?.takeIf { it.isNotEmpty() }?.joinToString { "B$it" }?.let { "$it (${c.bandSource})" }
    )
    InfoRow("شناسه فیزیکی (PCI)", c?.pci?.toString())
    InfoRow("کد ناحیه (TAC)", c?.tac?.toString())
    InfoRow("شماره کانال (EARFCN)", c?.earfcn?.toString())
    InfoRow("شناسه آنتن (ECI)", c?.eci?.toString())
    InfoRow("شناسه دکل (eNB ID)", c?.enbId?.toString())
    InfoRow("شناسه آنتن در دکل (Cell ID)", c?.localCellId?.toString())
    InfoRow("MCC-MNC", if (c?.mcc != null && c.mnc != null) "${c.mcc}-${c.mnc}" else null)
}

@Composable
private fun NoAntennaCard(cell: CellSnapshot) {
    val context = LocalContext.current
    val lte = cell.rawCellCount - cell.rawNonLteCount
    AppCard {
        SectionTitle("چرا اطلاعات سیگنال Unknown است؟")
        Text("مجوزها داده شده‌اند ولی گوشی هیچ آنتن LTE اصلی گزارش نکرد.")
        Hint("آنتن‌های گزارش‌شده توسط گوشی: ${cell.rawCellCount} (LTE: $lte، غیر LTE: ${cell.rawNonLteCount})")
        cell.rawCellTypes?.let { Hint("نوع آنتن‌ها: $it") }
        when (cell.locationEnabled) {
            false -> {
                Text("سرویس موقعیت‌یابی (Location) خاموش است؛ بعضی گوشی‌ها در این حالت اطلاعات آنتن نمی‌دهند.")
                Button(onClick = { openSettings(context, SettingsTarget.LOCATION) }) {
                    Text("باز کردن تنظیمات موقعیت")
                }
            }
            true -> Hint("سرویس موقعیت‌یابی روشن است.")
            null -> Unit
        }
        if (cell.rawCellCount == 0) {
            Text("گوشی هیچ آنتنی نداد. این معمولاً به محدودیت سیستم (مثلاً MIUI) یا خاموش بودن Location برمی‌گردد.")
        } else if (lte == 0) {
            Text("فقط آنتن غیر LTE (مثلاً 5G) گزارش شد؛ این نسخه فقط LTE را می‌خواند.")
        } else {
            Text("آنتن LTE گزارش شد ولی هیچ‌کدام به‌عنوان آنتن اصلی علامت نخورده بود.")
        }
    }
}
