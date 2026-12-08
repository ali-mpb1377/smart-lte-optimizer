package com.smartlte.optimizer.domain

import com.smartlte.optimizer.domain.analyzer.SignalAggregate
import com.smartlte.optimizer.domain.optimizer.SpotData
import com.smartlte.optimizer.domain.optimizer.SpotScorer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotScorerTest {
    private fun spot(
        id: Long, rsrp: Int? = -85, sinr: Int? = 15, dl: Double? = 20.0, ping: Double? = 40.0, eci: Int? = 1
    ) = SpotData(id, "s$id", rsrp, sinr, "B3", eci, dl, ping)

    @Test fun needsTwoSpots() {
        val r = SpotScorer.rank(listOf(spot(1)))
        assertNull(r.best)
        assertTrue(r.messages.any { "۲ نقطه" in it })
    }

    @Test fun picksClearlyBetterSpot() {
        val good = spot(1, rsrp = -85, sinr = 15, dl = 20.0, ping = 40.0)
        val bad = spot(2, rsrp = -105, sinr = 3, dl = 5.0, ping = 90.0)
        val r = SpotScorer.rank(listOf(bad, good))
        assertEquals(1L, r.best?.spot?.id)
        assertEquals(1L, r.ranked.first().spot.id)
        assertTrue(r.ranked[0].score!! > r.ranked[1].score!!)
    }

    @Test fun incompleteSpotIsNotRecommended() {
        val noSpeed = spot(1, rsrp = -70, sinr = 25, dl = null, ping = null)
        val ok = spot(2)
        val r = SpotScorer.rank(listOf(noSpeed, ok))
        assertNull(r.best) // only one complete spot -> cannot compare fairly
        assertNotNull(r.ranked.first { it.spot.id == 1L }.score) // still scored from signal only
        assertTrue(!r.ranked.first { it.spot.id == 1L }.complete)
    }

    @Test fun unknownSinrRenormalisesWeights() {
        val a = spot(1, sinr = null)
        val b = spot(2, sinr = null, dl = 10.0, ping = 80.0, rsrp = -100)
        val r = SpotScorer.rank(listOf(a, b))
        assertEquals(1L, r.best?.spot?.id)
        assertTrue(r.ranked.all { it.score != null })
    }

    @Test fun closeScoresAreFlagged() {
        val r = SpotScorer.rank(listOf(spot(1), spot(2)))
        assertTrue(r.messages.any { "تفاوت" in it })
    }

    @Test fun differentCellsAreMentioned() {
        val r = SpotScorer.rank(listOf(spot(1, eci = 1), spot(2, eci = 2)))
        assertTrue(r.messages.any { "سلول" in it })
    }

    @Test fun medianOddEvenEmpty() {
        assertEquals(-95, SignalAggregate.median(listOf(-90, -100, null, -95)))
        assertEquals(-95, SignalAggregate.median(listOf(-90, -100)))
        assertNull(SignalAggregate.median(listOf(null, null)))
    }

    @Test fun aggregateKeepsUnknownAsNull() {
        val a = SignalAggregate.of(listOf(null, null))
        assertNull(a.rsrp)
        assertNull(a.bands)
        val b = SignalAggregate.of(listOf(testCell(rsrp = -90), testCell(rsrp = -100), testCell(rsrp = -80)))
        assertEquals(-90, b.rsrp)
        assertEquals("B3", b.bands)
    }
}
