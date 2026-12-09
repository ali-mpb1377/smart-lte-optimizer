package com.smartlte.optimizer.domain

import com.smartlte.optimizer.domain.analyzer.CellStats
import com.smartlte.optimizer.domain.model.CellSnapshot
import com.smartlte.optimizer.domain.model.LteCell
import com.smartlte.optimizer.domain.optimizer.BestCellAdvisor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BestCellAdvisorTest {
    private fun snap(
        serving: LteCell? = testCell(rsrp = -100, eci = 100, pci = 1),
        neighbors: List<LteCell> = emptyList(),
        secondary: List<LteCell> = emptyList()
    ) = CellSnapshot(0, "Irancell", "LTE", serving, neighbors, emptyList(), secondary)

    private fun nb(rsrp: Int?, pci: Int, band: Int = 7) =
        testCell(rsrp = rsrp, eci = null, pci = pci).copy(registered = false, bands = listOf(band))

    private fun stats(key: String, eci: Int, tests: Int, dl: Double?) =
        CellStats(key, eci, 1, "B3", 10, -90.0, null, tests, dl)

    @Test fun strongerNeighborNeedsHysteresis() {
        val a = BestCellAdvisor.analyze(snap(neighbors = listOf(nb(-94, 2))), emptyList())
        assertNotNull(a.strongerNeighbor) // exactly +6 dB
        val b = BestCellAdvisor.analyze(snap(neighbors = listOf(nb(-96, 2))), emptyList())
        assertNull(b.strongerNeighbor)
    }

    @Test fun noNeighborsGivesLimitationMessageNotInvention() {
        val a = BestCellAdvisor.analyze(snap(), emptyList())
        assertNull(a.strongerNeighbor)
        assertTrue(a.messages.any { "اطراف" in it })
    }

    @Test fun neighborsWithoutSignalCannotBeCompared() {
        val a = BestCellAdvisor.analyze(snap(neighbors = listOf(nb(null, 2))), emptyList())
        assertNull(a.strongerNeighbor)
    }

    @Test fun unknownServingRsrp() {
        val a = BestCellAdvisor.analyze(
            snap(serving = testCell(rsrp = null), neighbors = listOf(nb(-70, 2))), emptyList()
        )
        assertNull(a.strongerNeighbor)
    }

    @Test fun noServingCell() {
        val a = BestCellAdvisor.analyze(snap(serving = null), emptyList())
        assertTrue(a.bands.isEmpty())
        assertEquals(1, a.messages.size)
    }

    @Test fun bandsAreGroupedAndSortedByBestRsrp() {
        val a = BestCellAdvisor.analyze(
            snap(neighbors = listOf(nb(-80, 2, band = 7), nb(-85, 3, band = 7))), emptyList()
        )
        assertEquals(7, a.bands.first().band)
        assertEquals(2, a.bands.first().cells)
        assertEquals(-80, a.bands.first().bestRsrp)
        assertTrue(a.bands.any { it.band == 3 && it.hasServing })
    }

    @Test fun caUnknownWhenNoStatusReported() {
        assertFalse(BestCellAdvisor.analyze(snap(), emptyList()).ca.known)
    }

    @Test fun caActiveWhenSecondaryReported() {
        val sec = nb(-90, 5, band = 7).copy(connectionStatus = 2)
        val a = BestCellAdvisor.analyze(
            snap(serving = testCell().copy(connectionStatus = 1), secondary = listOf(sec)), emptyList()
        )
        assertTrue(a.ca.known)
        assertEquals(1, a.ca.secondary.size)
    }

    @Test fun historyBestNeedsEnoughTestsAndClearGap() {
        val few = BestCellAdvisor.analyze(
            snap(), listOf(stats("100", 100, 1, 50.0), stats("200", 200, 1, 5.0))
        )
        assertNull(few.historyBest)

        val close = BestCellAdvisor.analyze(
            snap(), listOf(stats("100", 100, 3, 10.0), stats("200", 200, 3, 11.0))
        )
        assertNull(close.historyBest)

        val clear = BestCellAdvisor.analyze(
            snap(), listOf(stats("100", 100, 3, 5.0), stats("200", 200, 3, 20.0))
        )
        assertEquals("200", clear.historyBest?.key)
    }
}
