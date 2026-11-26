package com.dealer.stockhouse.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF0B5FFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7FF),
    onPrimaryContainer = Color(0xFF001B5E),
    secondary = Color(0xFF00A651),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6F5E3),
    onSecondaryContainer = Color(0xFF003919),
    tertiary = Color(0xFFFF6B00),
    onTertiary = Color.White,
    background = Color(0xFFF5F7FB),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFEBF0F7),
    onSurfaceVariant = Color(0xFF4B5563),
    outlineVariant = Color(0xFFDDE3EE)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7AA8FF),
    onPrimary = Color(0xFF002A78),
    primaryContainer = Color(0xFF1B3566),
    onPrimaryContainer = Color(0xFFDCE7FF),
    secondary = Color(0xFF4ADE80),
    onSecondary = Color(0xFF003919),
    secondaryContainer = Color(0xFF0F3D24),
    onSecondaryContainer = Color(0xFFC2F7D6),
    tertiary = Color(0xFFFF9A3D),
    onTertiary = Color(0xFF4A1D00),
    background = Color(0xFF0D1117),
    onBackground = Color(0xFFF0F6FC),
    surface = Color(0xFF161B22),
    onSurface = Color(0xFFF0F6FC),
    surfaceVariant = Color(0xFF21262D),
    onSurfaceVariant = Color(0xFF9CA3AF),
    outlineVariant = Color(0xFF30363D)
)

@Composable
fun DealerStockHouseTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
