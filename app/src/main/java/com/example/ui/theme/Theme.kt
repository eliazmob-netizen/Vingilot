package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val VingilotDarkColorScheme = darkColorScheme(
    primary = SilmarilGold,
    onPrimary = MidnightAbyss,
    primaryContainer = ElevatedGlass,
    onPrimaryContainer = SilmarilGold,
    secondary = CelestialCyan,
    onSecondary = MidnightAbyss,
    secondaryContainer = AstralNavy,
    onSecondaryContainer = StarlightSilver,
    tertiary = WarmAmber,
    onTertiary = MidnightAbyss,
    background = MidnightAbyss,
    onBackground = StarlightSilver,
    surface = AstralNavy,
    onSurface = StarlightSilver,
    surfaceVariant = ElevatedGlass,
    onSurfaceVariant = MistSilver,
    outline = HairlineBorder,
    outlineVariant = SilverBorder,
)

@Composable
fun VingilotTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = VingilotDarkColorScheme,
        typography = Typography,
        content = content,
    )
}
