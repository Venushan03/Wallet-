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

enum class ThemeMode {
  DARK,
  LIGHT,
  SYSTEM,
}

private val VcwDarkColorScheme =
  darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianBase,
    primaryContainer = ObsidianSurfaceBright,
    onPrimaryContainer = TextPrimaryDark,
    secondary = VaultEmerald,
    onSecondary = ObsidianBase,
    secondaryContainer = Color(0xFF0D2E27),
    onSecondaryContainer = Color(0xFF6EE7B7),
    tertiary = ChampagneGold,
    onTertiary = ObsidianBase,
    tertiaryContainer = Color(0xFF2D200B),
    onTertiaryContainer = WarmAmber,
    background = ObsidianBase,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF1F293D),
    error = CrimsonAlert,
    onError = Color.White,
    errorContainer = Color(0xFF3B1219),
    onErrorContainer = Color(0xFFFCA5A5),
  )

private val VcwLightColorScheme =
  lightColorScheme(
    primary = DeepCyan,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = VaultEmeraldDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = TitaniumBase,
    onBackground = TextPrimaryLight,
    surface = TitaniumSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = TitaniumSurfaceElevated,
    onSurfaceVariant = TextSecondaryLight,
    outline = TitaniumOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
  )

val VcwShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun VcwTheme(
  themeMode: ThemeMode = ThemeMode.DARK,
  content: @Composable () -> Unit,
) {
  val useDark =
    when (themeMode) {
      ThemeMode.DARK -> true
      ThemeMode.LIGHT -> false
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
  val colorScheme = if (useDark) VcwDarkColorScheme else VcwLightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = VcwTypography,
    shapes = VcwShapes,
    content = content,
  )
}
