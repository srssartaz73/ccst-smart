package com.srs.darkspace.ccstsmart.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object CcstColors {
    // Clean Light Mode (Zero pink/lavender!)
    val NavyDeep = Color(0xFF071A52)
    val NavyMid = Color(0xFF102A71)
    val NavySoft = Color(0xFFEEF2FF)
    val RoyalBlue = Color(0xFF1D4ED8)
    val Background = Color(0xFFF5F7FA)
    val Surface = Color(0xFFFFFFFF)
    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF475569)
    val Border = Color(0xFFDCE3EC)

    // 10th TopperAdda Luxury Royal Black & Gold Palette (Dark Mode)
    val Gold = Color(0xFFF5B82E)
    val GoldBright = Color(0xFFFFD54F)
    val GoldSoft = Color(0xFFFFF8DB)
    val DarkGoldSoft = Color(0xFF2B2310)
    val DarkBackground = Color(0xFF09090C)
    val DarkSurface = Color(0xFF14141A)
    val DarkSurfaceAlt = Color(0xFF1D1D26)
    val DarkBorder = Color(0xFF3A301A)

    // Status Colors
    val Success = Color(0xFF059669)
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
    onSecondary = Color(0xFF09090C),
    background = CcstColors.Background,
    onBackground = CcstColors.TextPrimary,
    surface = CcstColors.Surface,
    onSurface = CcstColors.TextPrimary,
    surfaceVariant = Color(0xFFF1F5F9),       // Replaces pinkish #E7E0EC!
    onSurfaceVariant = CcstColors.TextSecondary,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF8FAFC),
    surfaceContainerHighest = Color(0xFFF1F5F9),
    outline = CcstColors.Border,
    outlineVariant = CcstColors.Border
)

private val DarkColors = darkColorScheme(
    primary = CcstColors.Gold,
    onPrimary = Color(0xFF09090C),
    secondary = CcstColors.GoldBright,
    onSecondary = Color(0xFF09090C),
    background = CcstColors.DarkBackground,
    onBackground = Color(0xFFF8FAFC),
    surface = CcstColors.DarkSurface,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = CcstColors.DarkSurfaceAlt,
    onSurfaceVariant = Color(0xFFC4C9D4),
    surfaceContainerLowest = CcstColors.DarkSurface,
    surfaceContainerLow = CcstColors.DarkSurface,
    surfaceContainer = CcstColors.DarkSurface,
    surfaceContainerHigh = CcstColors.DarkSurfaceAlt,
    surfaceContainerHighest = CcstColors.DarkSurfaceAlt,
    outline = CcstColors.DarkBorder,
    outlineVariant = CcstColors.DarkBorder
)

@Composable
fun CcstSmartTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
