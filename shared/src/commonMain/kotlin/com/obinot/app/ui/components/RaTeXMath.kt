package com.obinot.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * LaTeX math rendering hook.
 *
 * Android uses the native `io.github.erweixin:ratex-android` views (see
 * RaTeXMath.android.kt). iOS renders a placeholder for now; block math will
 * use WKWebView + local KaTeX and inline math styled text in 5c-4.
 */
@Composable
expect fun RaTeXBlockMath(
    latex: String,
    textColor: Color,
    fontSizeDp: Float,
    onCopy: (String) -> Unit = {},
    modifier: Modifier = Modifier
)

@Composable
expect fun RaTeXInlineMath(
    latex: String,
    textColor: Color,
    fontSizeDp: Float,
    modifier: Modifier = Modifier
)
