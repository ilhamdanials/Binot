package com.obinot.app.data

import platform.Foundation.NSLocale

internal actual fun platformDefaultLanguage(): String =
    NSLocale.currentLocale.languageCode ?: "en"
