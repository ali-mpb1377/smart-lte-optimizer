package com.smartlte.optimizer.domain.optimizer

import com.smartlte.optimizer.domain.analyzer.CellKey
import com.smartlte.optimizer.domain.analyzer.CellStats
import com.smartlte.optimizer.domain.model.CellSnapshot
import com.smartlte.optimizer.domain.model.LteCell
import java.util.Locale

data class BandInfo(val band: Int?, val cells: Int, val bestRsrp: Int?, val hasServing: Boolean)

/** known = the modem reports connection status at all. */
data class CaInfo(val known: Boolean, val secondary: List<LteCell>)

data class CellAnalysis(
    val bands: List<BandInfo>,
    val strongerNeighbor: LteCell?,
    val historyBest: CellStats?,
    val ca: CaInfo,
    val messages: List<String>
)

/**
 * Compares only what was really measured. The app can NOT force the phone onto a cell or band
 * (no public API, needs system access), so every result here is informational.
 */
object BestCellAdvisor {
    const val HYSTERESIS_DB = 6
    private const val MIN_TESTS_PER_CELL = 2
    private const val SIGNIFICANT_RATIO = 1.2

    fun analyze(snap: CellSnapshot, stats: List<CellStats>): CellAnalysis {
        val serving = snap.serving
        val neighbors = snap.neighbors
        val messages = mutableListOf<String>()

        val visible = listOfNotNull(serving) + neighbors
        val bands = visible
            .groupBy { it.bands.firstOrNull() }
            .map { (band, cells) ->
                BandInfo(
                    band = band,
                    cells = cells.size,
                    bestRsrp = cells.mapNotNull { it.rsrp }.maxOrNull(),
                    hasServing = cells.any { it === serving }
                )
            }
            .sortedByDescending { it.bestRsrp ?: Int.MIN_VALUE }

        val caKnown = (visible + snap.secondaryServing).any { it.connectionStatus != null }
        val ca = CaInfo(caKnown, snap.secondaryServing)

        if (serving == null) {
            messages += "آنتن فعلی شناسایی نشد (مجوزها یا پشتیبانی دستگاه را بررسی کنید)."
            return CellAnalysis(bands, null, null, ca, messages)
        }

        val sRsrp = serving.rsrp
        var stronger: LteCell? = null
        if (sRsrp == null) {
            messages += "قدرت سیگنال آنتن فعلی (RSRP) Unknown است؛ مقایسه با آنتن‌های اطراف ممکن نیست."
        } else if (neighbors.isEmpty()) {
            messages += "آنتن اطرافی گزارش نشد. این معمولاً محدودیت مودم یا دستگاه است، نه خطای اپ."
        } else if (neighbors.none { it.rsrp != null }) {
            messages += "آنتن‌های اطراف سیگنال گزارش نکرده‌اند؛ مقایسه ممکن نیست."
        } else {
            stronger = neighbors
                .filter { (it.rsrp ?: Int.MIN_VALUE) >= sRsrp + HYSTERESIS_DB }
                .maxByOrNull { it.rsrp ?: Int.MIN_VALUE }
            if (stronger != null) {
                val diff = (stronger.rsrp ?: sRsrp) - sRsrp
                val band = stronger.bands.firstOrNull()?.let { "B$it" } ?: "Unknown"
                messages += "آنتن اطراف با PCI ${stronger.pci ?: "Unknown"} (Band $band) حدود $diff dB قوی‌تر از آنتن فعلی است. " +
                    "انتخاب آنتن با مودم و شبکه است؛ اپ نمی‌تواند گوشی را به آن وصل کند."
            } else {
                messages += "آنتن فعلی از آنتن‌های اطرافِ قابل مشاهده ضعیف‌تر نیست (آستانه $HYSTERESIS_DB dB)."
            }
        }

        val qualified = stats
            .filter { it.speedTests >= MIN_TESTS_PER_CELL && it.avgDownloadMbps != null }
            .sortedByDescending { it.avgDownloadMbps }
        var historyBest: CellStats? = null
        if (qualified.size >= 2 &&
            qualified[0].avgDownloadMbps!! > qualified[1].avgDownloadMbps!! * SIGNIFICANT_RATIO
        ) {
            val best = qualified[0]
            historyBest = best
            val avg = String.format(Locale.US, "%.1f", best.avgDownloadMbps)
            messages += if (best.key == CellKey.of(serving.eci, serving.pci)) {
                "در تست‌های شما، آنتن فعلی بهترین سرعت را داشته (میانگین $avg Mbps)."
            } else {
                "در تست‌های قبلی، آنتن ${best.eci ?: "PCI ${best.pci}"} (Band ${best.bands ?: "Unknown"}) " +
                    "سرعت بهتری داشته (میانگین $avg Mbps). سرعت به زمان و شلوغی هم بستگی دارد."
            }
        } else {
            messages += "برای مقایسه آنتن‌ها از روی سرعت، روی هر آنتن حداقل $MIN_TESTS_PER_CELL تست سرعت لازم است."
        }

        return CellAnalysis(bands, stronger, historyBest, ca, messages)
    }
}
