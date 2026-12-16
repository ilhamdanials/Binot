package com.obinot.app.data

import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970

internal actual fun platformNowMillis(): Long =
    (NSDate().timeIntervalSince1970 * 1000.0).toLong()
