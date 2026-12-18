package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = PpPrimaryDark,
    onPrimary = PpOnPrimaryDark,
    primaryContainer = PpPrimaryContainerDark,
    onPrimaryContainer = PpOnPrimaryContainerDark,
    secondary = PpSecondaryDark,
    onSecondary = PpOnSecondaryDark,
    secondaryContainer = PpSecondaryContainerDark,
    onSecondaryContainer = PpOnSecondaryContainerDark,
    tertiary = PpTertiaryDark,
    onTertiary = PpOnTertiaryDark,
    tertiaryContainer = PpTertiaryContainerDark,
    onTertiaryContainer = PpOnTertiaryContainerDark,
    background = PpBackgroundDark,
    onBackground = PpOnSurfaceDark,
    surface = PpSurfaceDark,
    onSurface = PpOnSurfaceDark,
    surfaceVariant = PpSurfaceVariantDark,
    onSurfaceVariant = PpOnSurfaceVariantDark,
    outline = PpOutlineDark
)

private val LightColorScheme = lightColorScheme(
    primary = PpPrimaryLight,
    onPrimary = PpOnPrimaryLight,
    primaryContainer = PpPrimaryContainerLight,
    onPrimaryContainer = PpOnPrimaryContainerLight,
    secondary = PpSecondaryLight,
    onSecondary = PpOnSecondaryLight,
    secondaryContainer = PpSecondaryContainerLight,
    onSecondaryContainer = PpOnSecondaryContainerLight,
    tertiary = PpTertiaryLight,
    onTertiary = PpOnTertiaryLight,
    tertiaryContainer = PpTertiaryContainerLight,
    onTertiaryContainer = PpOnTertiaryContainerLight,
    background = PpBackgroundLight,
    onBackground = PpOnSurfaceLight,
    surface = PpSurfaceLight,
    onSurface = PpOnSurfaceLight,
    surfaceVariant = PpSurfaceVariantLight,
    onSurfaceVariant = PpOnSurfaceVariantLight,
    outline = PpOutlineLight
)

val PpkevinShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PpkevinTasksTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PpkevinTypography,
        shapes = PpkevinShapes,
        content = content
    )
}
