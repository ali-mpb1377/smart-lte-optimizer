package com.smartlte.optimizer.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.smartlte.optimizer.domain.model.Advice
import com.smartlte.optimizer.domain.model.Certainty
import com.smartlte.optimizer.domain.model.OptimizationReport
import com.smartlte.optimizer.domain.model.Problem
import com.smartlte.optimizer.ui.components.AppCard
import com.smartlte.optimizer.ui.components.Hint
import com.smartlte.optimizer.ui.components.SectionTitle

fun LazyListScope.reportItems(
    report: OptimizationReport?,
    busy: Boolean,
    onRecheck: () -> Unit
) {
    if (report == null) return

    item { Text("نتیجه بررسی", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }

    if (report.before.cell.serving == null) {
        item {
            AppCard {
                Text(
                    "اطلاعات آنتن در دسترس نیست (مجوزها را بررسی کنید یا دستگاه پشتیبانی نمی‌کند)؛ " +
                        "بنابراین سیگنال تحلیل نشد."
                )
            }
        }
    }
    if (report.problemsBefore.isEmpty()) {
        item {
            AppCard(container = Color(0xFF2E7D32).copy(alpha = 0.10f)) {
                Text("با داده‌های موجود مشکلی پیدا نشد. ✔")
            }
        }
    }
    items(report.problemsBefore) { ProblemCard(it) }

    if (report.advice.isNotEmpty()) {
        item { Text("پیشنهادها", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(report.advice) { AdviceCard(it) }
    }
    item { BeforeAfterCard(report, busy, onRecheck) }
}

@Composable
private fun ProblemCard(p: Problem) {
    val confirmed = p.certainty == Certainty.CONFIRMED
    val color = if (confirmed) Color(0xFFC62828) else Color(0xFFEF9A00)
    AppCard(container = color.copy(alpha = 0.08f)) {
        Text(p.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        Hint(if (confirmed) "قطعی؛ بر اساس داده اندازه‌گیری‌شده" else "احتمالی؛ برای قطعی شدن به بررسی بیشتر نیاز است")
        Text(p.detail)
    }
}

@Composable
private fun AdviceCard(a: Advice) {
    val context = LocalContext.current
    AppCard {
        SectionTitle(a.title)
        Text(a.detail)
        a.target?.let { t ->
            Button(onClick = { openSettings(context, t) }) { Text("باز کردن تنظیمات") }
        }
    }
}

@Composable
private fun BeforeAfterCard(r: OptimizationReport, busy: Boolean, onRecheck: () -> Unit) {
    val b = r.before
    val a = r.after
    AppCard {
        SectionTitle("مقایسه قبل و بعد")
        Hint("بعد از تغییر در تنظیمات به اپ برگردید و «بررسی مجدد» را بزنید.")
        Cmp("قدرت سیگنال (RSRP)", b.cell.serving?.rsrp?.let { "$it dBm" }, a?.cell?.serving?.rsrp?.let { "$it dBm" }, a != null)
        Cmp("کیفیت (RSRQ)", b.cell.serving?.rsrq?.let { "$it dB" }, a?.cell?.serving?.rsrq?.let { "$it dB" }, a != null)
        Cmp("نسبت به نویز (SINR)", b.cell.serving?.sinr?.let { "$it dB" }, a?.cell?.serving?.sinr?.let { "$it dB" }, a != null)
        Cmp("اینترنت", net(b.connectivity.hasInternet), net(a?.connectivity?.hasInternet), a != null)
        Cmp("تعداد مشکل", r.problemsBefore.size.toString(), r.problemsAfter?.size?.toString(), a != null)
        Button(onClick = onRecheck, enabled = !busy) {
            Text(if (busy) "در حال بررسی…" else "بررسی مجدد")
        }
    }
}

private fun net(v: Boolean?): String? = v?.let { if (it) "متصل" else "قطع" }

@Composable
private fun Cmp(label: String, before: String?, after: String?, hasAfter: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text("قبل: ${before ?: "Unknown"}   بعد: ${if (hasAfter) (after ?: "Unknown") else "—"}")
    }
}
