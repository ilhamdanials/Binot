package com.obinot.app.ui.theme

import androidx.compose.runtime.Composable

/**
 * App theme hook. Android delegates to MaterialKolor + Material 3 Expressive
 * (`Theme.kt`, Android-only); iOS uses `PlatformBinotTheme.ios.kt`, a
 * Material 3 mirror with the same Duo Mode palettes and Expressive shapes.
 */
@Composable
expect fun PlatformBinotTheme(
    themeMode: Int,
    colorStyle: ColorStyle,
    content: @Composable () -> Unit
)
