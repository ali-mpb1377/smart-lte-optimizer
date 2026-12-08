package com.smartlte.optimizer.ui.home

import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.smartlte.optimizer.domain.model.SettingsTarget

fun openSettings(context: Context, target: SettingsTarget) {
    val action = when (target) {
        SettingsTarget.WIRELESS -> Settings.ACTION_WIRELESS_SETTINGS
        SettingsTarget.APN -> Settings.ACTION_APN_SETTINGS
        SettingsTarget.VPN -> Settings.ACTION_VPN_SETTINGS
        SettingsTarget.NETWORK_OPERATOR -> Settings.ACTION_NETWORK_OPERATOR_SETTINGS
        SettingsTarget.LOCATION -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
    }
    try {
        context.startActivity(Intent(action))
    } catch (e: Exception) {
        // Some OEM ROMs (e.g. MIUI) may not expose every screen
        try { context.startActivity(Intent(Settings.ACTION_SETTINGS)) } catch (_: Exception) { }
    }
}
