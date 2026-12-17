package com.detox.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AmoledBlack = Color(0xFF000000)
val SurfaceDark = Color(0xFF141416)
val CardDark = Color(0xFF1C1C1E)
val PillDark = Color(0xFF2C2C2E)
val DividerDark = Color(0xFF262629)
val TextPrimary = Color(0xFFF5F5F7)
val TextSecondary = Color(0xFF8E8E93)
val AccentBlue = Color(0xFF5E9CFF)
val CheckGreen = Color(0xFF66BB6A)

private val AmoledColorScheme = darkColorScheme(
    primary = AccentBlue,
    onPrimary = Color.Black,
    background = AmoledBlack,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = CardDark,
    onSurfaceVariant = TextSecondary,
    outline = DividerDark
)

@Composable
fun DetoxLauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AmoledColorScheme,
        content = content
    )
}
