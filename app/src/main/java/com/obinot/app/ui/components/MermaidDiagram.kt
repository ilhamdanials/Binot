package com.obinot.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.obinot.app.R
import com.obinot.app.ui.theme.LocalIsDuoMode
import com.obinot.core.DiagramColors
import com.obinot.core.DiagramRenderer
import com.obinot.core.DiagramResult
import java.util.Locale

/**
 * Native Mermaid diagram: Rust (`mermaid-svg` via UniFFI) renders the SVG,
 * Coil draws it, and a fullscreen viewer supports pinch-zoom + pan.
 * Replaces the old WebView-based renderer.
 */
@Composable
fun MermaidDiagram(
    mermaidContent: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val isDuoMode = LocalIsDuoMode.current

    val colors = remember(scheme, isDuoMode) {
        DiagramColors(
            background = scheme.background.toHexString(),
            surface = scheme.surfaceVariant.toHexString(),
            text = scheme.onSurface.toHexString(),
            mutedText = scheme.onSurfaceVariant.toHexString(),
            border = scheme.outlineVariant.toHexString(),
            accent = (if (isDuoMode) scheme.secondary else scheme.primary).toHexString(),
            fontFamily = "sans-serif",
            fontSize = 14.0,
            dark = scheme.background.luminance() < 0.5f
        )
    }

    var result by remember(mermaidContent, colors) { mutableStateOf<DiagramResult?>(null) }
    LaunchedEffect(mermaidContent, colors) {
        result = DiagramRenderer.render(mermaidContent, colors)
    }
    var expanded by remember { mutableStateOf(false) }

    when (val current = result) {
        null -> ShimmerBox(
            modifier = modifier
                .fillMaxWidth()
                .height(180.dp)
        )
        is DiagramResult.Failure -> DiagramErrorCard(current.message, modifier)
        is DiagramResult.Success -> {
            val svgBytes = remember(current.svg) { current.svg.toByteArray() }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = scheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        scheme.outlineVariant.copy(alpha = 0.5f),
                        RoundedCornerShape(16.dp)
                    )
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(svgBytes).build(),
                        contentDescription = "Mermaid diagram",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 320.dp)
                            .padding(12.dp)
                    )
                    IconButton(
                        onClick = { expanded = true },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Fullscreen,
                            contentDescription = stringResource(R.string.diagram_expand),
                            tint = scheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (expanded) {
                DiagramFullscreenDialog(
                    svgBytes = svgBytes,
                    onDismiss = { expanded = false }
                )
            }
        }
    }
}

@Composable
private fun DiagramFullscreenDialog(
    svgBytes: ByteArray,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = {
                        scale = 1f
                        offset = Offset.Zero
                    })
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val newScale = (scale * zoom).coerceIn(1f, 8f)
                        scale = newScale
                        offset = if (newScale <= 1f) Offset.Zero else offset + pan
                    }
                }
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(svgBytes).build(),
                contentDescription = stringResource(R.string.diagram_expand),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = stringResource(R.string.diagram_close),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
private fun DiagramErrorCard(message: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp)
        )
    }
}

private fun Color.toHexString(): String =
    String.format(Locale.US, "#%06X", 0xFFFFFF and toArgb())

