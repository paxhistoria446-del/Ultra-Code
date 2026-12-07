package com.ultracode.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val UltraPurple = Color(0xFF8B6DFF)
val UltraMint = Color(0xFF24E2B1)
val UltraBlue = Color(0xFF5AA9FF)
val Ink = Color(0xFF07080C)
val Surface1 = Color(0xFF101218)
val Surface2 = Color(0xFF171A23)
val Line = Color(0xFF282C38)
val Muted = Color(0xFF9CA3B5)

private val UltraScheme = darkColorScheme(
    primary = UltraPurple,
    onPrimary = Color.White,
    secondary = UltraMint,
    tertiary = UltraBlue,
    background = Ink,
    onBackground = Color(0xFFF6F7FB),
    surface = Surface1,
    onSurface = Color(0xFFF6F7FB),
    surfaceVariant = Surface2,
    onSurfaceVariant = Muted,
    outline = Line,
    error = Color(0xFFFF647C)
)

@Composable
fun UltraCodeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = UltraScheme, content = content)
}
