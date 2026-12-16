package com.obinot.app.data.providers

import io.ktor.client.engine.HttpClientEngine

/** Platform HTTP engine (OkHttp on Android, Darwin on iOS). */
internal expect fun platformHttpClientEngine(): HttpClientEngine

/** Wall-clock time in milliseconds. */
internal expect fun providerNowMillis(): Long

/** Minimal reentrant lock so the router's shared state is thread-safe on every target. */
internal expect class PlatformLock() {
    fun lock()
    fun unlock()
}

internal inline fun <T> PlatformLock.synchronized(block: () -> T): T {
    lock()
    try {
        return block()
    } finally {
        unlock()
    }
}

internal expect fun providerLogDebug(tag: String, message: String)

internal expect fun providerLogWarn(tag: String, message: String, throwable: Throwable? = null)
