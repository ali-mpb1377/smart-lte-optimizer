package com.smartlte.optimizer.domain.analyzer

data class CellSample(
    val timestampMs: Long,
    val eci: Int?,
    val pci: Int?,
    val bands: String?,
    val rsrp: Int?,
    val sinr: Int?
)

data class SpeedPoint(val eci: Int?, val pci: Int?, val downloadMbps: Double?)

data class CellChange(val timestampMs: Long, val from: CellSample, val to: CellSample)

data class CellStats(
    val key: String,
    val eci: Int?,
    val pci: Int?,
    val bands: String?,
    val samples: Int,
    val avgRsrp: Double?,
    val avgSinr: Double?,
    val speedTests: Int,
    val avgDownloadMbps: Double?
)

object CellHistory {

    /** Samples must be in chronological order. Accuracy is limited by the sampling cadence. */
    fun changes(samples: List<CellSample>): List<CellChange> {
        val out = mutableListOf<CellChange>()
        var prev: CellSample? = null
        for (s in samples) {
            val key = CellKey.of(s.eci, s.pci) ?: continue
            val p = prev
            if (p != null && CellKey.of(p.eci, p.pci) != key) out += CellChange(s.timestampMs, p, s)
            prev = s
        }
        return out
    }

    fun stats(samples: List<CellSample>, speeds: List<SpeedPoint>): List<CellStats> {
        val sampleGroups = samples
            .mapNotNull { s -> CellKey.of(s.eci, s.pci)?.let { it to s } }
            .groupBy({ it.first }, { it.second })
        val speedGroups = speeds
            .mapNotNull { s -> CellKey.of(s.eci, s.pci)?.let { it to s } }
            .groupBy({ it.first }, { it.second })

        return (sampleGroups.keys + speedGroups.keys).map { key ->
            val ss = sampleGroups[key].orEmpty()
            val sp = speedGroups[key].orEmpty()
            val dl = sp.mapNotNull { it.downloadMbps }
            val rsrp = ss.mapNotNull { it.rsrp }
            val sinr = ss.mapNotNull { it.sinr }
            CellStats(
                key = key,
                eci = ss.lastOrNull()?.eci ?: sp.firstOrNull()?.eci,
                pci = ss.lastOrNull()?.pci ?: sp.firstOrNull()?.pci,
                bands = ss.lastOrNull { it.bands != null }?.bands,
                samples = ss.size,
                avgRsrp = rsrp.takeIf { it.isNotEmpty() }?.average(),
                avgSinr = sinr.takeIf { it.isNotEmpty() }?.average(),
                speedTests = dl.size,
                avgDownloadMbps = dl.takeIf { it.isNotEmpty() }?.average()
            )
        }
    }
}
