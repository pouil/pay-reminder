package com.example.payreminder.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Sage200,
    secondary = Forest500,
    tertiary = Sage200,
    background = Color(0xFF101C17),
    surface = Color(0xFF17251F),
    surfaceVariant = Color(0xFF25372E),
)

private val LightColorScheme = lightColorScheme(
    primary = Forest700,
    onPrimary = Color.White,
    primaryContainer = Sage100,
    onPrimaryContainer = Forest900,
    secondary = Forest500,
    secondaryContainer = Sage100,
    background = Canvas,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Sage100,
    onSurfaceVariant = Muted,
    outline = Line,
    error = WarmError,
)

@Composable
fun PayreminderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
