package com.obinot.app.ui.theme

actual fun availableColorStyles(): List<ColorStyle> = listOf(ColorStyle.DUO_MODE, ColorStyle.TONAL_SPOT)

actual fun colorStyleLabel(style: ColorStyle): String = when (style) {
    ColorStyle.DUO_MODE -> "Duo Mode"
    else -> "Material"
}
