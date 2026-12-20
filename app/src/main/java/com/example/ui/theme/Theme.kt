package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.model.ThemePreference

private val LightColors =
  lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = SaffronSecondary,
    onSecondary = SaffronOnSecondary,
    secondaryContainer = SaffronContainer,
    onSecondaryContainer = SaffronOnContainer,
    tertiary = IndigoTertiary,
    tertiaryContainer = IndigoContainer,
    background = WarmIvoryBackground,
    onBackground = CharcoalOnSurface,
    surface = PureAlabasterSurface,
    onSurface = CharcoalOnSurface,
    surfaceVariant = SoftSandSurfaceVariant,
    onSurfaceVariant = MutedOliveOnSurfaceVariant,
    outline = WarmOutline,
  )

private val DarkColors =
  darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkEmeraldOnPrimary,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = DarkEmeraldOnContainer,
    secondary = DarkSaffronSecondary,
    onSecondary = DarkSaffronOnSecondary,
    secondaryContainer = DarkSaffronContainer,
    onSecondaryContainer = DarkSaffronOnContainer,
    tertiary = DarkIndigoTertiary,
    tertiaryContainer = DarkIndigoContainer,
    background = MidnightBackground,
    onBackground = CreamOnSurface,
    surface = MidnightSurface,
    onSurface = CreamOnSurface,
    surfaceVariant = MidnightSurfaceVariant,
    onSurfaceVariant = MutedSageOnSurfaceVariant,
    outline = MidnightOutline,
  )

private val StudioShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
  )

@Composable
fun QuickPostStudioTheme(
  themePreference: ThemePreference = ThemePreference.SYSTEM,
  content: @Composable () -> Unit,
) {
  val useDark =
    when (themePreference) {
      ThemePreference.SYSTEM -> isSystemInDarkTheme()
      ThemePreference.LIGHT -> false
      ThemePreference.DARK -> true
    }

  MaterialTheme(
    colorScheme = if (useDark) DarkColors else LightColors,
    typography = StudioTypography,
    shapes = StudioShapes,
    content = content,
  )
}
