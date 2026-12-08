package com.smartlte.optimizer.ui.home

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartlte.optimizer.domain.analyzer.SignalLevel
import com.smartlte.optimizer.domain.analyzer.SignalQuality
import com.smartlte.optimizer.domain.model.ConnectivityInfo
import com.smartlte.optimizer.domain.model.DataSaver
import com.smartlte.optimizer.domain.model.CellSnapshot
import com.smartlte.optimizer.domain.model.LteCell
import com.smartlte.optimizer.domain.model.SettingsTarget
import androidx.compose.ui.platform.LocalContext

private fun levelColor(l: SignalLevel) = when (l) {
    SignalLevel.EXCELLENT -> Color(0xFF2E7D32)
    SignalLevel.GOOD -> Color(0xFF7CB342)
    SignalLevel.FAIR -> Color(0xFFF9A825)
    SignalLevel.POOR -> Color(0xFFC62828)
    SignalLevel.UNKNOWN -> Color(0xFF757575)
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

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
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
                Text("هوشمند آنتن", style = MaterialTheme.typography.headlineMedium)
                if (version != null) Text("نسخه $version", style = MaterialTheme.typography.bodySmall)
            }
        }

        if (cell?.missingPermissions?.isNotEmpty() == true) {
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

        if (cell != null && cell.missingPermissions.isEmpty() && cell.serving == null) {
            item { NoCellCard(cell) }
        }

        // Summary
        item {
            val level = SignalQuality.rsrp(serving?.rsrp)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("کیفیت سیگنال", style = MaterialTheme.typography.titleMedium)
                    Text(
                        level.label,
                        style = MaterialTheme.typography.headlineLarge,
                        color = levelColor(level)
                    )
                    Text("بر اساس RSRP: ${serving?.rsrp?.let { "$it dBm" } ?: "Unknown"}")
                    cell?.servingSource?.takeIf { it != "CellInfo" }?.let {
                        Text(
                            "منبع داده: $it (PCI، ECI و باند ممکن است Unknown باشند)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Info("اپراتور", cell?.operatorName)
                    Info("نوع شبکه", cell?.networkType)
                    Info("Band", serving?.bands?.takeIf { it.isNotEmpty() }?.joinToString { "B$it" })
                }
            }
        }

        item {
            Button(
                onClick = { vm.runOptimization() },
                enabled = !running,
                modifier = Modifier.fillMaxWidth().height(72.dp)
            ) {
                Text(
                    if (running) "در حال بررسی..." else "بهبود خودکار شبکه",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
        reportItems(report, running, vm::recheck)

        // Connectivity
        item { ConnectivityCard(state?.connectivity) }

        // Serving cell
        item { Section("سلول سرویس‌دهنده") { CellRows(serving) } }

        val neighbors = cell?.neighbors.orEmpty()
        item { Text("سلول‌های مجاور: ${neighbors.size}", style = MaterialTheme.typography.titleMedium) }
        items(neighbors) { n -> Section("PCI ${n.pci ?: "Unknown"}") { CellRows(n) } }
    }
}

@Composable
private fun ConnectivityCard(c: ConnectivityInfo?) {
    Section("وضعیت اتصال") {
        Info("اینترنت", c?.hasInternet?.let { if (it) "متصل (تأییدشده)" else "بدون اینترنت" })
        Info("نوع اتصال فعال", c?.transport)
        Info("Mobile Data", c?.mobileDataEnabled?.let { if (it) "روشن" else "خاموش" })
        Info("VPN", c?.vpnActive?.let { if (it) "فعال" else "غیرفعال" })
        Info(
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
private fun CellRows(c: LteCell?) {
    Info("RSRP", c?.rsrp?.let { "$it dBm" }, SignalQuality.rsrp(c?.rsrp))
    Info("RSRQ", c?.rsrq?.let { "$it dB" }, SignalQuality.rsrq(c?.rsrq))
    Info("SINR", c?.sinr?.let { "$it dB" }, SignalQuality.sinr(c?.sinr))
    Info("RSSI", c?.rssi?.let { "$it dBm" })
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
private fun Info(label: String, value: String?, level: SignalLevel? = null) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        if (value == null) {
            Text("Unknown", color = levelColor(SignalLevel.UNKNOWN))
        } else if (level != null && level != SignalLevel.UNKNOWN) {
            Text("$value (${level.label})", color = levelColor(level))
        } else {
            Text(value)
        }
    }
}

@Composable
private fun NoCellCard(cell: CellSnapshot) {
    val context = LocalContext.current
    val lte = cell.rawCellCount - cell.rawNonLteCount
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("چرا سیگنال Unknown است؟", style = MaterialTheme.typography.titleMedium)
            Text("مجوزها داده شده‌اند ولی گوشی سلول LTE سرویس‌دهنده‌ای گزارش نکرد.")
            Text("سلول‌های گزارش‌شده توسط گوشی: ${cell.rawCellCount} (LTE: $lte، غیر LTE: ${cell.rawNonLteCount})")
            cell.rawCellTypes?.let { Text("نوع سلول‌ها: $it") }
            when (cell.locationEnabled) {
                false -> {
                    Text("سرویس موقعیت‌یابی (Location) خاموش است؛ بعضی گوشی‌ها در این حالت اطلاعات سلول نمی‌دهند.")
                    Button(onClick = { openSettings(context, SettingsTarget.LOCATION) }) {
                        Text("باز کردن تنظیمات موقعیت")
                    }
                }
                true -> Text("سرویس موقعیت‌یابی روشن است.")
                null -> Unit
            }
            if (cell.rawCellCount == 0) {
                Text("گوشی هیچ سلولی نداد. این معمولاً به محدودیت سیستم (مثلاً MIUI) یا خاموش بودن Location برمی‌گردد.")
            } else if (lte == 0) {
                Text("فقط سلول غیر LTE (مثلاً 5G) گزارش شد؛ این نسخه فقط LTE را می‌خواند.")
            } else {
                Text("سلول LTE گزارش شد ولی هیچ‌کدام به‌عنوان سلول اصلی علامت نخورده بود.")
            }
        }
    }
}
