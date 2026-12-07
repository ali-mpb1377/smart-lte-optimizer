package com.smartlte.optimizer.domain

import com.smartlte.optimizer.domain.analyzer.ProblemDetector
import com.smartlte.optimizer.domain.model.DataSaver
import com.smartlte.optimizer.domain.model.SettingsTarget
import com.smartlte.optimizer.domain.optimizer.OptimizationEngine
import org.junit.Assert.assertTrue
import org.junit.Test

class OptimizationEngineTest {
    private fun advice(s: com.smartlte.optimizer.domain.model.HomeState) =
        OptimizationEngine.advise(s, ProblemDetector.detect(s, listOf(s)))

    @Test fun cleanStateGivesNoAdvice() {
        assertTrue(advice(testState()).isEmpty())
    }

    @Test fun vpnAdvice() {
        assertTrue(advice(testState(vpn = true)).any { it.target == SettingsTarget.VPN })
    }

    @Test fun dataSaverAdvice() {
        assertTrue(advice(testState(saver = DataSaver.ON)).any { it.target == SettingsTarget.WIRELESS })
    }

    @Test fun nonLteAdvice() {
        assertTrue(advice(testState(networkType = "3G")).any { it.target == SettingsTarget.NETWORK_OPERATOR })
    }

    @Test fun goodSignalNoInternetSuggestsApn() {
        assertTrue(advice(testState(internet = false)).any { it.target == SettingsTarget.APN })
    }

    @Test fun mobileDataOff() {
        assertTrue(advice(testState(mobileData = false)).any { it.target == SettingsTarget.WIRELESS })
    }
}
