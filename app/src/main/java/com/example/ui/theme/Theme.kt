package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TinyPcDarkColorScheme = darkColorScheme(
  primary = CyanAccent,
  onPrimary = Slate950,
  primaryContainer = Color(0xFF0E3A5C),
  onPrimaryContainer = Color(0xFFBAE6FD),
  secondary = IndigoAccent,
  onSecondary = Slate950,
  secondaryContainer = Color(0xFF282D5C),
  onSecondaryContainer = Color(0xFFE0E7FF),
  tertiary = EmeraldAccent,
  onTertiary = Slate950,
  tertiaryContainer = Color(0xFF0E3B2E),
  onTertiaryContainer = Color(0xFFA7F3D0),
  background = Slate950,
  onBackground = Slate100,
  surface = Slate900,
  onSurface = Slate100,
  surfaceVariant = Slate800,
  onSurfaceVariant = Slate300,
  surfaceContainerLowest = Slate950,
  surfaceContainerLow = Slate900,
  surfaceContainer = Slate850,
  surfaceContainerHigh = Slate800,
  surfaceContainerHighest = Slate700,
  outline = Slate700,
  outlineVariant = Slate800,
  error = RoseAccent,
  onError = Slate950,
)

private val TinyPcLightColorScheme = lightColorScheme(
  primary = CyanDeep,
  onPrimary = Color.White,
  primaryContainer = Color(0xFFE0F2FE),
  onPrimaryContainer = Color(0xFF0C4A6E),
  secondary = Color(0xFF4F46E5),
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFE0E7FF),
  onSecondaryContainer = Color(0xFF312E81),
  tertiary = Color(0xFF059669),
  onTertiary = Color.White,
  tertiaryContainer = Color(0xFFD1FAE5),
  onTertiaryContainer = Color(0xFF064E3B),
  background = LightCanvas,
  onBackground = LightOnSurface,
  surface = LightSurface,
  onSurface = LightOnSurface,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightOnSurfaceMuted,
  surfaceContainerLowest = Color.White,
  surfaceContainerLow = Color(0xFFF8FAFC),
  surfaceContainer = Color(0xFFF1F5F9),
  surfaceContainerHigh = LightSurfaceVariant,
  surfaceContainerHighest = Color(0xFFCBD5E1),
  outline = LightOutline,
  outlineVariant = Color(0xFFE2E8F0),
  error = Color(0xFFE11D48),
  onError = Color.White,
)

val TinyPcShapes = Shapes(
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun TinyPcTheme(
  darkTheme: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) TinyPcDarkColorScheme else TinyPcLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = TinyPcTypography,
    shapes = TinyPcShapes,
    content = content,
  )
}
