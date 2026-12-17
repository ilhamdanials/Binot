package com.obinot.app.ui.theme

actual fun availableColorStyles(): List<ColorStyle> = ColorStyle.entries

actual fun colorStyleLabel(style: ColorStyle): String = style.label
