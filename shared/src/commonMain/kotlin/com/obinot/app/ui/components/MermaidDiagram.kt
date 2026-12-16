package com.obinot.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import com.obinot.app.ui.theme.LocalIsDuoMode
import com.obinot.app.resources.Res
import org.jetbrains.compose.resources.stringResource
import com.obinot.core.DiagramColors
import com.obinot.core.DiagramRenderer
import com.obinot.core.DiagramResult

/** Altura fija de la vista previa: evita saltos de layout mientras Coil decodifica. */
private val DIAGRAM_PREVIEW_HEIGHT = 220.dp

// Coil 3's SvgDecoder accepts a ByteArray model directly (works cross-platform,
// unlike the old JVM-only ByteBuffer and unlike ByteString which isn't mapped).
private fun svgByteBuffer(svg: String): ByteArray = svg.toByteArray(Charsets.UTF_8)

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
    if (mermaidContent.isBlank()) return
    val context = LocalPlatformContext.current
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
                .height(DIAGRAM_PREVIEW_HEIGHT)
        )
        is DiagramResult.Failure -> DiagramErrorCard(current.message, modifier)
        is DiagramResult.Success -> {
            val svgBuffer = remember(current.svg) { svgByteBuffer(current.svg) }
            val request = remember(svgBuffer, context) {
                ImageRequest.Builder(context).data(svgBuffer).build()
            }
            val painter = rememberAsyncImagePainter(model = request)
            // Coil 3: AsyncImagePainter.state is a StateFlow<State>.
            val painterState by painter.state.collectAsState()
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(DIAGRAM_PREVIEW_HEIGHT)
                ) {
                    Image(
                        painter = painter,
                        contentDescription = "Mermaid diagram",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    )
                    when (painterState) {
                        is AsyncImagePainter.State.Success -> Unit
                        is AsyncImagePainter.State.Error -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(Res.string.diagram_render_error),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
                        else -> ShimmerBox(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp)
                        )
                    }
                    IconButton(
                        onClick = { expanded = true },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Fullscreen,
                            contentDescription = stringResource(Res.string.diagram_expand),
                            tint = scheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (expanded) {
                DiagramFullscreenDialog(
                    svg = current.svg,
                    onDismiss = { expanded = false }
                )
            }
        }
    }
}

@Composable
private fun DiagramFullscreenDialog(
    svg: String,
    onDismiss: () -> Unit
) {
    val context = LocalPlatformContext.current
    val svgBuffer = remember(svg) { svgByteBuffer(svg) }
    val request = remember(svgBuffer, context) {
        ImageRequest.Builder(context).data(svgBuffer).build()
    }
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
                model = request,
                contentDescription = stringResource(Res.string.diagram_expand),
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
                    contentDescription = stringResource(Res.string.diagram_close),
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

private fun Color.toHexString(): String {
    val rgb = 0xFFFFFF and toArgb()
    return "#" + rgb.toString(16).uppercase().padStart(6, '0')
}

