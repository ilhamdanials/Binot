package com.obinot.app.ui.theme

import androidx.compose.runtime.Composable

/**
 * App theme hook. Android delegates to the full [BinotTheme] (MaterialKolor +
 * Material3 Expressive, which is Android-only); iOS uses a Material3 default
 * theme for now (the iOS UI is SwiftUI-native).
 */
@Composable
expect fun PlatformBinotTheme(
    themeMode: Int,
    colorStyle: ColorStyle,
    content: @Composable () -> Unit
)
