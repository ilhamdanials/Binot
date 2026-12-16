package com.obinot.app.data

import java.util.Locale

internal actual fun platformDefaultLanguage(): String = Locale.getDefault().language
