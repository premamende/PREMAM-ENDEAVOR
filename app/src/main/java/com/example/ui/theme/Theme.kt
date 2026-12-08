package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = NavyContainer,
    onPrimaryContainer = OnNavyContainer,
    secondary = TealAccent,
    onSecondary = Color.White,
    secondaryContainer = TealContainer,
    onSecondaryContainer = OnTealContainer,
    tertiary = NavySecondary,
    onTertiary = Color.White,
    background = SlateSurface,
    onBackground = TextPrimary,
    surface = CardWhite,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFEAF0F6),
    onSurfaceVariant = TextSecondary,
    outline = SlateOutline,
    outlineVariant = SlateBorder,
    error = RoseDanger,
    onError = Color.White,
    errorContainer = RoseSoft,
    onErrorContainer = RoseDanger
)

private val DarkColors = darkColorScheme(
    primary = TealBright,
    onPrimary = Color(0xFF042F2E),
    primaryContainer = NavySecondary,
    onPrimaryContainer = Color(0xFFE2E8F0),
    secondary = TealAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF115E59),
    onSecondaryContainer = TealContainer,
    tertiary = Color(0xFF60A5FA),
    onTertiary = Color(0xFF0B2943),
    background = DarkBackground,
    onBackground = Color(0xFFF1F5F9),
    surface = DarkSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = DarkOutline,
    outlineVariant = Color(0xFF1E3A5F),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = RoseSoft
)

val PremamShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun PremamTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    // Use brand Navy Blue, Teal, and White palette consistently so the corporate identity stays crisp
    val colorScheme = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PremamTypography,
        shapes = PremamShapes,
        content = content
    )
}
