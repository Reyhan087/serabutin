package com.aibot.serabutin.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Teal40,
    onPrimary = Color.White,
    primaryContainer = Teal90,
    onPrimaryContainer = Teal10,
    secondary = Orange40,
    onSecondary = Color.White,
    secondaryContainer = Orange90,
    onSecondaryContainer = Orange30,
    tertiary = Teal30,
    background = Neutral99,
    surface = Neutral99,
    surfaceVariant = Neutral95,
    surfaceContainer = Neutral95,
    surfaceContainerHigh = Color(0xFFE9EFEE),
    surfaceContainerHighest = Color(0xFFE2E9E8),
)

private val DarkColorScheme = darkColorScheme(
    primary = Teal80,
    onPrimary = Teal10,
    primaryContainer = Teal30,
    onPrimaryContainer = Teal90,
    secondary = Orange80,
    onSecondary = Orange30,
    secondaryContainer = Orange30,
    onSecondaryContainer = Orange90,
    tertiary = Teal80,
    background = Neutral10,
    surface = Neutral10,
    surfaceContainer = Neutral20,
    surfaceContainerHigh = Color(0xFF26302F),
    surfaceContainerHighest = Color(0xFF2E3938),
)

/**
 * Tema Serabut.in. Warna dinamis (ikut wallpaper Android 12+) sengaja dimatikan
 * supaya tampilan app selalu sama di semua HP.
 */
@Composable
fun SerabutinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content,
    )
}
