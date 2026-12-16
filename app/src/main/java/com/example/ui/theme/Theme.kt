package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TacticalDarkColorScheme =
  darkColorScheme(
    primary = EmeraldAccent,
    onPrimary = ObsidianBg,
    primaryContainer = EmeraldDim,
    onPrimaryContainer = EmeraldAccent,
    secondary = AmberMarker,
    onSecondary = ObsidianBg,
    secondaryContainer = AmberDim,
    onSecondaryContainer = AmberMarker,
    error = CoralDanger,
    onError = ObsidianBg,
    errorContainer = CoralDim,
    onErrorContainer = CoralDanger,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutline,
  )

private val TacticalShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
  )

@Composable
fun RokMacroTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = TacticalDarkColorScheme,
    typography = AppTypography,
    shapes = TacticalShapes,
    content = content,
  )
}
