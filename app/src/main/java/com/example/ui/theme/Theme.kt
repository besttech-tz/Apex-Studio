package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private fun buildLightColorScheme(p: ApexColorPalette) = lightColorScheme(
    primary = p.primaryActionBlue,
    onPrimary = Color.White,
    primaryContainer = p.royalBlueLight,
    onPrimaryContainer = p.royalBlueDark,
    secondary = p.textPrimarySlate,
    onSecondary = p.onInvertedInk,
    secondaryContainer = p.softCardSurface,
    onSecondaryContainer = p.textPrimarySlate,
    tertiary = EmeraldSuccess,
    onTertiary = Color.White,
    background = p.homeBackground,
    onBackground = p.textPrimarySlate,
    surface = p.pureWhiteCard,
    onSurface = p.textPrimarySlate,
    surfaceVariant = p.softCardSurface,
    onSurfaceVariant = p.textSecondarySlate,
    outline = p.cardBorderLight,
    outlineVariant = p.subtleDivider,
    error = CoralRed,
    onError = Color.White
)

private fun buildDarkColorScheme(p: ApexColorPalette) = darkColorScheme(
    primary = p.primaryActionBlue,
    onPrimary = Color.White,
    primaryContainer = p.royalBlueLight,
    onPrimaryContainer = p.royalBlueDark,
    secondary = p.textPrimarySlate,
    onSecondary = p.onInvertedInk,
    secondaryContainer = p.softCardSurface,
    onSecondaryContainer = p.textPrimarySlate,
    tertiary = EmeraldSuccess,
    onTertiary = Color(0xFF052E16),
    background = p.homeBackground,
    onBackground = p.textPrimarySlate,
    surface = p.pureWhiteCard,
    onSurface = p.textPrimarySlate,
    surfaceVariant = p.softCardSurface,
    onSurfaceVariant = p.textSecondarySlate,
    outline = p.cardBorderLight,
    outlineVariant = p.subtleDivider,
    error = CoralRed,
    onError = Color.White
)

val ApexModernShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ApexProtocolTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> systemDark
    }
    val palette = if (useDark) DarkApexPalette else LightApexPalette
    if (ApexThemeState.activePalette !== palette) {
        ApexThemeState.activePalette = palette
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                @Suppress("DEPRECATION")
                window.statusBarColor = palette.homeBackground.toArgb()
                @Suppress("DEPRECATION")
                window.navigationBarColor = palette.pureWhiteCard.toArgb()
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDark
                    isAppearanceLightNavigationBars = !useDark
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = if (useDark) buildDarkColorScheme(palette) else buildLightColorScheme(palette),
        typography = Typography,
        shapes = ApexModernShapes,
        content = content
    )
}
