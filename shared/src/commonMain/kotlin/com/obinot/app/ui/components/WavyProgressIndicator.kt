package com.obinot.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * Audio playback progress bar. Android keeps the Material 3 Expressive wavy
 * indicator (LinearWavyProgressIndicator); iOS uses a standard linear bar
 * because Compose Multiplatform's material3 has no expressive APIs.
 */
@Composable
expect fun WavyLinearProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    trackColor: Color = Color.Unspecified
)
