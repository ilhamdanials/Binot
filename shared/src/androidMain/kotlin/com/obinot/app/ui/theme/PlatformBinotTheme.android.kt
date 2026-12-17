package com.obinot.app.ui.theme

import androidx.compose.runtime.Composable

@Composable
actual fun PlatformBinotTheme(
    themeMode: Int,
    colorStyle: ColorStyle,
    content: @Composable () -> Unit
) {
    BinotTheme(themeMode = themeMode, colorStyle = colorStyle, content = content)
}
