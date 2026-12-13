package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
  primary = NavyPrimary,
  onPrimary = Color.White,
  primaryContainer = NavyPrimaryContainer,
  onPrimaryContainer = OnNavyPrimaryContainer,
  secondary = AmberSecondary,
  onSecondary = Color.White,
  secondaryContainer = AmberSecondaryContainer,
  onSecondaryContainer = OnAmberSecondaryContainer,
  tertiary = EmeraldTertiary,
  onTertiary = Color.White,
  tertiaryContainer = EmeraldTertiaryContainer,
  onTertiaryContainer = OnEmeraldTertiaryContainer,
  background = LimestoneBackground,
  onBackground = InkOnLight,
  surface = CardSurface,
  onSurface = InkOnLight,
  surfaceVariant = SandSurfaceVariant,
  onSurfaceVariant = InkMuted,
  outline = SlateOutline,
  outlineVariant = SlateOutlineVariant,
  error = ErrorRed,
  onError = Color.White,
  errorContainer = ErrorContainerLight,
  onErrorContainer = Color(0xFF410E0B),
)

private val DarkColorScheme = darkColorScheme(
  primary = DarkPrimaryBlue,
  onPrimary = Color(0xFF071B2E),
  primaryContainer = DarkPrimaryContainer,
  onPrimaryContainer = Color(0xFFD6E8F8),
  secondary = DarkAmberSecondary,
  onSecondary = Color(0xFF2B1800),
  secondaryContainer = DarkAmberContainer,
  onSecondaryContainer = Color(0xFFFFDDB3),
  tertiary = DarkEmeraldTertiary,
  onTertiary = Color(0xFF022618),
  tertiaryContainer = DarkEmeraldContainer,
  onTertiaryContainer = Color(0xFFB7F5DA),
  background = DarkNavyBackground,
  onBackground = InkOnDark,
  surface = DarkNavySurface,
  onSurface = InkOnDark,
  surfaceVariant = DarkNavySurfaceVariant,
  onSurfaceVariant = InkMutedDark,
  outline = Color(0xFF56687A),
  outlineVariant = Color(0xFF2A3E52),
  error = DarkErrorRed,
  onError = Color(0xFF3E0A06),
  errorContainer = DarkErrorContainer,
  onErrorContainer = Color(0xFFFCDAD7),
)

val AppShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ShakirSadatTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
