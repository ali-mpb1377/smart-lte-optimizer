package com.smartlte.optimizer.util

/** Maps a downlink EARFCN to an LTE band (3GPP TS 36.101). Returns null if unknown. */
object LteBands {
    private data class Range(val band: Int, val first: Int, val last: Int)

    private val ranges = listOf(
        Range(1, 0, 599), Range(2, 600, 1199), Range(3, 1200, 1949),
        Range(4, 1950, 2399), Range(5, 2400, 2649), Range(7, 2750, 3449),
        Range(8, 3450, 3799), Range(12, 5010, 5179), Range(13, 5180, 5279),
        Range(17, 5730, 5849), Range(20, 6150, 6449), Range(25, 8040, 8689),
        Range(26, 8690, 9039), Range(28, 9210, 9659), Range(38, 37750, 38249),
        Range(39, 38250, 38649), Range(40, 38650, 39649), Range(41, 39650, 41589),
        Range(66, 66436, 67335), Range(71, 68586, 68935)
    )

    /** Nominal frequency in MHz (informational). */
    private val nominalMhz = mapOf(
        1 to 2100, 2 to 1900, 3 to 1800, 4 to 1700, 5 to 850, 7 to 2600, 8 to 900,
        12 to 700, 13 to 700, 17 to 700, 20 to 800, 25 to 1900, 26 to 850, 28 to 700,
        38 to 2600, 39 to 1900, 40 to 2300, 41 to 2500, 66 to 1700, 71 to 600
    )

    fun fromEarfcn(earfcn: Int): Int? = ranges.firstOrNull { earfcn in it.first..it.last }?.band

    fun frequencyMhz(band: Int): Int? = nominalMhz[band]
}
