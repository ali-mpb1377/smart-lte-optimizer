package com.smartlte.optimizer.domain.model

/** null = that measurement failed or was not available. */
data class SpeedResult(
    val timestampMs: Long,
    val serverName: String,
    val downloadMbps: Double?,
    val uploadMbps: Double?,
    val pingMs: Double?,
    val jitterMs: Double?,
    /** Share of failed HTTP ping requests. An approximation, NOT ICMP packet loss. */
    val requestFailPercent: Double?,
    val bytesUsed: Long,
    val errors: List<String>
)
