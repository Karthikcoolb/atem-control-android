package com.atemcontrol.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object AtemColors {
    val Background = Color(0xFF121316)
    val Surface = Color(0xFF1B1D22)
    val Card = Color(0xFF23262E)
    val Bezel = Color(0xFF2D313B)
    val ButtonIdle = Color(0xFF2A2E37)
    val ButtonBorder = Color(0xFF3E4452)

    val ProgramRed = Color(0xFFDC2626)
    val ProgramRedBright = Color(0xFFEF4444)
    val PreviewGreen = Color(0xFF16A34A)
    val PreviewGreenBright = Color(0xFF22C55E)
    val Amber = Color(0xFFF59E0B)
    val CyanAccent = Color(0xFF06B6D4)
    val TextPrimary = Color(0xFFF3F4F6)
    val TextSecondary = Color(0xFF9CA3AF)
    val TextMuted = Color(0xFF6B7280)
}

private val AtemDarkColorScheme = darkColorScheme(
    primary = AtemColors.CyanAccent,
    onPrimary = Color.Black,
    secondary = AtemColors.Amber,
    onSecondary = Color.Black,
    background = AtemColors.Background,
    onBackground = AtemColors.TextPrimary,
    surface = AtemColors.Surface,
    onSurface = AtemColors.TextPrimary,
    surfaceVariant = AtemColors.Card,
    onSurfaceVariant = AtemColors.TextSecondary,
    error = AtemColors.ProgramRedBright,
    onError = Color.White
)

@Composable
fun AtemControlTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AtemDarkColorScheme,
        content = content
    )
}
