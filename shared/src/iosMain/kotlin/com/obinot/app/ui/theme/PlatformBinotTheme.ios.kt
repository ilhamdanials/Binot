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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * iOS mirror of Android's Material 3 Expressive theme (`Theme.kt`), without
 * MaterialKolor: Duo Mode uses the exact same light/dark schemes, AMOLED uses
 * pure-black surfaces, and the other color styles derive palettes from a seed
 * color matching the style.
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

private fun mix(a: Color, b: Color, amount: Float): Color {
    val t = amount.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * t,
        green = a.green + (b.green - a.green) * t,
        blue = a.blue + (b.blue - a.blue) * t,
        alpha = a.alpha + (b.alpha - a.alpha) * t
    )
}

private fun seedColorFor(style: ColorStyle): Color = when (style) {
    ColorStyle.TONAL_SPOT -> PrimaryPurple
    ColorStyle.VIBRANT -> VibrantPink
    ColorStyle.EXPRESSIVE -> PrimaryPurple
    ColorStyle.FRUIT_SALAD -> VibrantOrange
    ColorStyle.NEUTRAL -> Color(0xFF6E6E7A)
    ColorStyle.FIDELITY -> PrimaryPurple
    ColorStyle.MONOCHROME -> Color(0xFF6B6B6B)
    ColorStyle.DUO_MODE -> PrimaryPurple
}

private fun buildLightScheme(seed: Color, monochrome: Boolean): ColorScheme {
    val base = if (monochrome) Color(0xFF3A3A3A) else seed
    val ink = Color(0xFF141416)
    val background = mix(Color.White, base, 0.03f)
    return lightColorScheme(
        primary = base,
        onPrimary = Color.White,
        primaryContainer = mix(Color.White, base, 0.20f),
        onPrimaryContainer = mix(base, Color.Black, 0.35f),
        inversePrimary = mix(Color.White, base, 0.55f),
        secondary = mix(base, Color(0xFF555555), 0.30f),
        onSecondary = Color.White,
        secondaryContainer = mix(Color.White, base, 0.14f),
        onSecondaryContainer = mix(base, Color.Black, 0.45f),
        tertiary = mix(base, Color(0xFF22D3EE), 0.45f),
        onTertiary = Color.White,
        tertiaryContainer = mix(Color.White, Color(0xFF22D3EE), 0.22f),
        onTertiaryContainer = Color(0xFF003641),
        background = background,
        onBackground = ink,
        surface = background,
        onSurface = ink,
        surfaceVariant = mix(Color.White, base, 0.09f),
        onSurfaceVariant = Color(0xFF4A4A4A),
        surfaceTint = base,
        inverseSurface = Color(0xFF1C1C1C),
        inverseOnSurface = Color(0xFFF7F7F7),
        error = Color(0xFFB3261E),
        onError = Color.White,
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
        outline = mix(Color.White, base, 0.32f),
        outlineVariant = mix(Color.White, base, 0.16f),
        scrim = Color.Black,
        surfaceBright = Color.White,
        surfaceDim = mix(Color(0xFFE8E8EA), base, 0.06f),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = mix(Color(0xFFF7F7F9), base, 0.05f),
        surfaceContainer = mix(Color(0xFFF4F4F7), base, 0.06f),
        surfaceContainerHigh = mix(Color(0xFFEFEFF2), base, 0.08f),
        surfaceContainerHighest = mix(Color(0xFFE8E8EC), base, 0.09f)
    )
}

private fun buildDarkScheme(seed: Color, monochrome: Boolean, amoled: Boolean): ColorScheme {
    val base = if (monochrome) Color(0xFFB8B8B8) else seed
    val background = if (amoled) Color.Black else mix(Color(0xFF141416), base, 0.10f)
    val surface = if (amoled) Color.Black else mix(Color(0xFF16171C), base, 0.12f)
    val primary = mix(base, Color.White, 0.35f)
    return darkColorScheme(
        primary = primary,
        onPrimary = Color(0xFF141414),
        primaryContainer = mix(Color(0xFF1E1F28), base, 0.38f),
        onPrimaryContainer = Color(0xFFF5F5F5),
        inversePrimary = mix(base, Color.Black, 0.20f),
        secondary = mix(base, Color.White, 0.25f),
        onSecondary = Color(0xFF141414),
        secondaryContainer = mix(Color(0xFF1C1D24), base, 0.34f),
        onSecondaryContainer = Color(0xFFEDE9FF),
        tertiary = mix(base, Color(0xFF22D3EE), 0.45f),
        onTertiary = Color(0xFF003641),
        tertiaryContainer = mix(Color(0xFF0B3A44), base, 0.20f),
        onTertiaryContainer = Color(0xFFC5F6FF),
        background = background,
        onBackground = Color(0xFFF5F5F5),
        surface = surface,
        onSurface = Color(0xFFF5F5F5),
        surfaceVariant = if (amoled) Color(0xFF0E0E10) else mix(Color(0xFF1C1C1C), base, 0.13f),
        onSurfaceVariant = Color(0xFFC7C7C7),
        surfaceTint = primary,
        inverseSurface = Color(0xFFF5F5F5),
        inverseOnSurface = Color(0xFF111111),
        error = Color(0xFFF2B8B5),
        onError = Color(0xFF601410),
        errorContainer = Color(0xFF8C1D18),
        onErrorContainer = Color(0xFFF9DEDC),
        outline = mix(Color(0xFF38383C), base, 0.25f),
        outlineVariant = if (amoled) Color(0xFF1F1F22) else mix(Color(0xFF2E2E32), base, 0.18f),
        scrim = Color.Black,
        surfaceBright = if (amoled) Color(0xFF141416) else mix(Color(0xFF2A2A2A), base, 0.14f),
        surfaceDim = if (amoled) Color.Black else background,
        surfaceContainerLowest = if (amoled) Color.Black else mix(Color(0xFF0B0B0D), base, 0.10f),
        surfaceContainerLow = if (amoled) Color(0xFF050505) else mix(Color(0xFF111113), base, 0.12f),
        surfaceContainer = if (amoled) Color(0xFF0A0A0A) else mix(Color(0xFF141418), base, 0.13f),
        surfaceContainerHigh = if (amoled) Color(0xFF101012) else mix(Color(0xFF1B1B20), base, 0.14f),
        surfaceContainerHighest = if (amoled) Color(0xFF161618) else mix(Color(0xFF232329), base, 0.15f)
    )
}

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

    val scheme = if (isDark) {
        buildDarkScheme(
            seed = seedColorFor(colorStyle),
            monochrome = colorStyle == ColorStyle.MONOCHROME,
            amoled = isAmoled
        )
    } else {
        buildLightScheme(
            seed = seedColorFor(colorStyle),
            monochrome = colorStyle == ColorStyle.MONOCHROME
        )
    }

    CompositionLocalProvider(LocalIsDuoMode provides false) {
        MaterialTheme(
            colorScheme = scheme,
            shapes = ExpressiveShapes,
            typography = Typography,
            content = content
        )
    }
}
