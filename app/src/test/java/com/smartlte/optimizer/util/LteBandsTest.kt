package com.smartlte.optimizer.util

import com.smartlte.optimizer.domain.model.LteCell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LteBandsTest {
    @Test fun earfcnToBand() {
        assertEquals(1, LteBands.fromEarfcn(100))
        assertEquals(3, LteBands.fromEarfcn(1300))
        assertEquals(7, LteBands.fromEarfcn(3000))
        assertEquals(8, LteBands.fromEarfcn(3500))
        assertEquals(20, LteBands.fromEarfcn(6300))
        assertEquals(38, LteBands.fromEarfcn(38000))
        assertEquals(40, LteBands.fromEarfcn(38950))
        assertEquals(41, LteBands.fromEarfcn(40000))
    }

    @Test fun unknownEarfcn() {
        assertNull(LteBands.fromEarfcn(100000))
        assertNull(LteBands.fromEarfcn(-1))
    }

    @Test fun eciSplit() {
        val c = LteCell(true, null, null, null, 0x12345603, null, null, emptyList(), null, null, null, null, null, null)
        assertEquals(0x123456, c.enbId)
        assertEquals(0x03, c.localCellId)
    }
}
