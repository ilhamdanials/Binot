package com.obinot.app.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal actual fun platformNowMillis(): Long = System.currentTimeMillis()

actual fun formatMillis(millis: Long, pattern: String): String =
    SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))

actual fun platformCurrentDateParts(): DateParts {
    val cal = java.util.Calendar.getInstance()
    return DateParts(
        year = cal.get(java.util.Calendar.YEAR),
        month = cal.get(java.util.Calendar.MONTH) + 1,
        day = cal.get(java.util.Calendar.DAY_OF_MONTH)
    )
}
