package com.smartlte.optimizer.data.telephony

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.telephony.CellInfo
import android.telephony.CellInfoLte
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import com.smartlte.optimizer.domain.model.CellSnapshot
import com.smartlte.optimizer.domain.model.LteCell
import com.smartlte.optimizer.util.LteBands

class TelephonyDataSource(private val context: Context) {

    private val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager

    private fun granted(p: String) =
        ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED

    fun read(): CellSnapshot {
        val missing = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.READ_PHONE_STATE
        ).filterNot { granted(it) }

        val networkType = if (granted(Manifest.permission.READ_PHONE_STATE)) {
            try { networkTypeName(tm.dataNetworkType) } catch (e: SecurityException) { null }
        } else null

        val allInfo: List<CellInfo> =
            if (granted(Manifest.permission.ACCESS_FINE_LOCATION)) fetchCellInfo() else emptyList()
        val lteCells = allInfo.filterIsInstance<CellInfoLte>().map { it.toLteCell() }

        val serving = lteCells.firstOrNull { it.connectionStatus == CellInfo.CONNECTION_PRIMARY_SERVING }
            ?: lteCells.firstOrNull {
                it.registered && it.connectionStatus != CellInfo.CONNECTION_SECONDARY_SERVING
            }
        val secondary = lteCells.filter { it.connectionStatus == CellInfo.CONNECTION_SECONDARY_SERVING }

        return CellSnapshot(
            timestampMs = System.currentTimeMillis(),
            operatorName = tm.networkOperatorName?.takeIf { it.isNotBlank() },
            networkType = networkType,
            serving = serving,
            neighbors = lteCells.filter { c ->
                c !== serving && !c.registered && secondary.none { it === c }
            },
            missingPermissions = missing,
            secondaryServing = secondary,
            rawCellCount = allInfo.size,
            rawNonLteCount = allInfo.size - lteCells.size,
            locationEnabled = locationEnabled()
        )
    }

    /** Asks the modem for fresh data first (API 29+); falls back to the cached list. */
    private fun fetchCellInfo(): List<CellInfo> {
        val fresh = requestFresh()
        if (!fresh.isNullOrEmpty()) return fresh
        return try { tm.allCellInfo.orEmpty() } catch (e: SecurityException) { emptyList() }
    }

    private fun requestFresh(): List<CellInfo>? {
        val latch = CountDownLatch(1)
        val result = AtomicReference<List<CellInfo>?>(null)
        return try {
            tm.requestCellInfoUpdate(Executor { it.run() }, object : TelephonyManager.CellInfoCallback() {
                override fun onCellInfo(cellInfo: MutableList<CellInfo>) {
                    result.set(cellInfo.toList())
                    latch.countDown()
                }

                override fun onError(errorCode: Int, detail: Throwable?) {
                    latch.countDown()
                }
            })
            latch.await(2, TimeUnit.SECONDS)
            result.get()
        } catch (e: Exception) {
            null
        }
    }

    private fun locationEnabled(): Boolean? = try {
        context.getSystemService(LocationManager::class.java)?.isLocationEnabled
    } catch (e: Exception) {
        null
    }

    private fun Int.orNull(): Int? = if (this == CellInfo.UNAVAILABLE) null else this

    private fun CellInfoLte.toLteCell(): LteCell {
        val id = cellIdentity
        val sig = cellSignalStrength
        val earfcn = id.earfcn.orNull()

        var bands: List<Int> = emptyList()
        var source: String? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && id.bands.isNotEmpty()) {
            bands = id.bands.toList(); source = "modem"
        } else if (earfcn != null) {
            LteBands.fromEarfcn(earfcn)?.let { bands = listOf(it); source = "EARFCN" }
        }

        return LteCell(
            registered = isRegistered,
            pci = id.pci.orNull(),
            tac = id.tac.orNull(),
            earfcn = earfcn,
            eci = id.ci.orNull(),
            mcc = id.mccString,
            mnc = id.mncString,
            bands = bands,
            bandSource = source,
            rsrp = sig.rsrp.orNull(),
            rsrq = sig.rsrq.orNull(),
            rssi = sig.rssi.orNull(),
            sinr = sig.rssnr.orNull(),
            cqi = sig.cqi.orNull(),
            connectionStatus = cellConnectionStatus.orNull()
        )
    }

    private fun networkTypeName(type: Int): String? = when (type) {
        TelephonyManager.NETWORK_TYPE_LTE -> "LTE"
        TelephonyManager.NETWORK_TYPE_NR -> "5G NR"
        TelephonyManager.NETWORK_TYPE_HSPAP -> "HSPA+"
        TelephonyManager.NETWORK_TYPE_HSPA,
        TelephonyManager.NETWORK_TYPE_HSDPA,
        TelephonyManager.NETWORK_TYPE_HSUPA -> "HSPA"
        TelephonyManager.NETWORK_TYPE_UMTS -> "3G"
        TelephonyManager.NETWORK_TYPE_EDGE -> "EDGE"
        TelephonyManager.NETWORK_TYPE_GPRS -> "GPRS"
        TelephonyManager.NETWORK_TYPE_UNKNOWN -> null
        else -> null
    }
}
