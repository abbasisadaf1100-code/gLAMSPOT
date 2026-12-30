package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = RoseGoldPrimary,
    onPrimary = Color.White,
    primaryContainer = VelvetPlumSurfaceVariant,
    onPrimaryContainer = RoseGoldLight,
    secondary = ChampagneGold,
    onSecondary = VelvetPlumDark,
    secondaryContainer = VelvetPlumSurfaceVariant,
    onSecondaryContainer = ChampagneGold,
    tertiary = RoseGoldLight,
    onTertiary = VelvetPlumDark,
    background = VelvetPlumDark,
    onBackground = TextPrimaryDark,
    surface = VelvetPlumSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = VelvetPlumSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    outline = VelvetPlumBorder,
    outlineVariant = VelvetPlumBorder.copy(alpha = 0.5f)
  )

private val LightColorScheme =
  lightColorScheme(
    primary = RoseGoldLightMode,
    onPrimary = Color.White,
    primaryContainer = LightSurfaceVariant,
    onPrimaryContainer = RoseGoldLightMode,
    secondary = ChampagneGoldDark,
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = ChampagneGoldDark,
    tertiary = RoseGoldPrimary,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    outline = LightBorder,
    outlineVariant = LightBorder.copy(alpha = 0.5f)
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false, // Keep bespoke beauty palette for brand consistency
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
