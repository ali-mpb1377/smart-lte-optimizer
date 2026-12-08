package com.smartlte.optimizer.domain.model

/** All values are null when the device/OS does not report them. Nothing is fabricated. */
data class LteCell(
    val registered: Boolean,
    val pci: Int?,
    val tac: Int?,
    val earfcn: Int?,
    val eci: Int?,
    val mcc: String?,
    val mnc: String?,
    val bands: List<Int>,
    val bandSource: String?,
    val rsrp: Int?,
    val rsrq: Int?,
    val rssi: Int?,
    val sinr: Int?,
    val cqi: Int?,
    /** CellInfo.CONNECTION_* value if the modem reports it (1 = primary, 2 = secondary / CA). */
    val connectionStatus: Int? = null
) {
    /** ECI = eNB ID (20 bits) + local cell ID (8 bits). */
    val enbId: Int? get() = eci?.ushr(8)
    val localCellId: Int? get() = eci?.and(0xFF)
}

data class CellSnapshot(
    val timestampMs: Long,
    val operatorName: String?,
    val networkType: String?,
    val serving: LteCell?,
    val neighbors: List<LteCell>,
    val missingPermissions: List<String>,
    /** Secondary serving cells (Carrier Aggregation) when the modem reports them. */
    val secondaryServing: List<LteCell> = emptyList(),
    /** Diagnostics: how many CellInfo entries the phone returned (all types) and how many were not LTE. */
    val rawCellCount: Int = 0,
    val rawNonLteCount: Int = 0,
    /** Is the system Location service on? null = unknown. */
    val locationEnabled: Boolean? = null,
    /** Where the serving cell came from: "CellInfo" or a fallback source. */
    val servingSource: String? = null,
    /** e.g. "Gsm×2, Wcdma×1" - types of all CellInfo entries the phone returned. */
    val rawCellTypes: String? = null
)
