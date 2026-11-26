package com.dealer.stockhouse.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF0B5FFF),
    secondary = Color(0xFF00A651),
    tertiary = Color(0xFFFF6B00)
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFF7AA8FF),
    secondary = Color(0xFF4ADE80),
    tertiary = Color(0xFFFF9A3D)
)

@Composable
fun DealerStockHouseTheme(
    // FIX (Audit): আগে darkTheme=false হার্ডকোড ছিল, সিস্টেম ডার্ক মোড কাজ করত না
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
