package com.obinot.app.data

import platform.Foundation.NSLocale
import platform.Foundation.currentLocale

internal actual fun platformDefaultLanguage(): String =
    NSLocale.currentLocale.languageCode ?: "en"
