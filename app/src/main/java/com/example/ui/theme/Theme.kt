package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PanelLightColorScheme = lightColorScheme(
  primary = PanelColors.Ink,
  onPrimary = PanelColors.Cream,
  primaryContainer = PanelColors.YellowWash,
  onPrimaryContainer = PanelColors.OnYellowSoft,
  secondary = PanelColors.Lavender,
  onSecondary = PanelColors.OnLavender,
  secondaryContainer = PanelColors.LavenderWash,
  onSecondaryContainer = PanelColors.OnLavender,
  tertiary = PanelColors.Mint,
  onTertiary = PanelColors.OnMint,
  tertiaryContainer = PanelColors.MintWash,
  onTertiaryContainer = PanelColors.OnMintSoft,
  background = PanelColors.Canvas,
  onBackground = PanelColors.Ink,
  surface = PanelColors.CardWhite,
  onSurface = PanelColors.Ink,
  surfaceVariant = PanelColors.HairlineSoft,
  onSurfaceVariant = PanelColors.MutedDeep,
  outline = PanelColors.Hairline,
  outlineVariant = PanelColors.HairlineSoft,
  error = StatusDangerText,
  onError = Color.White,
  errorContainer = StatusDangerBg,
  onErrorContainer = StatusDangerText
)

private val PanelDarkColorScheme = darkColorScheme(
  primary = PanelColors.Cream,
  onPrimary = PanelColors.Ink,
  primaryContainer = PanelColors.PlumBlob,
  onPrimaryContainer = PanelColors.Cream,
  secondary = PanelColors.Lavender,
  onSecondary = PanelColors.OnLavender,
  secondaryContainer = PanelColors.PlumBlob,
  onSecondaryContainer = PanelColors.Cream,
  tertiary = PanelColors.Mint,
  onTertiary = PanelColors.OnMint,
  tertiaryContainer = PanelColors.PlumBlob,
  onTertiaryContainer = PanelColors.Cream,
  background = PanelColors.Plum,
  onBackground = PanelColors.Cream,
  surface = PanelColors.Plum,
  onSurface = PanelColors.Cream,
  surfaceVariant = PanelColors.PlumBlob,
  onSurfaceVariant = PanelColors.Cream,
  outline = PanelColors.PlumBlob,
  outlineVariant = PanelColors.PlumBlob,
  error = PanelColors.Coral,
  onError = PanelColors.Ink,
  errorContainer = PanelColors.PlumBlob,
  onErrorContainer = PanelColors.Cream
)

@Composable
fun ScholaTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit
) {
  val colorScheme = if (darkTheme) PanelDarkColorScheme else PanelLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = androidx.compose.material3.Shapes(
      extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(Radius.xs),
      small = androidx.compose.foundation.shape.RoundedCornerShape(Radius.sm),
      medium = androidx.compose.foundation.shape.RoundedCornerShape(Radius.md),
      large = androidx.compose.foundation.shape.RoundedCornerShape(Radius.lg),
      extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(Radius.hero)
    ),
    content = content
  )
}

// Backward-compatible alias
@Composable
fun RevenexTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit
) {
  ScholaTheme(darkTheme = darkTheme, content = content)
}