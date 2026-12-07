package com.smartlte.optimizer.domain

import com.smartlte.optimizer.domain.analyzer.CellHistory
import com.smartlte.optimizer.domain.analyzer.CellKey
import com.smartlte.optimizer.domain.analyzer.CellSample
import com.smartlte.optimizer.domain.analyzer.SpeedPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CellHistoryTest {
    private fun s(t: Long, eci: Int?, rsrp: Int? = -90, pci: Int? = 1) =
        CellSample(t, eci, pci, "B3", rsrp, null)

    @Test fun keyPrefersEciThenPci() {
        assertEquals("5", CellKey.of(5, 9))
        assertEquals("p9", CellKey.of(null, 9))
        assertNull(CellKey.of(null, null))
    }

    @Test fun detectsChanges() {
        val ch = CellHistory.changes(listOf(s(1, 10), s(2, 10), s(3, 20), s(4, 20), s(5, 10)))
        assertEquals(2, ch.size)
        assertEquals(3L, ch[0].timestampMs)
        assertEquals(10, ch[0].from.eci)
        assertEquals(20, ch[0].to.eci)
    }

    @Test fun unknownCellsAreSkippedNotCountedAsChange() {
        val ch = CellHistory.changes(listOf(s(1, 10), s(2, null, pci = null), s(3, 10)))
        assertEquals(0, ch.size)
    }

    @Test fun statsAverageAndSpeed() {
        val st = CellHistory.stats(
            listOf(s(1, 10, -80), s(2, 10, -100), s(3, 20, -70)),
            listOf(SpeedPoint(10, 1, 10.0), SpeedPoint(10, 1, 20.0), SpeedPoint(10, 1, null))
        )
        val a = st.first { it.key == "10" }
        assertEquals(2, a.samples)
        assertEquals(-90.0, a.avgRsrp!!, 1e-9)
        assertEquals(2, a.speedTests)
        assertEquals(15.0, a.avgDownloadMbps!!, 1e-9)
        val b = st.first { it.key == "20" }
        assertNull(b.avgDownloadMbps)
        assertEquals(0, b.speedTests)
    }
}
