package com.smartlte.optimizer.domain

import com.smartlte.optimizer.domain.analyzer.ProblemDetector
import com.smartlte.optimizer.domain.model.Certainty
import com.smartlte.optimizer.domain.model.ProblemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProblemDetectorTest {
    private fun types(s: com.smartlte.optimizer.domain.model.HomeState, h: List<com.smartlte.optimizer.domain.model.HomeState> = listOf(s)) =
        ProblemDetector.detect(s, h).map { it.type }

    @Test fun goodSignalNoProblems() {
        assertTrue(types(testState()).isEmpty())
    }

    @Test fun weakSignalConfirmed() {
        val p = ProblemDetector.detect(testState(testCell(rsrp = -105)), emptyList())
        assertEquals(Certainty.CONFIRMED, p.first { it.type == ProblemType.WEAK_SIGNAL }.certainty)
    }

    @Test fun interferenceIsOnlyPossible() {
        val p = ProblemDetector.detect(testState(testCell(rsrp = -80, rsrq = -12, sinr = 1)), emptyList())
        assertEquals(Certainty.POSSIBLE, p.first { it.type == ProblemType.INTERFERENCE }.certainty)
        assertTrue(p.none { it.type == ProblemType.POSSIBLE_CONGESTION })
    }

    @Test fun congestionIsOnlyPossible() {
        val p = ProblemDetector.detect(testState(testCell(rsrp = -80, rsrq = -17, sinr = 10)), emptyList())
        assertEquals(Certainty.POSSIBLE, p.first { it.type == ProblemType.POSSIBLE_CONGESTION }.certainty)
    }

    @Test fun unknownValuesProduceNoCellProblems() {
        val t = types(testState(testCell(rsrp = null, rsrq = null, sinr = null)))
        assertTrue(t.isEmpty())
    }

    @Test fun frequentCellChange() {
        val h = listOf(1, 2, 1, 2, 1, 2).map { testState(testCell(eci = it)) }
        assertTrue(ProblemType.UNSTABLE_CELL in types(h.last(), h))
    }

    @Test fun noInternet() {
        assertTrue(ProblemType.NO_INTERNET in types(testState(internet = false)))
        assertTrue(ProblemType.NO_INTERNET in types(testState(transport = null, internet = null)))
    }

    @Test fun internetFlapping() {
        val h = listOf(true, false, true, false, true).map { testState(internet = it) }
        assertTrue(ProblemType.INTERNET_FLAPPING in types(h.last(), h))
    }
}
