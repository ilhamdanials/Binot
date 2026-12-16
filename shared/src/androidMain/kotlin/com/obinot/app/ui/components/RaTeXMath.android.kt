package com.obinot.app.ui.components

import android.view.ViewGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.viewinterop.AndroidView
import io.ratex.RaTeXView

@Composable
actual fun RaTeXBlockMath(
    latex: String,
    textColor: Color,
    fontSizeDp: Float,
    onCopy: (String) -> Unit,
    modifier: Modifier
) {
    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(latex) {
                detectTapGestures(onLongPress = { onCopy(latex) })
            },
        factory = { ctx ->
            RaTeXView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                displayMode = true
                fontSize = fontSizeDp
                this.latex = latex
                color = textColor.toArgb()
            }
        },
        update = { view ->
            view.fontSize = fontSizeDp
            view.latex = latex
            view.color = textColor.toArgb()
        }
    )
}

/**
 * Inline math with auto-sizing and vertical centering (same logic as the old
 * private RaTeXInlineView in MarkdownText: the AndroidView is always created,
 * first measured with wrapContentSize, then pinned to that size).
 */
@Composable
actual fun RaTeXInlineMath(
    latex: String,
    textColor: Color,
    fontSizeDp: Float,
    modifier: Modifier
) {
    var measuredSize by remember(latex) { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val sizeModifier = if (measuredSize == IntSize.Zero) {
            Modifier
        } else {
            Modifier.size(
                width = with(density) { measuredSize.width.toDp() },
                height = with(density) { measuredSize.height.toDp() }
            )
        }

        AndroidView(
            modifier = sizeModifier.onGloballyPositioned { coords ->
                val size = coords.size
                if (size.width > 0 && size.height > 0 && size != measuredSize) {
                    measuredSize = size
                }
            },
            factory = { ctx ->
                RaTeXView(ctx).apply {
                    displayMode = false
                    fontSize = fontSizeDp
                    this.latex = latex
                    color = textColor.toArgb()
                }
            },
            update = { view ->
                view.latex = latex
                view.color = textColor.toArgb()
            }
        )
    }
}
