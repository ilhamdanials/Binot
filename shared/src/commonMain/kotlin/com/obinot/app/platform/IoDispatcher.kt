package com.obinot.app.platform

import kotlinx.coroutines.CoroutineDispatcher

/**
 * IO-style dispatcher for blocking work (Room, DataStore, file IO).
 *
 * `Dispatchers.IO` is JVM-only: Kotlin/Native keeps it `internal`, so common
 * code cannot reference it. Each target provides its own actual: Android uses
 * `Dispatchers.IO`, iOS uses the multi-threaded `Dispatchers.Default` pool.
 */
expect val ioDispatcher: CoroutineDispatcher
