package com.obinot.app.data

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.timeIntervalSince1970

internal actual fun platformNowMillis(): Long =
    (NSDate().timeIntervalSince1970 * 1000.0).toLong()

actual fun formatMillis(millis: Long, pattern: String): String {
    val formatter = NSDateFormatter()
    formatter.dateFormat = pattern
    formatter.locale = NSLocale.currentLocale
    // NSDate's reference date is 2001-01-01 (978307200 s after the Unix epoch);
    // Kotlin/Native exposes timeIntervalSinceReferenceDate, not ...Since1970.
    return formatter.stringFromDate(NSDate(timeIntervalSinceReferenceDate = millis / 1000.0 - 978307200.0))
}

actual fun platformCurrentDateParts(): DateParts {
    val formatter = NSDateFormatter()
    formatter.dateFormat = "yyyy-MM-dd"
    val parts = formatter.stringFromDate(NSDate()).split("-")
    return DateParts(
        year = parts.getOrNull(0)?.toIntOrNull() ?: 1970,
        month = parts.getOrNull(1)?.toIntOrNull() ?: 1,
        day = parts.getOrNull(2)?.toIntOrNull() ?: 1
    )
}
