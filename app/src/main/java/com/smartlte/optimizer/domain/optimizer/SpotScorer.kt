package com.smartlte.optimizer.domain.optimizer

data class SpotData(
    val id: Long,
    val name: String,
    val rsrp: Int?,
    val sinr: Int?,
    val bands: String?,
    val eci: Int?,
    val downloadMbps: Double?,
    val pingMs: Double?
)

/** complete = RSRP, download and ping were all measured. */
data class ScoredSpot(val spot: SpotData, val score: Double?, val complete: Boolean)

data class SpotRanking(
    val ranked: List<ScoredSpot>,
    val best: ScoredSpot?,
    val messages: List<String>
)

/**
 * Weights (design choice, shown to the user): download 40%, ping 20%, RSRP 20%, SINR 20%.
 * Download and ping are scored relative to the best spot of the session; RSRP and SINR on a fixed scale.
 * A metric that is Unknown is skipped and the remaining weights are renormalised.
 */
object SpotScorer {
    private const val W_DL = 0.4
    private const val W_PING = 0.2
    private const val W_RSRP = 0.2
    private const val W_SINR = 0.2
    private const val CLOSE_POINTS = 5.0

    fun rank(spots: List<SpotData>): SpotRanking {
        val maxDl = spots.mapNotNull { it.downloadMbps }.maxOrNull()
        val minPing = spots.mapNotNull { it.pingMs }.minOrNull()

        val scored = spots.map { s ->
            var wSum = 0.0
            var acc = 0.0
            fun add(w: Double, v: Double?) {
                if (v != null) {
                    wSum += w
                    acc += w * v.coerceIn(0.0, 1.0)
                }
            }
            val dl = s.downloadMbps
            val ping = s.pingMs
            add(W_DL, if (dl != null && maxDl != null && maxDl > 0.0) dl / maxDl else null)
            add(W_PING, if (ping != null && minPing != null) (if (ping <= 0.0) 1.0 else minPing / ping) else null)
            add(W_RSRP, s.rsrp?.let { (it + 120) / 50.0 })
            add(W_SINR, s.sinr?.let { (it + 5) / 30.0 })
            ScoredSpot(
                s,
                if (wSum > 0.0) acc / wSum * 100.0 else null,
                complete = dl != null && ping != null && s.rsrp != null
            )
        }
        val ranked = scored.sortedByDescending { it.score ?: -1.0 }
        val messages = mutableListOf<String>()

        if (spots.size < 2) {
            messages += "حداقل ۲ نقطه لازم است تا بتوان مقایسه کرد."
            return SpotRanking(ranked, null, messages)
        }

        val pool = ranked.filter { it.complete && it.score != null }
        var best: ScoredSpot? = null
        if (pool.size < 2) {
            messages += "حداقل ۲ نقطه با داده کامل (RSRP، سرعت دانلود و Ping) لازم است. " +
                "نقاطی که یکی از این‌ها Unknown است در پیشنهاد نهایی حساب نمی‌شوند."
        } else {
            best = pool[0]
            val gap = pool[0].score!! - pool[1].score!!
            if (gap < CLOSE_POINTS) {
                messages += "تفاوت دو نقطه برتر کم است (کمتر از ۵ امتیاز). ممکن است در عمل فرقی حس نکنید یا نوسان لحظه‌ای باشد."
            }
        }

        messages += "امتیاز بر اساس سرعت دانلود (۴۰٪)، تأخیر (۲۰٪)، RSRP (۲۰٪) و SINR (۲۰٪) است. " +
            "اگر مقداری Unknown باشد، وزن بقیه تقسیم می‌شود."
        if (spots.mapNotNull { it.eci }.distinct().size >= 2) {
            messages += "در نقاط مختلف به سلول‌های متفاوتی وصل شده‌اید؛ بخشی از تفاوت می‌تواند از همین باشد."
        }
        messages += "سرعت به زمان و شلوغی هم بستگی دارد. برای اطمینان، در ساعت دیگری هم تکرار کنید."
        return SpotRanking(ranked, best, messages)
    }
}
