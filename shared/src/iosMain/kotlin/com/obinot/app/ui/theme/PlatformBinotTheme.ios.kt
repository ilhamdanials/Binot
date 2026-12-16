package com.obinot.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
actual fun PlatformBinotTheme(
    themeMode: Int,
    colorStyle: ColorStyle,
    content: @Composable () -> Unit
) {
    MaterialTheme(typography = Typography, content = content)
}
