package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage

private val AmoledColorScheme =
  darkColorScheme(
    primary = PureWhite,
    onPrimary = AmoledBlack,
    primaryContainer = GraphiteElevated,
    onPrimaryContainer = SilverPrimary,
    secondary = IceAccent,
    onSecondary = AmoledBlack,
    secondaryContainer = GraphiteCard,
    onSecondaryContainer = SilverPrimary,
    tertiary = SilverSecondary,
    onTertiary = AmoledBlack,
    background = AmoledBlack,
    onBackground = PureWhite,
    surface = GraphiteBase,
    onSurface = PureWhite,
    surfaceVariant = GraphiteCard,
    onSurfaceVariant = SilverSecondary,
    outline = GraphiteBorder,
    outlineVariant = GraphiteBorder,
    error = AlertRose,
    onError = AmoledBlack,
  )

private val MotopediaShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun MotopediaTheme(
  language: AppLanguage = AppLanguage.EN,
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = AmoledColorScheme,
    typography = buildMotopediaTypography(language),
    shapes = MotopediaShapes,
    content = content,
  )
}
