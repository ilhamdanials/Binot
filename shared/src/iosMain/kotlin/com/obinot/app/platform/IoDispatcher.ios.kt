package com.obinot.app.platform

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

// Kotlin/Native has no public Dispatchers.IO; Default is a multi-threaded
// background pool and is the recommended substitute for blocking IO there.
actual val ioDispatcher: CoroutineDispatcher = Dispatchers.Default
