package com.obinot.app.data

import platform.Foundation.NSDate

internal actual fun platformNowMillis(): Long =
    (NSDate().timeIntervalSince1970 * 1000.0).toLong()
