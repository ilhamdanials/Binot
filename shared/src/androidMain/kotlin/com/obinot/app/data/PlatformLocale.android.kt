package com.obinot.app.data

import java.util.Locale

internal actual fun platformDefaultLanguage(): String = Locale.getDefault().language

actual fun platformDisplayLanguage(): String = Locale.getDefault().displayLanguage
