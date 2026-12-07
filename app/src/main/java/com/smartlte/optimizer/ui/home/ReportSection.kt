package com.smartlte.optimizer.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.smartlte.optimizer.domain.model.Advice
import com.smartlte.optimizer.domain.model.Certainty
import com.smartlte.optimizer.domain.model.OptimizationReport
import com.smartlte.optimizer.domain.model.Problem

fun LazyListScope.reportItems(
    report: OptimizationReport?,
    busy: Boolean,
    onRecheck: () -> Unit
) {
    if (report == null) return

    item { Text("نتیجه بررسی", style = MaterialTheme.typography.titleLarge) }

    if (report.before.cell.serving == null) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Text(
                    "داده سلول در دسترس نیست (مجوزها را بررسی کنید یا دستگاه پشتیبانی نمی‌کند). تحلیل سیگنال انجام نشد.",
                    Modifier.padding(16.dp)
                )
            }
        }
    }
    if (report.problemsBefore.isEmpty()) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Text("با داده‌های موجود مشکلی تشخیص داده نشد.", Modifier.padding(16.dp))
            }
        }
    }
    items(report.problemsBefore) { ProblemCard(it) }

    if (report.advice.isNotEmpty()) {
        item { Text("اقدامات پیشنهادی", style = MaterialTheme.typography.titleMedium) }
        items(report.advice) { AdviceCard(it) }
    }
    item { BeforeAfterCard(report, busy, onRecheck) }
}

@Composable
private fun ProblemCard(p: Problem) {
    val confirmed = p.certainty == Certainty.CONFIRMED
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                p.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (confirmed) Color(0xFFC62828) else Color(0xFFF9A825)
            )
            Text(if (confirmed) "قطعی (بر اساس داده اندازه‌گیری‌شده)" else "احتمالی")
            Text(p.detail)
        }
    }
}

@Composable
private fun AdviceCard(a: Advice) {
    val context = LocalContext.current
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(a.title, style = MaterialTheme.typography.titleMedium)
            Text(a.detail)
            a.target?.let { t ->
                Button(onClick = { openSettings(context, t) }) { Text("باز کردن تنظیمات") }
            }
        }
    }
}

@Composable
private fun BeforeAfterCard(r: OptimizationReport, busy: Boolean, onRecheck: () -> Unit) {
    val b = r.before
    val a = r.after
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("قبل و بعد", style = MaterialTheme.typography.titleMedium)
            Text("بعد از تغییر در تنظیمات به اپ برگردید و «بررسی مجدد» را بزنید.")
            Cmp("RSRP", b.cell.serving?.rsrp?.let { "$it dBm" }, a?.cell?.serving?.rsrp?.let { "$it dBm" }, a != null)
            Cmp("RSRQ", b.cell.serving?.rsrq?.let { "$it dB" }, a?.cell?.serving?.rsrq?.let { "$it dB" }, a != null)
            Cmp("SINR", b.cell.serving?.sinr?.let { "$it dB" }, a?.cell?.serving?.sinr?.let { "$it dB" }, a != null)
            Cmp("اینترنت", net(b.connectivity.hasInternet), net(a?.connectivity?.hasInternet), a != null)
            Cmp("تعداد مشکل", r.problemsBefore.size.toString(), r.problemsAfter?.size?.toString(), a != null)
            Button(onClick = onRecheck, enabled = !busy) {
                Text(if (busy) "در حال بررسی..." else "بررسی مجدد")
            }
        }
    }
}

private fun net(v: Boolean?): String? = v?.let { if (it) "متصل" else "قطع" }

@Composable
private fun Cmp(label: String, before: String?, after: String?, hasAfter: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text("قبل: ${before ?: "Unknown"}  |  بعد: ${if (hasAfter) (after ?: "Unknown") else "—"}")
    }
}
