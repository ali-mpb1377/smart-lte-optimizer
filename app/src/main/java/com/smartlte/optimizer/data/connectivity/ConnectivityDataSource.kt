package com.smartlte.optimizer.data.connectivity

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.smartlte.optimizer.domain.model.ConnectivityInfo
import com.smartlte.optimizer.domain.model.DataSaver

class ConnectivityDataSource(private val context: Context) {

    private val cm = context.getSystemService(ConnectivityManager::class.java)
    private val tm = context.getSystemService(TelephonyManager::class.java)

    fun read(): ConnectivityInfo {
        val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }

        val transport = when {
            caps == null -> null
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Other"
        }

        val dataSaver = when (cm.restrictBackgroundStatus) {
            ConnectivityManager.RESTRICT_BACKGROUND_STATUS_DISABLED -> DataSaver.OFF
            ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED -> DataSaver.ON
            ConnectivityManager.RESTRICT_BACKGROUND_STATUS_WHITELISTED -> DataSaver.ON_APP_ALLOWED
            else -> DataSaver.UNKNOWN
        }

        val mobileData = if (ContextCompat.checkSelfPermission(
                context, Manifest.permission.READ_PHONE_STATE
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            try { tm.isDataEnabled } catch (e: SecurityException) { null }
        } else null

        return ConnectivityInfo(
            hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
            transport = transport,
            vpnActive = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN),
            dataSaver = dataSaver,
            mobileDataEnabled = mobileData
        )
    }
}
