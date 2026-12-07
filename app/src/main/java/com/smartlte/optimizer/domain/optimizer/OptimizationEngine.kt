package com.smartlte.optimizer.domain.optimizer

import com.smartlte.optimizer.domain.model.Advice
import com.smartlte.optimizer.domain.model.DataSaver
import com.smartlte.optimizer.domain.model.HomeState
import com.smartlte.optimizer.domain.model.Problem
import com.smartlte.optimizer.domain.model.ProblemType
import com.smartlte.optimizer.domain.model.SettingsTarget

/**
 * Without root / system permission the app cannot change mobile settings itself.
 * This engine only produces guidance and the Android settings screen to open.
 */
object OptimizationEngine {

    fun advise(state: HomeState, problems: List<Problem>): List<Advice> {
        val out = mutableListOf<Advice>()
        val conn = state.connectivity
        val types = problems.map { it.type }.toSet()
        val rsrp = state.cell.serving?.rsrp

        if (conn.mobileDataEnabled == false) {
            out += Advice(
                "Mobile Data خاموش است",
                "داده همراه را روشن کنید.",
                SettingsTarget.WIRELESS
            )
        }
        if (conn.vpnActive == true) {
            out += Advice(
                "VPN فعال است",
                "VPN می‌تواند سرعت و تأخیر را تغییر دهد. برای مقایسه، موقتاً قطعش کنید و «بررسی مجدد» بزنید.",
                SettingsTarget.VPN
            )
        }
        if (conn.dataSaver == DataSaver.ON) {
            out += Advice(
                "صرفه‌جویی داده روشن است",
                "این حالت می‌تواند اتصال برنامه‌ها را محدود کند. در بخش Data usage خاموشش کنید.",
                SettingsTarget.WIRELESS
            )
        }
        val type = state.cell.networkType
        if (type != null && type != "LTE" && type != "5G NR") {
            out += Advice(
                "گوشی روی $type است، نه LTE",
                "نوع شبکه ترجیحی را روی 4G/LTE بگذارید. اگر سیگنال LTE نیست، ممکن است پوشش ندارید.",
                SettingsTarget.NETWORK_OPERATOR
            )
        }
        if (ProblemType.NO_INTERNET in types && rsrp != null && rsrp >= -100) {
            out += Advice(
                "سیگنال خوب است ولی اینترنت نیست",
                "APN را با مشخصات اپراتور مقایسه کنید. اپ نمی‌تواند APN را بخواند یا تغییر دهد.",
                SettingsTarget.APN
            )
        }
        if (ProblemType.WEAK_SIGNAL in types) {
            out += Advice(
                "سیگنال ضعیف",
                "به نزدیک پنجره یا فضای باز بروید و دوباره بررسی کنید."
            )
        }
        if (ProblemType.INTERFERENCE in types) {
            out += Advice(
                "احتمال تداخل",
                "چند متر جابه‌جا شوید یا دور از وسایل برقی و دیوارهای ضخیم تست کنید."
            )
        }
        if (ProblemType.POSSIBLE_CONGESTION in types) {
            out += Advice(
                "احتمال شلوغی",
                "در ساعت یا نقطه دیگری تست کنید. با تست سرعت (مرحله بعد) قطعی‌تر می‌شود."
            )
        }
        if (ProblemType.UNSTABLE_CELL in types) {
            out += Advice(
                "تغییر مکرر سلول",
                "اگر ثابت هستید، نقطه دیگری از خانه را امتحان کنید. تداوم مشکل را به اپراتور گزارش دهید."
            )
        }
        if (ProblemType.SLOW_DOWNLOAD in types && ProblemType.WEAK_SIGNAL !in types) {
            out += Advice(
                "سرعت پایین با سیگنال قابل‌قبول",
                "علت می‌تواند شلوغی یا محدودیت اپراتور باشد. در ساعت دیگری هم تست بگیرید و نتیجه را مقایسه کنید."
            )
        }
        if (ProblemType.HIGH_LATENCY in types && state.connectivity.vpnActive == true) {
            out += Advice(
                "تأخیر زیاد همراه با VPN",
                "بخشی از تأخیر می‌تواند از مسیر VPN باشد. بدون VPN هم تست بگیرید.",
                SettingsTarget.VPN
            )
        }
        return out
    }
}
