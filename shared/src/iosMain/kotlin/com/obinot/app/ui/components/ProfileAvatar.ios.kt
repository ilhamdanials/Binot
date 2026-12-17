@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.obinot.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.obinot.app.platform.ioDispatcher
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath
import org.jetbrains.skia.Image

@Composable
actual fun rememberProfileImageBitmap(imagePath: String?): ImageBitmap? {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = imagePath) {
        value = withContext(ioDispatcher) {
            if (imagePath.isNullOrBlank()) {
                null
            } else {
                try {
                    val bytes = FileSystem.SYSTEM.read(imagePath.toPath()) { readByteArray() }
                    if (bytes.isEmpty()) null else Image.makeFromEncoded(bytes).toComposeImageBitmap()
                } catch (_: Exception) {
                    null
                }
            }
        }
    }
    return bitmap
}
