package com.smartlte.optimizer.data.speedtest

import kotlin.math.abs

object SpeedMath {
    fun mbps(bytes: Long, nanos: Long): Double =
        if (nanos <= 0) 0.0 else bytes * 8.0 / (nanos / 1e9) / 1e6

    fun average(v: List<Double>): Double? = if (v.isEmpty()) null else v.average()

    /** Mean absolute difference between consecutive RTTs. */
    fun jitter(rtts: List<Double>): Double? =
        if (rtts.size < 2) null else rtts.zipWithNext { a, b -> abs(b - a) }.average()

    fun failPercent(failed: Int, total: Int): Double? =
        if (total <= 0) null else failed * 100.0 / total
}
