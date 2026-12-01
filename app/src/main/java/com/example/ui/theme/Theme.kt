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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = LegalNavyPrimary,
    onPrimary = Color.White,
    primaryContainer = LegalPowderBlueContainer,
    onPrimaryContainer = LegalDeepInk,
    secondary = LegalRoyalAccent,
    onSecondary = Color.White,
    secondaryContainer = SoftSlateSurfaceVariant,
    onSecondaryContainer = LegalDeepInk,
    tertiary = LegalDeepInk,
    onTertiary = Color.White,
    tertiaryContainer = SoftSlateSurfaceVariant,
    onTertiaryContainer = LegalDeepInk,
    background = SoftAlabasterBg,
    onBackground = LegalDeepInk,
    surface = PureWhiteSurface,
    onSurface = LegalDeepInk,
    surfaceVariant = SoftSlateSurfaceVariant,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLowest = PureWhiteSurface,
    surfaceContainerLow = Color(0xFFFAFBFD),
    surfaceContainer = Color(0xFFF0F3F8),
    surfaceContainerHigh = SoftSlateSurfaceVariant,
    surfaceContainerHighest = Color(0xFFDDE4EF),
    outline = SoftBorderGray,
    outlineVariant = Color(0xFFE3E8F0),
    error = HearingAlertRed,
    onError = Color.White,
    errorContainer = HearingAlertRedBgLight,
    onErrorContainer = HearingAlertRed
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkSkyPrimary,
    onPrimary = Color(0xFF071B3B),
    primaryContainer = DarkNavyContainer,
    onPrimaryContainer = Color(0xFFDCEAFF),
    secondary = Color(0xFF6B9AE8),
    onSecondary = Color(0xFF081B36),
    secondaryContainer = DarkElevatedVariant,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = Color(0xFFE2E8F0),
    onTertiary = AmoledBlackBg,
    tertiaryContainer = DarkElevatedVariant,
    onTertiaryContainer = DarkTextPrimary,
    background = AmoledBlackBg,
    onBackground = DarkTextPrimary,
    surface = DarkSlateSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkElevatedVariant,
    onSurfaceVariant = DarkTextMuted,
    surfaceContainerLowest = AmoledBlackBg,
    surfaceContainerLow = DarkSlateSurface,
    surfaceContainer = DarkSlateSurface,
    surfaceContainerHigh = DarkElevatedVariant,
    surfaceContainerHighest = Color(0xFF253145),
    outline = DarkBorderGray,
    outlineVariant = Color(0xFF1F2A3D),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = HearingAlertRedBgDark,
    onErrorContainer = Color(0xFFFECACA)
)

val AgendaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AgendaLegalTheme(
    themeMode: ThemeMode = ThemeMode.AUTO,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.AUTO -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AgendaTypography,
        shapes = AgendaShapes,
        content = content
    )
}
