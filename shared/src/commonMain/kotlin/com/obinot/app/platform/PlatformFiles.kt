package com.obinot.app.platform

import okio.FileSystem
import okio.Path.Companion.toPath

/** True when the local file at [path] exists (okio FileSystem, works on every target). */
fun localFileExists(path: String): Boolean =
    runCatching { FileSystem.SYSTEM.exists(path.toPath()) }.getOrDefault(false)

/** Size in bytes of the local file at [path], or 0 when missing/unreadable. */
fun localFileSize(path: String): Long =
    runCatching { FileSystem.SYSTEM.metadataOrNull(path.toPath())?.size ?: 0L }.getOrDefault(0L)

/** Deletes the local file at [path], ignoring errors (missing file included). */
fun deleteLocalFile(path: String) {
    runCatching { FileSystem.SYSTEM.delete(path.toPath(), mustExist = false) }
}
