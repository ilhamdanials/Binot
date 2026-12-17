package com.obinot.app.platform

import kotlinx.cinterop.ExperimentalForeignApi
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.buffer
import okio.use
import platform.Foundation.NSHomeDirectory
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * iOS PlatformUri: wraps a local filesystem path. Pickers copy the picked
 * (security-scoped) URL into the app sandbox first, so every URI exchanged
 * with shared code is a plain file path.
 *
 * [afterWrite] is used by the export launchers: after shared code writes to the
 * staging file, the callback presents the system "Save to Files" picker.
 */
internal class IosPlatformUri(val path: String) : PlatformUri() {
    var afterWrite: ((String) -> Unit)? = null

    override fun toString(): String = path
}

/** Singleton platform context for the iOS actuals (replaces Android's Activity Context). */
internal object IosPlatformContext : PlatformContext()

/** Top-most presented view controller, used to present system pickers/share sheets. */
internal fun iosTopViewController(): UIViewController? {
    val app = UIApplication.sharedApplication
    var vc: UIViewController? = app.keyWindow?.rootViewController
    while (vc?.presentedViewController != null) {
        vc = vc.presentedViewController
    }
    return vc
}

internal fun iosHome(): String = NSHomeDirectory()

internal fun iosDocumentsDir(): String = iosHome() + "/Documents"

internal fun iosCachesDir(): String = iosHome() + "/Library/Caches"

internal fun iosFileSize(path: String): Long =
    try {
        FileSystem.SYSTEM.metadataOrNull(path.toPath())?.size ?: 0L
    } catch (_: Exception) {
        0L
    }

internal fun iosCopyFile(sourcePath: String, targetPath: String): Boolean =
    try {
        val fs = FileSystem.SYSTEM
        val target = targetPath.toPath()
        target.parent?.let { fs.createDirectories(it) }
        fs.source(sourcePath.toPath()).buffer().use { src ->
            fs.sink(target).buffer().use { dst -> dst.writeAll(src) }
        }
        true
    } catch (_: Exception) {
        false
    }

internal fun iosWriteText(path: String, content: String): Boolean =
    try {
        val fs = FileSystem.SYSTEM
        val target = path.toPath()
        target.parent?.let { fs.createDirectories(it) }
        fs.sink(target).buffer().use { it.writeUtf8(content) }
        true
    } catch (_: Exception) {
        false
    }

internal fun iosWriteBytes(path: String, bytes: ByteArray): Boolean =
    try {
        val fs = FileSystem.SYSTEM
        val target = path.toPath()
        target.parent?.let { fs.createDirectories(it) }
        fs.sink(target).buffer().use { it.write(bytes, 0, bytes.size) }
        true
    } catch (_: Exception) {
        false
    }

internal fun iosDeleteFile(path: String?) {
    if (path.isNullOrBlank()) return
    try {
        FileSystem.SYSTEM.delete(path.toPath(), mustExist = false)
    } catch (_: Exception) {
        // ignore
    }
}

/** Runs [block] on the main run loop (UIKit presentation must happen there). */
@OptIn(ExperimentalForeignApi::class)
internal fun iosRunOnMain(block: () -> Unit) {
    dispatch_async(dispatch_get_main_queue()) { block() }
}
