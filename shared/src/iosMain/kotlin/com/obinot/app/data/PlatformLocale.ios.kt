package com.obinot.app.data

import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.languageCode

internal actual fun platformDefaultLanguage(): String =
    NSLocale.currentLocale.languageCode ?: "en"
