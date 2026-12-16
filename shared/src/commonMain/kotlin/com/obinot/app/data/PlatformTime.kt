package com.obinot.app.data

/**
 * Wall-clock time in milliseconds. Replaces `System.currentTimeMillis()` in
 * commonMain code (entities/repositories that moved from androidMain).
 */
internal expect fun platformNowMillis(): Long
