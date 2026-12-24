package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = SurfaceWhite,
    primaryContainer = TealContainer,
    onPrimaryContainer = OnTealContainer,
    secondary = TealAccent,
    onSecondary = SurfaceWhite,
    secondaryContainer = TealContainerSoft,
    onSecondaryContainer = OnTealContainer,
    tertiary = AmberAccent,
    onTertiary = SurfaceWhite,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    background = CanvasLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = OutlineLight,
    error = StatusError,
    onError = SurfaceWhite,
    errorContainer = StatusErrorBg,
    onErrorContainer = StatusError
)

private val DarkColorScheme = darkColorScheme(
    primary = TealPrimaryDarkTheme,
    onPrimary = OnTealDarkTheme,
    primaryContainer = TealContainerDarkTheme,
    onPrimaryContainer = TealContainer,
    secondary = TealBright,
    onSecondary = OnTealDarkTheme,
    secondaryContainer = SurfaceVariantDark,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = AmberAccent,
    onTertiary = SurfaceWhite,
    tertiaryContainer = OnAmberContainer,
    onTertiaryContainer = AmberContainer,
    background = CanvasDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineDark,
    error = StatusError,
    onError = SurfaceWhite
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BudaunHomeCareTheme(
    darkTheme: Boolean = false,
    isHindi: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = appTypography(isHindi),
        shapes = AppShapes,
        content = content
    )
}
