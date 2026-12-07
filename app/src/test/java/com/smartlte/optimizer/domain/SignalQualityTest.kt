package com.smartlte.optimizer.domain

import com.smartlte.optimizer.domain.analyzer.SignalLevel
import com.smartlte.optimizer.domain.analyzer.SignalQuality
import org.junit.Assert.assertEquals
import org.junit.Test

class SignalQualityTest {
    @Test fun rsrp() {
        assertEquals(SignalLevel.UNKNOWN, SignalQuality.rsrp(null))
        assertEquals(SignalLevel.EXCELLENT, SignalQuality.rsrp(-80))
        assertEquals(SignalLevel.GOOD, SignalQuality.rsrp(-85))
        assertEquals(SignalLevel.FAIR, SignalQuality.rsrp(-100))
        assertEquals(SignalLevel.POOR, SignalQuality.rsrp(-101))
    }

    @Test fun rsrq() {
        assertEquals(SignalLevel.EXCELLENT, SignalQuality.rsrq(-9))
        assertEquals(SignalLevel.GOOD, SignalQuality.rsrq(-12))
        assertEquals(SignalLevel.FAIR, SignalQuality.rsrq(-20))
        assertEquals(SignalLevel.POOR, SignalQuality.rsrq(-21))
    }

    @Test fun sinr() {
        assertEquals(SignalLevel.EXCELLENT, SignalQuality.sinr(25))
        assertEquals(SignalLevel.GOOD, SignalQuality.sinr(13))
        assertEquals(SignalLevel.FAIR, SignalQuality.sinr(0))
        assertEquals(SignalLevel.POOR, SignalQuality.sinr(-3))
    }
}
