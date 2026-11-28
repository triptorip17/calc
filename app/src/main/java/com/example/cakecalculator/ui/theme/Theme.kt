package com.example.cakecalculator.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDark = Color(0xFF1A1512)
val CardDark = Color(0xFF26201C)
val SurfaceElevated = Color(0xFF332B26)
val AccentSand = Color(0xFFD6B99F)
val AccentSandDark = Color(0xFF3E3229)
val TextPrimary = Color(0xFFF7F4F1)
val TextSecondary = Color(0xFFA89F98)
val InputBg = Color(0xFFFFFFFF)
val InputText = Color(0xFF1F1A17)
val DangerRed = Color(0xFFE57373)

private val DarkColorScheme = darkColorScheme(
    primary = AccentSand,
    onPrimary = BgDark,
    background = BgDark,
    surface = CardDark,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary
)

@Composable
fun CakeCalculatorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}
