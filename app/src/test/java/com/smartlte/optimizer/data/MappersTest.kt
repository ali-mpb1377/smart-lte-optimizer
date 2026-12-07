package com.smartlte.optimizer.data

import com.smartlte.optimizer.data.repository.Mappers
import com.smartlte.optimizer.domain.model.OptimizationReport
import com.smartlte.optimizer.domain.model.SpeedResult
import com.smartlte.optimizer.domain.testCell
import com.smartlte.optimizer.domain.testState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MappersTest {
    @Test fun sampleKeepsNulls() {
        val e = Mappers.sample(5L, testCell(rsrp = null, sinr = null), null)
        assertNull(e.rsrp)
        assertNull(e.sinr)
        assertNull(e.networkType)
        assertEquals("B3", e.bands)
    }

    @Test fun speedWithoutCell() {
        val r = SpeedResult(1L, "s", 10.0, null, 30.0, 2.0, 0.0, 1234, emptyList())
        val e = Mappers.speed(r, null, null)
        assertEquals(10.0, e.downloadMbps!!, 1e-9)
        assertNull(e.uploadMbps)
        assertNull(e.rsrp)
        assertNull(e.bands)
    }

    @Test fun runBeforeAndAfter() {
        val before = testState(testCell(rsrp = -110))
        val after = testState(testCell(rsrp = -85))
        val report = OptimizationReport(before, emptyList(), emptyList(), null, null)
        val run = Mappers.run(report)
        assertEquals(-110, run.beforeRsrp)
        assertNull(run.afterRsrp)

        val done = Mappers.withAfter(run, report.copy(after = after, problemsAfter = emptyList()))
        assertEquals(-85, done.afterRsrp)
        assertEquals(0, done.afterProblems)
        // without an "after" the run is unchanged
        assertEquals(run, Mappers.withAfter(run, report))
    }
}
