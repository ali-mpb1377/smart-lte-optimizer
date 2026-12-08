package com.smartlte.optimizer.domain.analyzer

import com.smartlte.optimizer.domain.model.LteCell
import kotlin.math.roundToInt

data class AggregatedSignal(
    val rsrp: Int?, val rsrq: Int?, val sinr: Int?,
    val bands: String?, val eci: Int?, val pci: Int?
)

/** Reduces a few consecutive readings to one value per metric (median), to dampen noise. */
object SignalAggregate {

    fun median(values: List<Int?>): Int? {
        val v = values.filterNotNull().sorted()
        if (v.isEmpty()) return null
        val m = v.size / 2
        return if (v.size % 2 == 1) v[m] else ((v[m - 1] + v[m]) / 2.0).roundToInt()
    }

    fun of(cells: List<LteCell?>): AggregatedSignal {
        val known = cells.filterNotNull()
        val id = known.lastOrNull()
        return AggregatedSignal(
            rsrp = median(known.map { it.rsrp }),
            rsrq = median(known.map { it.rsrq }),
            sinr = median(known.map { it.sinr }),
            bands = id?.bands?.takeIf { it.isNotEmpty() }?.joinToString(",") { "B$it" },
            eci = id?.eci,
            pci = id?.pci
        )
    }
}
