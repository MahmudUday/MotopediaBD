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
import com.example.data.local.AppLanguage
import com.example.data.local.AppThemeMode

private val MotopediaDarkScheme = darkColorScheme(
  primary = MotopediaRed,
  onPrimary = PureWhite,
  primaryContainer = Color(0xFF4A1719),
  onPrimaryContainer = Color(0xFFFFDAD8),
  secondary = SilverPrimary,
  onSecondary = AmoledBlack,
  secondaryContainer = GraphiteCard,
  onSecondaryContainer = SilverPrimary,
  tertiary = VerifiedEmerald,
  onTertiary = AmoledBlack,
  background = Color(0xFF07080A),
  onBackground = PureWhite,
  surface = Color(0xFF101216),
  onSurface = PureWhite,
  surfaceVariant = Color(0xFF191D23),
  onSurfaceVariant = SilverSecondary,
  outline = Color(0xFF303640),
  outlineVariant = GraphiteBorder,
  error = AlertRose,
  onError = PureWhite,
)

private val MotopediaLightScheme = lightColorScheme(
  primary = MotopediaRedDark,
  onPrimary = PureWhite,
  primaryContainer = Color(0xFFFFDAD8),
  onPrimaryContainer = Color(0xFF410006),
  secondary = Color(0xFF4D5967),
  onSecondary = PureWhite,
  secondaryContainer = Color(0xFFE9EDF2),
  onSecondaryContainer = Color(0xFF20262D),
  tertiary = Color(0xFF18794E),
  onTertiary = PureWhite,
  background = Color(0xFFF3F4F6),
  onBackground = Color(0xFF17191D),
  surface = PureWhite,
  onSurface = Color(0xFF17191D),
  surfaceVariant = Color(0xFFE8EBEF),
  onSurfaceVariant = Color(0xFF59616C),
  outline = Color(0xFFD5D9E0),
  outlineVariant = Color(0xFFE2E5EA),
  error = Color(0xFFBA1A1A),
  onError = PureWhite,
)

private val MotopediaShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun MotopediaTheme(
  language: AppLanguage = AppLanguage.EN,
  themeMode: AppThemeMode = AppThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = if (when (themeMode) { AppThemeMode.SYSTEM -> isSystemInDarkTheme(); AppThemeMode.LIGHT -> false; AppThemeMode.DARK -> true }) MotopediaDarkScheme else MotopediaLightScheme,
    typography = buildMotopediaTypography(language),
    shapes = MotopediaShapes,
    content = content,
  )
}
