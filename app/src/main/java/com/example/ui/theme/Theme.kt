package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = CyberGreen,
    secondary = CyberCyan,
    tertiary = OrangeFlame,
    background = SlateDark,
    surface = SlateCard,
    onPrimary = SlateDark,
    onSecondary = SlateDark,
    onBackground = SlateLightText,
    onSurface = SlateLightText,
    error = CrimsonAlert,
    outline = SlateBorder
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
