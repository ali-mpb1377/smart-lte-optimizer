package com.smartlte.optimizer.domain.model

enum class ProblemType {
    WEAK_SIGNAL, LOW_QUALITY, INTERFERENCE, POSSIBLE_CONGESTION,
    UNSTABLE_CELL, INTERNET_FLAPPING, NO_INTERNET, SLOW_DOWNLOAD, HIGH_LATENCY
}

/** CONFIRMED = directly shown by measured data. POSSIBLE = inferred, needs more data. */
enum class Certainty { CONFIRMED, POSSIBLE }

data class Problem(
    val type: ProblemType,
    val certainty: Certainty,
    val title: String,
    val detail: String
)

/** Android settings screens we can open (we cannot change these ourselves). */
enum class SettingsTarget { WIRELESS, APN, VPN, NETWORK_OPERATOR, LOCATION }

data class Advice(
    val title: String,
    val detail: String,
    val target: SettingsTarget? = null
)

data class OptimizationReport(
    val before: HomeState,
    val problemsBefore: List<Problem>,
    val advice: List<Advice>,
    val after: HomeState?,
    val problemsAfter: List<Problem>?,
    val runId: Long? = null
)
