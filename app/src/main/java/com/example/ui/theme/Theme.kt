package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalShellPalette = staticCompositionLocalOf { ShellPalettes.first() }
val LocalLcdPalette = staticCompositionLocalOf { LcdPalettes.first() }

private val ConsoleDarkScheme = darkColorScheme(
    primary = Color(0xFFF6C600),
    onPrimary = Color(0xFF1F1900),
    primaryContainer = Color(0xFF423400),
    onPrimaryContainer = Color(0xFFFFE57F),
    secondary = Color(0xFFD92B24),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFF1C1709),
    onBackground = Color(0xFFF5F2E8),
    surface = Color(0xFF202220),
    onSurface = Color(0xFFF5F2E8),
    surfaceVariant = Color(0xFF2E312D),
    onSurfaceVariant = Color(0xFFC6C9BE),
    outline = Color(0xFF565B52),
)

@Composable
fun Brick9999Theme(
    shellPalette: ShellPalette = ShellPalettes.first(),
    lcdPalette: LcdPalette = LcdPalettes.first(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalShellPalette provides shellPalette,
        LocalLcdPalette provides lcdPalette,
    ) {
        MaterialTheme(
            colorScheme = ConsoleDarkScheme.copy(
                primary = shellPalette.bodyMain,
                secondary = shellPalette.primaryBtnMain,
            ),
            typography = BrickTypography,
            content = content,
        )
    }
}
