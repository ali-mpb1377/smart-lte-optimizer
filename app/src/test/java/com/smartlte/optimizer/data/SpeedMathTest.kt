package com.smartlte.optimizer.data

import com.smartlte.optimizer.data.speedtest.SpeedMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpeedMathTest {
    @Test fun mbps() {
        assertEquals(8.0, SpeedMath.mbps(1_000_000, 1_000_000_000), 1e-9)
        assertEquals(0.0, SpeedMath.mbps(1000, 0), 1e-9)
    }

    @Test fun jitter() {
        assertEquals(10.0, SpeedMath.jitter(listOf(10.0, 20.0, 10.0))!!, 1e-9)
        assertNull(SpeedMath.jitter(listOf(10.0)))
        assertNull(SpeedMath.jitter(emptyList()))
    }

    @Test fun average() {
        assertEquals(20.0, SpeedMath.average(listOf(10.0, 30.0))!!, 1e-9)
        assertNull(SpeedMath.average(emptyList()))
    }

    @Test fun failPercent() {
        assertEquals(20.0, SpeedMath.failPercent(2, 10)!!, 1e-9)
        assertNull(SpeedMath.failPercent(0, 0))
    }
}
