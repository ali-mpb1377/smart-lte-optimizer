package com.smartlte.optimizer.ui.cells

import android.content.Context
import android.content.Intent
import android.net.Uri

enum class OpenResult { DIRECT, DIALER, FAILED }

/**
 * Shortcuts to the phone's hidden menus. They only OPEN the menus; the app cannot change
 * bands or network mode itself. Not verified on every ROM (MIUI may hide or block some).
 */
object EngineerMenu {
    const val MTK_CODE = "*#*#3646633#*#*"
    const val PHONE_INFO_CODE = "*#*#4636#*#*"

    /** MediaTek engineering menu: tries the app directly, then the dialer code. */
    fun openMediaTek(context: Context): OpenResult {
        try {
            context.startActivity(
                Intent().setClassName("com.mediatek.engineermode", "com.mediatek.engineermode.EngineerMode")
            )
            return OpenResult.DIRECT
        } catch (e: Exception) {
            // not installed, not exported, or blocked by the ROM -> try the dialer
        }
        return dial(context, MTK_CODE)
    }

    /** Phone information / testing menu (code 4636). */
    fun openPhoneInfo(context: Context): OpenResult = dial(context, PHONE_INFO_CODE)

    private fun dial(context: Context, code: String): OpenResult = try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(code))))
        OpenResult.DIALER
    } catch (e: Exception) {
        OpenResult.FAILED
    }

    fun messageFor(r: OpenResult, code: String): String = when (r) {
        OpenResult.DIRECT -> "منو باز شد."
        OpenResult.DIALER -> "کد در شماره‌گیر آمد. اگر منو خودکار باز نشد، یک بار دکمه تماس را بزنید."
        OpenResult.FAILED -> "باز کردن ممکن نشد. کد را دستی در شماره‌گیر بزنید: $code"
    }
}
