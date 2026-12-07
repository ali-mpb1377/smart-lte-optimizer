package com.smartlte.optimizer.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ChartMathTest {
    @Test fun keepsFirstAndLast() {
        val out = ChartMath.downsample((0 until 100).toList(), 10)
        assertEquals(10, out.size)
        assertEquals(0, out.first())
        assertEquals(99, out.last())
    }

    @Test fun smallListUnchanged() {
        val l = listOf(1, 2, 3)
        assertEquals(l, ChartMath.downsample(l, 10))
    }
}
