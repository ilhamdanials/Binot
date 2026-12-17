package com.obinot.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import platform.UIKit.UIApplication
import platform.UIKit.UIStatusBarStyleDarkContent
import platform.UIKit.UIStatusBarStyleLightContent
import platform.UIKit.setStatusBarStyle

/**
 * iOS theme: two palettes — Duo Mode (exact match with Android's Duo Mode)
 * and a Material 3 baseline palette — each with light, dark and AMOLED modes.
 */
private val ExpressiveShapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(32.dp),
    extraLarge = RoundedCornerShape(48.dp)
)

private val DuoLightColorScheme = lightColorScheme(
    primary = Color(0xFF111111),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF1C1C1C),
    onPrimaryContainer = Color(0xFFFFFFFF),
    inversePrimary = Color(0xFFCFCFCF),
    secondary = DuoVioletLight,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = DuoVioletContainerLight,
    onSecondaryContainer = Color(0xFF1B0F5C),
    tertiary = DuoCyanLight,
    onTertiary = Color(0xFF002B33),
    tertiaryContainer = DuoCyanContainerLight,
    onTertiaryContainer = Color(0xFF003641),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF111111),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFEFEFEF),
    onSurfaceVariant = Color(0xFF4A4A4A),
    surfaceTint = Color(0xFF111111),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE2E2E2),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F7F7),
    surfaceContainer = Color(0xFFF7F7F7),
    surfaceContainerHigh = Color(0xFFEFEFEF),
    surfaceContainerHighest = Color(0xFFE8E8E8),
    inverseSurface = Color(0xFF1C1C1C),
    inverseOnSurface = Color(0xFFF7F7F7),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFFC4C4C4),
    outlineVariant = Color(0xFFDFDFDF),
    scrim = Color(0xFF000000),
    primaryFixed = Color(0xFFEFEFEF),
    primaryFixedDim = Color(0xFFD9D9D9),
    onPrimaryFixed = Color(0xFF111111),
    onPrimaryFixedVariant = Color(0xFF333333),
    secondaryFixed = Color(0xFFDCE7FF),
    secondaryFixedDim = Color(0xFFB9D0FF),
    onSecondaryFixed = Color(0xFF0B2B59),
    onSecondaryFixedVariant = Color(0xFF1F4A8A),
    tertiaryFixed = Color(0xFFD7EEE9),
    tertiaryFixedDim = Color(0xFFB2DCD3),
    onTertiaryFixed = Color(0xFF043B36),
    onTertiaryFixedVariant = Color(0xFF0B544D)
)

private val DuoDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF5F5F5),
    onPrimary = Color(0xFF111111),
    primaryContainer = Color(0xFF2A2A2A),
    onPrimaryContainer = Color(0xFFF5F5F5),
    inversePrimary = Color(0xFF4A4A4A),
    secondary = DuoVioletDark,
    onSecondary = Color(0xFF1A0B4D),
    secondaryContainer = DuoVioletContainerDark,
    onSecondaryContainer = Color(0xFFE6DEFF),
    tertiary = DuoCyanDark,
    onTertiary = Color(0xFF003641),
    tertiaryContainer = DuoCyanContainerDark,
    onTertiaryContainer = Color(0xFFC5F6FF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF5F5F5),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF5F5F5),
    surfaceVariant = Color(0xFF1C1C1C),
    onSurfaceVariant = Color(0xFFC7C7C7),
    surfaceTint = Color(0xFFF5F5F5),
    surfaceBright = Color(0xFF2A2A2A),
    surfaceDim = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF111111),
    surfaceContainer = Color(0xFF111111),
    surfaceContainerHigh = Color(0xFF1C1C1C),
    surfaceContainerHighest = Color(0xFF262626),
    inverseSurface = Color(0xFFF5F5F5),
    inverseOnSurface = Color(0xFF111111),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    outline = Color(0xFF5C5C5C),
    outlineVariant = Color(0xFF2E2E2E),
    scrim = Color(0xFF000000),
    primaryFixed = Color(0xFF2A2A2A),
    primaryFixedDim = Color(0xFF3A3A3A),
    onPrimaryFixed = Color(0xFFF5F5F5),
    onPrimaryFixedVariant = Color(0xFFCFCFCF),
    secondaryFixed = Color(0xFFDCE7FF),
    secondaryFixedDim = Color(0xFFB9D0FF),
    onSecondaryFixed = Color(0xFF0B2B59),
    onSecondaryFixedVariant = Color(0xFF1F4A8A),
    tertiaryFixed = Color(0xFFD7EEE9),
    tertiaryFixedDim = Color(0xFFB2DCD3),
    onTertiaryFixed = Color(0xFF043B36),
    onTertiaryFixedVariant = Color(0xFF0B544D)
)

private val MaterialLightColorScheme = lightColorScheme(
    primary = Color(0xFF6750A4),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    inversePrimary = Color(0xFFD0BCFF),
    secondary = Color(0xFF625B71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE8DEF8),
    onSecondaryContainer = Color(0xFF1D192B),
    tertiary = Color(0xFF7D5260),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD8E4),
    onTertiaryContainer = Color(0xFF31111D),
    background = Color(0xFFFFFBFE),
    onBackground = Color(0xFF1C1B1F),
    surface = Color(0xFFFFFBFE),
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFE7E0EC),
    onSurfaceVariant = Color(0xFF49454F),
    surfaceTint = Color(0xFF6750A4),
    surfaceBright = Color(0xFFFFFBFE),
    surfaceDim = Color(0xFFDED8E1),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F2FA),
    surfaceContainer = Color(0xFFF3EDF7),
    surfaceContainerHigh = Color(0xFFECE6F0),
    surfaceContainerHighest = Color(0xFFE6E0E9),
    inverseSurface = Color(0xFF313033),
    inverseOnSurface = Color(0xFFF4EFF4),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFF79747E),
    outlineVariant = Color(0xFFCAC4D0),
    scrim = Color(0xFF000000),
    primaryFixed = Color(0xFFEADDFF),
    primaryFixedDim = Color(0xFFD0BCFF),
    onPrimaryFixed = Color(0xFF21005D),
    onPrimaryFixedVariant = Color(0xFF4F378B),
    secondaryFixed = Color(0xFFE8DEF8),
    secondaryFixedDim = Color(0xFFCCC2DC),
    onSecondaryFixed = Color(0xFF1D192B),
    onSecondaryFixedVariant = Color(0xFF4A4458),
    tertiaryFixed = Color(0xFFFFD8E4),
    tertiaryFixedDim = Color(0xFFEFB8C8),
    onTertiaryFixed = Color(0xFF31111D),
    onTertiaryFixedVariant = Color(0xFF633B48)
)

private fun materialDarkColorScheme(amoled: Boolean): ColorScheme = darkColorScheme(
    primary = Color(0xFFD0BCFF),
    onPrimary = Color(0xFF381E72),
    primaryContainer = if (amoled) Color(0xFF2A2140) else Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEADDFF),
    inversePrimary = Color(0xFF6750A4),
    secondary = Color(0xFFCCC2DC),
    onSecondary = Color(0xFF332D41),
    secondaryContainer = if (amoled) Color(0xFF232028) else Color(0xFF4A4458),
    onSecondaryContainer = Color(0xFFE8DEF8),
    tertiary = Color(0xFFEFB8C8),
    onTertiary = Color(0xFF492532),
    tertiaryContainer = if (amoled) Color(0xFF33222A) else Color(0xFF633B48),
    onTertiaryContainer = Color(0xFFFFD8E4),
    background = if (amoled) Color(0xFF000000) else Color(0xFF1C1B1F),
    onBackground = Color(0xFFE6E1E5),
    surface = if (amoled) Color(0xFF000000) else Color(0xFF1C1B1F),
    onSurface = Color(0xFFE6E1E5),
    surfaceVariant = if (amoled) Color(0xFF1A1A1D) else Color(0xFF49454F),
    onSurfaceVariant = Color(0xFFCAC4D0),
    surfaceTint = Color(0xFFD0BCFF),
    surfaceBright = if (amoled) Color(0xFF1C1B1F) else Color(0xFF3B383E),
    surfaceDim = if (amoled) Color(0xFF000000) else Color(0xFF141218),
    surfaceContainerLowest = if (amoled) Color(0xFF000000) else Color(0xFF0F0D13),
    surfaceContainerLow = if (amoled) Color(0xFF080809) else Color(0xFF1D1B20),
    surfaceContainer = if (amoled) Color(0xFF0B0B0D) else Color(0xFF211F26),
    surfaceContainerHigh = if (amoled) Color(0xFF111114) else Color(0xFF2B2930),
    surfaceContainerHighest = if (amoled) Color(0xFF17171A) else Color(0xFF36343B),
    inverseSurface = Color(0xFFE6E1E5),
    inverseOnSurface = Color(0xFF313033),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    outline = Color(0xFF938F99),
    outlineVariant = if (amoled) Color(0xFF26262A) else Color(0xFF49454F),
    scrim = Color(0xFF000000)
)

@Composable
actual fun PlatformBinotTheme(
    themeMode: Int,
    colorStyle: ColorStyle,
    content: @Composable () -> Unit
) {
    val isSystemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        1 -> false
        2, 3 -> true
        else -> isSystemDark
    }
    val isAmoled = themeMode == 3
    IosStatusBarAppearance(darkIcons = !isDark)

    if (colorStyle == ColorStyle.DUO_MODE) {
        val duoScheme = if (isDark) DuoDarkColorScheme else DuoLightColorScheme
        CompositionLocalProvider(LocalIsDuoMode provides true) {
            MaterialTheme(
                colorScheme = duoScheme,
                shapes = ExpressiveShapes,
                typography = Typography,
                content = content
            )
        }
        return
    }

    val scheme = if (isDark) materialDarkColorScheme(isAmoled) else MaterialLightColorScheme
    CompositionLocalProvider(LocalIsDuoMode provides false) {
        MaterialTheme(
            colorScheme = scheme,
            shapes = ExpressiveShapes,
            typography = Typography,
            content = content
        )
    }
}

@Composable
private fun IosStatusBarAppearance(darkIcons: Boolean) {
    DisposableEffect(darkIcons) {
        UIApplication.sharedApplication.setStatusBarStyle(
            statusBarStyle = if (darkIcons) {
                UIStatusBarStyleDarkContent
            } else {
                UIStatusBarStyleLightContent
            },
            animated = true
        )
        onDispose { }
    }
}
