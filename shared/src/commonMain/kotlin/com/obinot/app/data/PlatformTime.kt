package com.obinot.app.data

/**
 * Wall-clock time in milliseconds. Replaces `System.currentTimeMillis()` in
 * commonMain code (entities/repositories that moved from androidMain).
 */
internal expect fun platformNowMillis(): Long

/**
 * Formats epoch [millis] with a Java-style pattern (e.g. "dd MMM, HH:mm") using
 * the device locale and timezone. Android: SimpleDateFormat; iOS: NSDateFormatter.
 */
expect fun formatMillis(millis: Long, pattern: String): String

private val ISO_UTC_REGEX =
    Regex("""^(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2}):(\d{2})(?:\.(\d+))?(?:Z|[+-]00:?00)?$""")

/**
 * Parses an ISO-8601 UTC timestamp ("2024-05-01T12:34:56Z") into epoch millis.
 * Pure Kotlin so parsing behaves identically on Android and iOS.
 */
fun parseIsoUtcMillis(iso: String): Long? {
    val groups = ISO_UTC_REGEX.matchEntire(iso.trim())?.groupValues ?: return null
    val year = groups[1].toIntOrNull() ?: return null
    val month = groups[2].toIntOrNull() ?: return null
    val day = groups[3].toIntOrNull() ?: return null
    val hour = groups[4].toIntOrNull() ?: return null
    val minute = groups[5].toIntOrNull() ?: return null
    val second = groups[6].toIntOrNull() ?: return null
    val millis = groups[7].takeIf { it.isNotEmpty() }?.let { (it + "000").take(3).toLongOrNull() } ?: 0L
    if (month !in 1..12 || day !in 1..31 || hour !in 0..23 || minute !in 0..59 || second !in 0..60) return null
    val days = daysFromCivil(year, month, day)
    return ((days * 86400L) + hour * 3600L + minute * 60L + second) * 1000L + millis
}

/** Calendar date parts in the device's local timezone (month is 1..12). */
data class DateParts(val year: Int, val month: Int, val day: Int)

/** Current local date (used by seasonal greetings etc.). */
expect fun platformCurrentDateParts(): DateParts

/** Days since 1970-01-01 (Howard Hinnant's civil-from-days inverse). */
private fun daysFromCivil(year: Int, month: Int, day: Int): Long {
    val y = if (month <= 2) year - 1L else year.toLong()
    val era = (if (y >= 0) y else y - 399) / 400
    val yoe = y - era * 400
    val mp = (month + 9) % 12
    val doy = (153 * mp + 2) / 5 + day - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146097 + doe - 719468
}
