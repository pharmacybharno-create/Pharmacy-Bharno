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

private val DarkColorScheme = darkColorScheme(
  primary = BoundaryEmerald,
  onPrimary = OnBoundaryEmerald,
  primaryContainer = EmeraldContainerDark,
  onPrimaryContainer = OnEmeraldContainerDark,
  secondary = FloodlightGold,
  onSecondary = OnFloodlightGold,
  tertiary = CrimsonSeam,
  onTertiary = Color.White,
  background = TurfNightBg,
  onBackground = ChalkWhite,
  surface = DugoutSurface,
  onSurface = ChalkWhite,
  surfaceVariant = ScoreStripSurface,
  onSurfaceVariant = MutedTurfText,
  outline = StadiumOutlineDark,
)

private val LightColorScheme = lightColorScheme(
  primary = DeepPitchGreen,
  onPrimary = Color.White,
  primaryContainer = EmeraldContainerLight,
  onPrimaryContainer = OnEmeraldContainerLight,
  secondary = TrophyAmber,
  onSecondary = Color.White,
  tertiary = LeatherCrimson,
  onTertiary = Color.White,
  background = PitchDayBg,
  onBackground = InkForest,
  surface = CardWhite,
  onSurface = InkForest,
  surfaceVariant = SoftMintSurface,
  onSurfaceVariant = MutedForestText,
  outline = StadiumOutlineLight,
)

private val AppShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CreaseLiveTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = AppShapes,
    content = content,
  )
}
