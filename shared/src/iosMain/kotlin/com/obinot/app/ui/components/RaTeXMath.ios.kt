package com.obinot.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Placeholder math renderer for iOS. 5c-4: block math via WKWebView + local
// KaTeX; inline math as styled text. Until then the LaTeX source is shown.
@Composable
actual fun RaTeXBlockMath(
    latex: String,
    textColor: Color,
    fontSizeDp: Float,
    onCopy: (String) -> Unit,
    modifier: Modifier
) {
    Box(modifier = modifier.padding(8.dp), contentAlignment = Alignment.Center) {
        Text(
            text = latex,
            color = textColor,
            fontSize = (fontSizeDp * 0.75f).sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
actual fun RaTeXInlineMath(
    latex: String,
    textColor: Color,
    fontSizeDp: Float,
    modifier: Modifier
) {
    Text(
        text = latex,
        color = textColor,
        fontSize = (fontSizeDp * 0.75f).sp,
        modifier = modifier
    )
}
