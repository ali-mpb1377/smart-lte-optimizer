package com.smartlte.optimizer.domain

import com.smartlte.optimizer.domain.analyzer.ProblemDetector
import com.smartlte.optimizer.domain.model.Certainty
import com.smartlte.optimizer.domain.model.ProblemType
import com.smartlte.optimizer.domain.model.SpeedResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedProblemTest {
    private fun speed(dl: Double? = 20.0, ping: Double? = 40.0) =
        SpeedResult(0, "t", dl, 5.0, ping, 3.0, 0.0, 0, emptyList())

    private fun types(speed: SpeedResult?, state: com.smartlte.optimizer.domain.model.HomeState = testState()) =
        ProblemDetector.detect(state, listOf(state), speed).map { it.type }

    @Test fun goodSpeedNoProblems() = assertTrue(types(speed()).isEmpty())

    @Test fun noSpeedDataNoSpeedProblems() = assertTrue(types(null).isEmpty())

    @Test fun slowDownload() = assertTrue(ProblemType.SLOW_DOWNLOAD in types(speed(dl = 1.5)))

    @Test fun highLatency() = assertTrue(ProblemType.HIGH_LATENCY in types(speed(ping = 220.0)))

    @Test fun failedDownloadIsNotReportedAsSlow() = assertTrue(types(speed(dl = null)).isEmpty())

    @Test fun congestionStaysPossibleEvenWithSlowSpeed() {
        val s = testState(testCell(rsrp = -80, rsrq = -17, sinr = 10))
        val p = ProblemDetector.detect(s, listOf(s), speed(dl = 1.0))
        assertEquals(Certainty.POSSIBLE, p.first { it.type == ProblemType.POSSIBLE_CONGESTION }.certainty)
    }
}
