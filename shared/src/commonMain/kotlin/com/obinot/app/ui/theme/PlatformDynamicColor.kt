package com.obinot.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

/**
 * Platform wallpaper-based color scheme.
 * Android returns the dynamic light scheme on API 31+ (null otherwise);
 * iOS has no equivalent here, so it returns null.
 */
@Composable
expect fun platformDynamicColorScheme(): ColorScheme?
