package com.smartlte.optimizer.domain.model

enum class DataSaver { OFF, ON, ON_APP_ALLOWED, UNKNOWN }

/** null = not reported / not accessible. */
data class ConnectivityInfo(
    val hasInternet: Boolean?,
    val transport: String?,
    val vpnActive: Boolean?,
    val dataSaver: DataSaver,
    val mobileDataEnabled: Boolean?
)

data class HomeState(
    val cell: CellSnapshot,
    val connectivity: ConnectivityInfo
)
