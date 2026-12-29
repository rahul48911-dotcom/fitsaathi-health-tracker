package com.fitsaathi.health.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDark = Color(0xFF0B1416)
val SurfaceDark = Color(0xFF122024)
val SurfaceVariantDark = Color(0xFF192B30)
val BorderDark = Color(0xFF253D44)
val TealPrimary = Color(0xFF14B8A6)
val AmberAccent = Color(0xFFF59E0B)
val ProteinBlue = Color(0xFF38BDF8)
val CarbsViolet = Color(0xFFA78BDA)
val FatOrange = Color(0xFFFB923C)
val SuccessGreen = Color(0xFF34D399)
val DangerRed = Color(0xFFF87171)
val TextPrimary = Color(0xFFEEF6F6)
val TextMuted = Color(0xFF93B0B5)

private val FitSaathiColors = darkColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    secondary = AmberAccent,
    onSecondary = Color(0xFF1F1300),
    background = BgDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextMuted,
    outline = BorderDark,
    error = DangerRed
)

@Composable
fun FitSaathiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FitSaathiColors,
        content = content
    )
}
