package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun DealtWithItTheme(
  primaryColor: Color = TeamsPurple,
  darkTheme: Boolean = true, // Teams default dark aesthetic for industrial field usage
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) {
    darkColorScheme(
      primary = primaryColor,
      onPrimary = Color.White,
      primaryContainer = primaryColor.copy(alpha = 0.25f),
      onPrimaryContainer = Color.White,
      secondary = TeamsPurpleDark,
      onSecondary = Color.White,
      tertiary = HazardAmber,
      background = TeamsDarkBg,
      onBackground = TeamsDarkTextPrimary,
      surface = TeamsDarkSurface,
      onSurface = TeamsDarkTextPrimary,
      surfaceVariant = TeamsDarkCard,
      onSurfaceVariant = TeamsDarkTextSecondary,
      outline = TeamsDarkBorder
    )
  } else {
    lightColorScheme(
      primary = primaryColor,
      onPrimary = Color.White,
      primaryContainer = primaryColor.copy(alpha = 0.15f),
      onPrimaryContainer = primaryColor,
      secondary = TeamsPurple,
      onSecondary = Color.White,
      tertiary = HazardAmberDark,
      background = TeamsLightBg,
      onBackground = TeamsLightTextPrimary,
      surface = TeamsLightSurface,
      onSurface = TeamsLightTextPrimary,
      surfaceVariant = TeamsLightCard,
      onSurfaceVariant = TeamsLightTextSecondary,
      outline = TeamsLightBorder
    )
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content
  )
}
