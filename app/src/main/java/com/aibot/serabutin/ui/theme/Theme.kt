package com.aibot.serabutin.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Blue40,
    onPrimary = Color.White,
    primaryContainer = Blue90,
    onPrimaryContainer = Blue10,
    secondary = Amber40,
    onSecondary = Color.White,
    secondaryContainer = Amber90,
    onSecondaryContainer = Color(0xFF5A3500),
    tertiary = Blue60,
    background = Background,
    onBackground = TextMain,
    surface = Background,
    onSurface = TextMain,
    onSurfaceVariant = TextSub,
    surfaceVariant = Blue95,
    outline = Outline,
    outlineVariant = Outline,
    // Kartu (Card) dan bottom bar memakai warna "container" ini: dibuat putih
    surfaceContainerLowest = CardWhite,
    surfaceContainerLow = CardWhite,
    surfaceContainer = CardWhite,
    surfaceContainerHigh = CardWhite,
    surfaceContainerHighest = CardWhite,
)

private val DarkColorScheme = darkColorScheme(
    primary = Blue80,
    onPrimary = Blue10,
    primaryContainer = Blue30,
    onPrimaryContainer = Blue90,
    secondary = Color(0xFFFFC266),
    tertiary = Blue80,
    background = DarkBg,
    surface = DarkBg,
    surfaceVariant = Color(0xFF1E2840),
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    surfaceContainerLow = DarkCard,
    surfaceContainer = DarkCard,
    surfaceContainerHigh = DarkCard,
    surfaceContainerHighest = DarkCard,
)

/**
 * Tema Serabut.in. Sengaja selalu terang (mengikuti desain referensi),
 * walaupun HP memakai mode gelap. Ubah [darkTheme] ke isSystemInDarkTheme() kalau mau ikut HP.
 */
@Composable
fun SerabutinTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content,
    )
}
