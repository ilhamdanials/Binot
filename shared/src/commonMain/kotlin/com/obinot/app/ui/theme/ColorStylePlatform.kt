package com.obinot.app.ui.theme

/** Color styles offered by the current platform (Android: all 8, iOS: Duo + Material). */
expect fun availableColorStyles(): List<ColorStyle>

/** Display name of a color style (iOS relabels Tonal Spot as "Material"). */
expect fun colorStyleLabel(style: ColorStyle): String
