package com.obinot.app.data.providers

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import platform.Foundation.NSDate
import platform.Foundation.NSRecursiveLock
import platform.Foundation.timeIntervalSince1970

internal actual fun platformHttpClientEngine(): HttpClientEngine = Darwin.create()

internal actual fun providerNowMillis(): Long =
    (NSDate().timeIntervalSince1970 * 1000.0).toLong()

internal actual class PlatformLock actual constructor() {
    // NSRecursiveLock matches the reentrant semantics of the Android ReentrantLock.
    private val lock = NSRecursiveLock()

    actual fun lock() {
        lock.lock()
    }

    actual fun unlock() {
        lock.unlock()
    }
}

internal actual fun providerLogDebug(tag: String, message: String) {
    println("D/$tag: $message")
}

internal actual fun providerLogWarn(tag: String, message: String, throwable: Throwable?) {
    println("W/$tag: $message" + (throwable?.let { " ($it)" } ?: ""))
}
