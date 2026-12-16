package com.obinot.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/**
 * "Frosted blur" en vivo construido sobre Haze (https://github.com/chrisbanes/haze).
 *
 * Antes había una implementación propia con GraphicsLayer + BlurEffect; Haze
 * hace lo mismo (y funciona también en iOS/desktop), así que estos nombres se
 * conservan solo como fachada estable para las pantallas existentes. Cuando
 * las pantallas migren a `commonMain` podrán usar Haze directamente.
 *
 * En Android el blur real requiere API 31+; por debajo (o con el toggle
 * apagado) se usa un fallback sin blur (tinte casi opaco).
 */
val LocalBlurEnabled = compositionLocalOf { true }

// Haze draws a translucent scrim fallback on Android < 12, so no SDK check is needed here.
val isLiveBlurSupported: Boolean get() = true

/** Estado Haze del contenido que queda detrás de las superficies esmeriladas. */
typealias FrostedBackdrop = HazeState

@Composable
fun rememberFrostedBackdrop(): FrostedBackdrop = rememberHazeState()

/** Marca el contenido que se verá borroso detrás de las superficies esmeriladas. */
fun Modifier.frostedSource(backdrop: FrostedBackdrop): Modifier = this.hazeSource(backdrop)

/**
 * Superficie de vidrio esmerilado. [tint] debería ser un color de superficie
 * con alpha (~0.55–0.7). Si [enabled] es false o el SO no soporta blur, cae a
 * [fallbackColor] sin ningún costo extra.
 */
@Composable
fun Modifier.frostedSurface(
    backdrop: FrostedBackdrop,
    shape: Shape,
    tint: Color,
    fallbackColor: Color,
    radius: Dp = 24.dp,
    enabled: Boolean = LocalBlurEnabled.current
): Modifier {
    if (!enabled) return this.clip(shape).background(fallbackColor)
    if (!isLiveBlurSupported) return this.clip(shape).background(fallbackColor.copy(alpha = 0.94f))

    // Haze 2.x API: hazeBlur(input = HazeInput.Sources(state), style = HazeBlurStyle { ... })
    // (hazeEffect/HazeStyle/HazeTint were removed in Haze 2.0).
    return this
        .clip(shape)
        .hazeBlur(
            input = HazeInput.Sources(backdrop),
            style = HazeBlurStyle {
                backgroundColor(fallbackColor)
                colorEffects(listOf(HazeColorEffect.tint(tint)))
                blurRadius(radius)
                noiseFactor(0f)
            }
        )
}

// ───────────────────────── Backdrop global + utilidades ─────────────────────────

/** Backdrop de la app (contenido de la NavHost). null si el blur no está disponible. */
val LocalFrostedBackdrop = compositionLocalOf<FrostedBackdrop?> { null }

/**
 * Alto de la barra inferior flotante que tapa el contenido (0.dp si no hay
 * barra o el blur está apagado). Las pantallas lo suman a su padding inferior
 * para que nada quede debajo de la barra y los botones flotantes queden encima.
 */
val LocalBottomBarInset = compositionLocalOf { 0.dp }

/**
 * ModalBottomSheet esmerilado: usa el backdrop de la app con blur en vivo.
 * Sin blur (apagado o API < 31) es idéntico a un ModalBottomSheet normal.
 */
@Composable
@ExperimentalMaterial3Api
fun FrostedModalBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    sheetGesturesEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val backdrop = LocalFrostedBackdrop.current
    val frosted = LocalBlurEnabled.current && isLiveBlurSupported && backdrop != null
    if (!frosted) {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            sheetState = sheetState,
            sheetGesturesEnabled = sheetGesturesEnabled,
            containerColor = containerColor,
            dragHandle = null
        ) {
            Column {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) { BottomSheetDefaults.DragHandle() }
                content()
            }
        }
        return
    }
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        sheetGesturesEnabled = sheetGesturesEnabled,
        containerColor = Color.Transparent,
        shape = shape,
        dragHandle = null,
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .frostedSurface(
                    backdrop = backdrop!!,
                    shape = shape,
                    tint = containerColor.copy(alpha = 0.72f),
                    fallbackColor = containerColor,
                    radius = 28.dp
                )
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) { BottomSheetDefaults.DragHandle() }
            content()
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}
