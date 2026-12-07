package com.smartlte.optimizer.domain

import com.smartlte.optimizer.domain.model.CellSnapshot
import com.smartlte.optimizer.domain.model.ConnectivityInfo
import com.smartlte.optimizer.domain.model.DataSaver
import com.smartlte.optimizer.domain.model.HomeState
import com.smartlte.optimizer.domain.model.LteCell

fun testCell(
    rsrp: Int? = -80, rsrq: Int? = -9, sinr: Int? = 20,
    eci: Int? = 1000, pci: Int? = 1, earfcn: Int? = 1300
) = LteCell(
    registered = true, pci = pci, tac = 1, earfcn = earfcn, eci = eci,
    mcc = "432", mnc = "35", bands = listOf(3), bandSource = "EARFCN",
    rsrp = rsrp, rsrq = rsrq, rssi = null, sinr = sinr, cqi = null
)

fun testState(
    cell: LteCell? = testCell(),
    internet: Boolean? = true,
    transport: String? = "Cellular",
    vpn: Boolean? = false,
    saver: DataSaver = DataSaver.OFF,
    mobileData: Boolean? = true,
    networkType: String? = "LTE"
) = HomeState(
    CellSnapshot(0, "Irancell", networkType, cell, emptyList(), emptyList()),
    ConnectivityInfo(internet, transport, vpn, saver, mobileData)
)
