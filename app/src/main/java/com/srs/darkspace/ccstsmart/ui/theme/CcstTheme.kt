package com.srs.darkspace.ccstsmart.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object CcstColors {
    val NavyDeep = Color(0xFF071A52)
    val NavyMid = Color(0xFF102A71)
    val NavySoft = Color(0xFFE8EEFA)
    val Gold = Color(0xFFE5B800)
    val GoldBright = Color(0xFFF6D93B)
    val GoldSoft = Color(0xFFFFF8DB)
    val Background = Color(0xFFF4F7FC)
    val Surface = Color(0xFFFFFFFF)
    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF64748B)
    val Border = Color(0xFFE2E8F0)
    val Success = Color(0xFF0E9F6E)
    val SuccessSoft = Color(0xFFECFDF5)
    val Warning = Color(0xFFD97706)
    val WarningSoft = Color(0xFFFFFBEB)
    val Danger = Color(0xFFDC2626)
    val DangerSoft = Color(0xFFFEF2F2)
    val WhatsApp = Color(0xFF16A34A)
}

private val LightColors = lightColorScheme(
    primary = CcstColors.NavyDeep,
    onPrimary = Color.White,
    secondary = CcstColors.Gold,
    onSecondary = CcstColors.NavyDeep,
    background = CcstColors.Background,
    onBackground = CcstColors.TextPrimary,
    surface = CcstColors.Surface,
    onSurface = CcstColors.TextPrimary,
    outline = CcstColors.Border
)

@Composable
fun CcstSmartTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}
