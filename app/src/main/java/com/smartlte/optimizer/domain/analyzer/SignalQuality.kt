package com.smartlte.optimizer.domain.analyzer

enum class SignalLevel(val label: String) {
    EXCELLENT("عالی"), GOOD("خوب"), FAIR("متوسط"), POOR("ضعیف"), UNKNOWN("Unknown")
}

/** Common industry thresholds for LTE metrics. */
object SignalQuality {
    fun rsrp(v: Int?): SignalLevel = when {
        v == null -> SignalLevel.UNKNOWN
        v >= -80 -> SignalLevel.EXCELLENT
        v >= -90 -> SignalLevel.GOOD
        v >= -100 -> SignalLevel.FAIR
        else -> SignalLevel.POOR
    }

    fun rsrq(v: Int?): SignalLevel = when {
        v == null -> SignalLevel.UNKNOWN
        v >= -10 -> SignalLevel.EXCELLENT
        v >= -15 -> SignalLevel.GOOD
        v >= -20 -> SignalLevel.FAIR
        else -> SignalLevel.POOR
    }

    fun sinr(v: Int?): SignalLevel = when {
        v == null -> SignalLevel.UNKNOWN
        v >= 20 -> SignalLevel.EXCELLENT
        v >= 13 -> SignalLevel.GOOD
        v >= 0 -> SignalLevel.FAIR
        else -> SignalLevel.POOR
    }
}
