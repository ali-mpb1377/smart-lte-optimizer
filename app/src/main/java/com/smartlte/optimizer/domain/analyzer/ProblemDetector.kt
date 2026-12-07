package com.smartlte.optimizer.domain.analyzer

import com.smartlte.optimizer.domain.model.Certainty
import com.smartlte.optimizer.domain.model.HomeState
import com.smartlte.optimizer.domain.model.LteCell
import com.smartlte.optimizer.domain.model.Problem
import com.smartlte.optimizer.domain.model.ProblemType

/**
 * Pure function over measured data. Congestion is never reported as CONFIRMED:
 * without throughput/latency data it can only be a POSSIBLE cause.
 * Speed / latency / packet-loss problems are added once the speed test exists.
 */
object ProblemDetector {

    fun detect(current: HomeState, history: List<HomeState>): List<Problem> {
        val out = mutableListOf<Problem>()
        val conn = current.connectivity
        val c = current.cell.serving

        if (conn.transport == null || conn.hasInternet == false) {
            out += Problem(
                ProblemType.NO_INTERNET, Certainty.CONFIRMED,
                "اینترنت در دسترس نیست",
                "سیستم اندروید اتصال فعال و تأییدشده‌ای گزارش نمی‌کند."
            )
        }

        if (c != null) {
            val rsrp = c.rsrp
            val rsrq = c.rsrq
            val sinr = c.sinr
            val strong = rsrp != null && rsrp >= -95

            if (rsrp != null && rsrp < -100) {
                out += Problem(
                    ProblemType.WEAK_SIGNAL, Certainty.CONFIRMED,
                    "سیگنال ضعیف", "RSRP برابر $rsrp dBm است (ضعیف‌تر از -100)."
                )
            }
            if ((rsrq != null && rsrq < -20) || (sinr != null && sinr < 0)) {
                out += Problem(
                    ProblemType.LOW_QUALITY, Certainty.CONFIRMED,
                    "کیفیت سیگنال پایین",
                    "RSRQ: ${rsrq ?: "Unknown"} dB، SINR: ${sinr ?: "Unknown"} dB."
                )
            }
            if (strong && sinr != null && sinr < 3) {
                out += Problem(
                    ProblemType.INTERFERENCE, Certainty.POSSIBLE,
                    "احتمال تداخل رادیویی",
                    "سیگنال قوی است ولی SINR پایین ($sinr dB). این الگو معمولاً نشانه تداخل است، اما قطعی نیست."
                )
            }
            if (strong && rsrq != null && rsrq < -15 && (sinr == null || sinr >= 3)) {
                out += Problem(
                    ProblemType.POSSIBLE_CONGESTION, Certainty.POSSIBLE,
                    "احتمال شلوغی دکل",
                    "سیگنال قوی ولی RSRQ پایین ($rsrq dB). برای قطعی شدن به تست سرعت نیاز است."
                )
            }
        }

        val keys = history.mapNotNull { h -> h.cell.serving?.let(::cellKey) }
        val cellChanges = keys.zipWithNext().count { (a, b) -> a != b }
        if (keys.size >= 5 && cellChanges >= 3) {
            out += Problem(
                ProblemType.UNSTABLE_CELL, Certainty.CONFIRMED,
                "تغییر مکرر سلول",
                "$cellChanges بار تغییر سلول در بازه اخیر ثبت شد. اگر در حال حرکت بوده‌اید طبیعی است."
            )
        }

        val net = history.mapNotNull { it.connectivity.hasInternet }
        val flaps = net.zipWithNext().count { (a, b) -> a != b }
        if (net.size >= 5 && flaps >= 2) {
            out += Problem(
                ProblemType.INTERNET_FLAPPING, Certainty.CONFIRMED,
                "قطع و وصل اینترنت",
                "وضعیت اینترنت در بازه اخیر $flaps بار تغییر کرد."
            )
        }
        return out
    }

    private fun cellKey(c: LteCell): String? = when {
        c.eci != null -> c.eci.toString()
        c.pci != null -> "${c.pci}/${c.earfcn}"
        else -> null
    }
}
