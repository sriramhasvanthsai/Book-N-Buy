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
  primary = TerracottaPrimary,
  onPrimary = Color.White,
  primaryContainer = TerracottaContainer,
  onPrimaryContainer = TerracottaOnContainer,
  secondary = TealSecondary,
  onSecondary = Color.White,
  secondaryContainer = TealContainer,
  onSecondaryContainer = TealOnContainer,
  tertiary = TealSecondary,
  onTertiary = Color.White,
  background = CreamBackground,
  onBackground = InkText,
  surface = SurfaceWhite,
  onSurface = InkText,
  surfaceVariant = SurfaceAlt,
  onSurfaceVariant = MutedText,
  outline = BorderWarm,
  outlineVariant = SurfaceAlt,
  error = DangerRed,
  onError = Color.White,
  errorContainer = DangerContainer,
  onErrorContainer = DangerRed,
)

private val DarkColorScheme = darkColorScheme(
  primary = TerracottaDark,
  onPrimary = Color(0xFF3F1202),
  primaryContainer = Color(0xFF5D230E),
  onPrimaryContainer = TerracottaContainer,
  secondary = TealDark,
  onSecondary = Color(0xFF042927),
  secondaryContainer = Color(0xFF134441),
  onSecondaryContainer = TealContainer,
  background = DarkBackground,
  onBackground = DarkText,
  surface = DarkSurface,
  onSurface = DarkText,
  surfaceVariant = DarkSurfaceAlt,
  onSurfaceVariant = DarkMutedText,
  outline = DarkBorder,
  outlineVariant = DarkSurfaceAlt,
  error = Color(0xFFFF8984),
  onError = Color(0xFF4D0A0A),
  errorContainer = Color(0xFF6B1A1A),
  onErrorContainer = Color(0xFFFFDAD8),
)

val BookNBuyShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BookNBuyTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = BookNBuyShapes,
    content = content,
  )
}
