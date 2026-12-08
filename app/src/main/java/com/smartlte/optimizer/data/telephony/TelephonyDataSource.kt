package com.smartlte.optimizer.data.telephony

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.telephony.AccessNetworkConstants
import android.telephony.CellIdentityLte
import android.telephony.CellInfo
import android.telephony.CellInfoLte
import android.telephony.CellSignalStrengthLte
import android.telephony.NetworkRegistrationInfo
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.smartlte.optimizer.domain.model.CellSnapshot
import com.smartlte.optimizer.domain.model.LteCell
import com.smartlte.optimizer.util.LteBands
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class TelephonyDataSource(private val context: Context) {

    private val baseTm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager

    /** On dual-SIM phones use the SIM that carries mobile data. */
    private fun dataTm(): TelephonyManager = try {
        val id = SubscriptionManager.getDefaultDataSubscriptionId()
        if (id != SubscriptionManager.INVALID_SUBSCRIPTION_ID) baseTm.createForSubscriptionId(id) else baseTm
    } catch (e: Exception) {
        baseTm
    }

    private fun granted(p: String) =
        ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED

    fun read(): CellSnapshot {
        val t = dataTm()
        val missing = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.READ_PHONE_STATE
        ).filterNot { granted(it) }

        val networkType = if (granted(Manifest.permission.READ_PHONE_STATE)) {
            try { networkTypeName(t.dataNetworkType) } catch (e: SecurityException) { null }
        } else null

        val allInfo: List<CellInfo> =
            if (granted(Manifest.permission.ACCESS_FINE_LOCATION)) fetchCellInfo(t) else emptyList()
        val lteCells = allInfo.filterIsInstance<CellInfoLte>().map { it.toLteCell() }

        val fromInfo = lteCells.firstOrNull { it.connectionStatus == CellInfo.CONNECTION_PRIMARY_SERVING }
            ?: lteCells.firstOrNull {
                it.registered && it.connectionStatus != CellInfo.CONNECTION_SECONDARY_SERVING
            }
        // Some phones list no LTE cell in CellInfo; SignalStrength / ServiceState may still know the serving cell.
        val fallback = if (fromInfo == null && granted(Manifest.permission.READ_PHONE_STATE)) {
            fallbackServing(t)
        } else null
        val serving = fromInfo ?: fallback
        val source = when {
            fromInfo != null -> "CellInfo"
            fallback != null -> "SignalStrength + ServiceState"
            else -> null
        }
        val secondary = lteCells.filter { it.connectionStatus == CellInfo.CONNECTION_SECONDARY_SERVING }
        val types = allInfo
            .groupingBy { it.javaClass.simpleName.removePrefix("CellInfo") }
            .eachCount()
            .entries.joinToString(", ") { "${it.key}×${it.value}" }
            .takeIf { it.isNotEmpty() }

        return CellSnapshot(
            timestampMs = System.currentTimeMillis(),
            operatorName = t.networkOperatorName?.takeIf { it.isNotBlank() },
            networkType = networkType,
            serving = serving,
            neighbors = lteCells.filter { c ->
                c !== serving && !c.registered && secondary.none { it === c }
            },
            missingPermissions = missing,
            secondaryServing = secondary,
            rawCellCount = allInfo.size,
            rawNonLteCount = allInfo.size - lteCells.size,
            locationEnabled = locationEnabled(),
            servingSource = source,
            rawCellTypes = types
        )
    }

    /** Asks the modem for fresh data first (API 29+); falls back to the cached list. */
    private fun fetchCellInfo(t: TelephonyManager): List<CellInfo> {
        val fresh = requestFresh(t)
        if (!fresh.isNullOrEmpty()) return fresh
        return try { t.allCellInfo.orEmpty() } catch (e: SecurityException) { emptyList() }
    }

    private fun requestFresh(t: TelephonyManager): List<CellInfo>? {
        val latch = CountDownLatch(1)
        val result = AtomicReference<List<CellInfo>?>(null)
        return try {
            t.requestCellInfoUpdate(Executor { it.run() }, object : TelephonyManager.CellInfoCallback() {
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

    /** Serving LTE cell from SignalStrength (metrics) and ServiceState (identity, API 30+). */
    private fun fallbackServing(t: TelephonyManager): LteCell? {
        val sig: CellSignalStrengthLte? = try {
            t.signalStrength?.cellSignalStrengths?.filterIsInstance<CellSignalStrengthLte>()?.firstOrNull()
        } catch (e: Exception) {
            null
        }
        val id: CellIdentityLte? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                t.serviceState?.networkRegistrationInfoList.orEmpty()
                    .firstOrNull {
                        it.transportType == AccessNetworkConstants.TRANSPORT_TYPE_WWAN &&
                            it.domain == NetworkRegistrationInfo.DOMAIN_PS &&
                            it.cellIdentity is CellIdentityLte
                    }
                    ?.cellIdentity as? CellIdentityLte
            } catch (e: Exception) {
                null
            }
        } else null

        if (sig == null && id == null) return null

        val earfcn = id?.earfcn?.orNull()
        val (bands, bandSource) = bandsFrom(id, earfcn)
        return LteCell(
            registered = true,
            pci = id?.pci?.orNull(),
            tac = id?.tac?.orNull(),
            earfcn = earfcn,
            eci = id?.ci?.orNull(),
            mcc = id?.mccString,
            mnc = id?.mncString,
            bands = bands,
            bandSource = bandSource,
            rsrp = sig?.rsrp?.orNull(),
            rsrq = sig?.rsrq?.orNull(),
            rssi = sig?.rssi?.orNull(),
            sinr = sig?.rssnr?.orNull(),
            cqi = sig?.cqi?.orNull()
        )
    }

    private fun locationEnabled(): Boolean? = try {
        context.getSystemService(LocationManager::class.java)?.isLocationEnabled
    } catch (e: Exception) {
        null
    }

    private fun Int.orNull(): Int? = if (this == CellInfo.UNAVAILABLE) null else this

    private fun bandsFrom(id: CellIdentityLte?, earfcn: Int?): Pair<List<Int>, String?> {
        if (id != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && id.bands.isNotEmpty()) {
            return id.bands.toList() to "modem"
        }
        if (earfcn != null) {
            LteBands.fromEarfcn(earfcn)?.let { return listOf(it) to "EARFCN" }
        }
        return emptyList<Int>() to null
    }

    private fun CellInfoLte.toLteCell(): LteCell {
        val id = cellIdentity
        val sig = cellSignalStrength
        val earfcn = id.earfcn.orNull()
        val (bands, bandSource) = bandsFrom(id, earfcn)

        return LteCell(
            registered = isRegistered,
            pci = id.pci.orNull(),
            tac = id.tac.orNull(),
            earfcn = earfcn,
            eci = id.ci.orNull(),
            mcc = id.mccString,
            mnc = id.mncString,
            bands = bands,
            bandSource = bandSource,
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
