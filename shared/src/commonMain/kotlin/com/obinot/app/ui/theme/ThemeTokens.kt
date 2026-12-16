package com.obinot.app.ui.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Color styles available. Each one generates a palette from the same seed.
 * (Moved here from Theme.kt so shared Compose screens and settings can use it.)
 */
enum class ColorStyle(val label: String) {
    TONAL_SPOT("Tonal Spot"),
    VIBRANT("Vibrant"),
    EXPRESSIVE("Expressive"),
    FRUIT_SALAD("Fruit Salad"),
    NEUTRAL("Neutral"),
    FIDELITY("Fidelity"),
    MONOCHROME("Monochrome"),
    DUO_MODE("Duo Mode")
}

/** true cuando la composición actual usa Duo Mode (para preservar colores de labels, acentos, etc.). */
val LocalIsDuoMode = compositionLocalOf { false }

/**
 * Parses "#RRGGBB", "RRGGBB" or "#AARRGGBB" into a Compose Color.
 * Replaces android.graphics.Color.parseColor so label colors resolve on every platform.
 */
fun parseHexColor(hex: String): Color? {
    val cleaned = hex.trim().removePrefix("#")
    val value = when (cleaned.length) {
        6 -> cleaned.toLongOrNull(16)?.let { 0xFF000000L or it }
        8 -> cleaned.toLongOrNull(16)
        else -> null
    } ?: return null
    return Color(value)
}
