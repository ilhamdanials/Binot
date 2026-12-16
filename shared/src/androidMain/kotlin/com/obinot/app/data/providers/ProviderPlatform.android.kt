package com.obinot.app.data.providers

import android.util.Log
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import java.util.concurrent.locks.ReentrantLock

internal actual fun platformHttpClientEngine(): HttpClientEngine = OkHttp.create()

internal actual fun providerNowMillis(): Long = System.currentTimeMillis()

internal actual class PlatformLock actual constructor() {
    private val delegate = ReentrantLock()
    actual fun lock() {
        delegate.lock()
    }

    actual fun unlock() {
        delegate.unlock()
    }
}

internal actual fun providerLogDebug(tag: String, message: String) {
    Log.d(tag, message)
}

internal actual fun providerLogWarn(tag: String, message: String, throwable: Throwable?) {
    if (throwable == null) Log.w(tag, message) else Log.w(tag, message, throwable)
}
