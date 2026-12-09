package com.smartlte.optimizer.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.smartlte.optimizer.R

/** Vazirmatn (SIL OFL 1.1), see docs/FONTS.md. */
val AppFont = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

private fun TextStyle.app() = copy(fontFamily = AppFont)

val AppTypography: Typography = Typography().let { t ->
    Typography(
        displayLarge = t.displayLarge.app(),
        displayMedium = t.displayMedium.app(),
        displaySmall = t.displaySmall.app(),
        headlineLarge = t.headlineLarge.app(),
        headlineMedium = t.headlineMedium.app(),
        headlineSmall = t.headlineSmall.app(),
        titleLarge = t.titleLarge.app(),
        titleMedium = t.titleMedium.app(),
        titleSmall = t.titleSmall.app(),
        bodyLarge = t.bodyLarge.app(),
        bodyMedium = t.bodyMedium.app(),
        bodySmall = t.bodySmall.app(),
        labelLarge = t.labelLarge.app(),
        labelMedium = t.labelMedium.app(),
        labelSmall = t.labelSmall.app()
    )
}
