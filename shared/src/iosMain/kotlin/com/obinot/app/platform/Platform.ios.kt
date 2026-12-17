@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.obinot.app.platform

import com.obinot.app.data.NoteEntity
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import okio.FileSystem
import okio.Path.Companion.toPath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.AVFAudio.AVAudioFile
import platform.AVFAudio.AVAudioPCMBuffer
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioPlayerDelegateProtocol
import platform.AVFAudio.AVEncoderBitRateKey
import platform.AVFAudio.AVFormatIDKey
import platform.AVFAudio.AVNumberOfChannelsKey
import platform.AVFAudio.AVSampleRateKey
import platform.CoreAudioTypes.kAudioFormatMPEG4AAC
import platform.AVFoundation.AVAssetExportPresetAppleM4A
import platform.AVFoundation.AVAssetExportSession
import platform.AVFoundation.AVAssetExportSessionStatusCompleted
import platform.AVFoundation.AVFileTypeAppleM4A
import platform.AVFoundation.AVURLAsset
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.darwin.NSObject

actual abstract class PlatformContext
actual abstract class PlatformUri {
    actual abstract override fun toString(): String
}

actual fun appStrings(context: PlatformContext): AppStrings = IosAppStrings

actual fun startRecordingService(context: PlatformContext) {}
actual fun stopRecordingService(context: PlatformContext) {}

actual suspend fun audioDurationMs(path: String): Long =
    try {
        val player = AVAudioPlayer(
            contentsOfURL = NSURL.fileURLWithPath(path),
            error = null
        )
        (player.duration * 1000.0).toLong()
    } catch (_: Exception) {
        0L
    }

actual fun audioRecordsDirPath(context: PlatformContext): String {
    val dir = iosDocumentsDir() + "/audio_records"
    try {
        FileSystem.SYSTEM.createDirectories(dir.toPath())
    } catch (_: Exception) {
        // ignore
    }
    return dir
}

actual suspend fun compressAudio(
    inputPath: String,
    outputPath: String,
    targetBitrate: Int,
    onProgress: (percent: Int) -> Unit
): CompressedAudio? = withContext(Dispatchers.Default) {
    try {
        onProgress(0)
        val originalSize = iosFileSize(inputPath)
        if (originalSize <= 0L) return@withContext null
        val outUrl = NSURL.fileURLWithPath(outputPath)
        val tempPath = outputPath.substringBeforeLast('.', outputPath) + "_tmp.m4a"
        val tempUrl = NSURL.fileURLWithPath(tempPath)
        try {
            NSFileManager.defaultManager.removeItemAtURL(tempUrl, error = null)
        } catch (_: Exception) {}
        try {
            NSFileManager.defaultManager.removeItemAtURL(outUrl, error = null)
        } catch (_: Exception) {}

        // 1) Preferred: re-encode with AVAudioFile honoring the target bitrate
        //    (AVAssetExportSession's AppleM4A preset ignores targetBitrate).
        val encoded = encodeWithBitrate(inputPath, tempPath, targetBitrate, onProgress)
        if (encoded && iosFileSize(tempPath) > 0L && iosCopyFile(tempPath, outputPath)) {
            iosDeleteFile(tempPath)
        } else {
            iosDeleteFile(tempPath)
            // 2) Fallback for unusual containers: AVAssetExportSession preset.
            exportAppleM4a(inputPath, tempPath, outputPath, onProgress)
        }

        val newSize = iosFileSize(outputPath)
        if (newSize in 1L until originalSize) {
            CompressedAudio(outputPath, originalSize, newSize)
        } else {
            iosDeleteFile(outputPath)
            null
        }
    } catch (_: Exception) {
        null
    }
}

private fun encodeWithBitrate(
    inputPath: String,
    outputPath: String,
    targetBitrate: Int,
    onProgress: (percent: Int) -> Unit
): Boolean {
    return try {
        val input = AVAudioFile(
            forReading = NSURL.fileURLWithPath(inputPath),
            error = null
        )
        val inFormat = input.processingFormat
        val settings: Map<Any?, Any?> = mapOf(
            AVFormatIDKey to kAudioFormatMPEG4AAC.toInt(),
            AVSampleRateKey to inFormat.sampleRate,
            AVNumberOfChannelsKey to inFormat.channelCount.toInt(),
            AVEncoderBitRateKey to targetBitrate
        )
        val output = AVAudioFile(
            forWriting = NSURL.fileURLWithPath(outputPath),
            settings = settings,
            commonFormat = inFormat.commonFormat,
            interleaved = inFormat.interleaved,
            error = null
        )
        val buffer = AVAudioPCMBuffer(
            pCMFormat = inFormat,
            frameCapacity = 8192u
        )
        val totalFrames = input.length
        while (true) {
            val readOk = input.readIntoBuffer(buffer, error = null)
            if (!readOk || buffer.frameLength == 0u) break
            val writeOk = output.writeFromBuffer(buffer, error = null)
            if (!writeOk) return false
            if (totalFrames > 0L) {
                val pct = ((input.framePosition * 100L) / totalFrames)
                    .toInt()
                    .coerceIn(0, 99)
                onProgress(pct)
            }
        }
        onProgress(100)
        true
    } catch (_: Exception) {
        false
    }
}

private suspend fun exportAppleM4a(
    inputPath: String,
    tempPath: String,
    outputPath: String,
    onProgress: (percent: Int) -> Unit
): Boolean {
    val tempUrl = NSURL.fileURLWithPath(tempPath)
    try {
        NSFileManager.defaultManager.removeItemAtURL(tempUrl, error = null)
    } catch (_: Exception) {}
    val asset = AVURLAsset(uRL = NSURL.fileURLWithPath(inputPath), options = null)
    val session = AVAssetExportSession(
        asset = asset,
        presetName = AVAssetExportPresetAppleM4A
    ) ?: return false
    session.outputURL = tempUrl
    session.outputFileType = AVFileTypeAppleM4A
    val ok = suspendCoroutine<Boolean> { cont ->
        session.exportAsynchronouslyWithCompletionHandler {
            onProgress(100)
            cont.resume(session.status == AVAssetExportSessionStatusCompleted)
        }
    }
    val copied = ok && iosFileSize(tempPath) > 0L && iosCopyFile(tempPath, outputPath)
    iosDeleteFile(tempPath)
    return copied
}

actual fun createAudioPlayer(path: String, onCompletion: () -> Unit): AudioPlayerHandle =
    IosAudioPlayer(path, onCompletion)

actual fun platformIsEmulator(): Boolean = false

private class IosAudioPlayerDelegate(
    private val onFinished: () -> Unit
) : NSObject(), AVAudioPlayerDelegateProtocol {
    override fun audioPlayerDidFinishPlaying(player: AVAudioPlayer, successfully: Boolean) {
        onFinished()
    }
}

private class IosAudioPlayer(
    path: String,
    private val onCompletion: () -> Unit
) : AudioPlayerHandle {
    private var playingState = false
    private val playerDelegate = IosAudioPlayerDelegate {
        playingState = false
        onCompletion()
    }
    private val player: AVAudioPlayer? =
        try {
            AVAudioPlayer(contentsOfURL = NSURL.fileURLWithPath(path), error = null).also {
                it.delegate = playerDelegate
                it.prepareToPlay()
            }
        } catch (_: Exception) {
            null
        }

    override val isPlaying: Boolean get() = playingState
    override val durationMs: Int get() = ((player?.duration ?: 0.0) * 1000.0).toInt()
    override val positionMs: Int get() = ((player?.currentTime ?: 0.0) * 1000.0).toInt()
    override fun play() {
        player?.play()
        playingState = true
    }
    override fun pause() {
        player?.pause()
        playingState = false
    }
    override fun seekTo(positionMs: Int) { player?.currentTime = positionMs / 1000.0 }
    override fun release() {
        player?.stop()
        player?.delegate = null
        playingState = false
    }
}

actual suspend fun copyUriToCacheFile(
    context: PlatformContext,
    uri: PlatformUri,
    fileName: String
): String {
    val source = (uri as? IosPlatformUri)?.path ?: throw IllegalArgumentException("Unsupported uri")
    val dest = iosCachesDir() + "/" + fileName
    if (!iosCopyFile(source, dest)) throw IllegalStateException("Could not copy picked file")
    return dest
}

actual suspend fun replaceAudioFile(
    context: PlatformContext,
    uri: PlatformUri,
    fileName: String,
    oldPath: String?
): String {
    val source = (uri as? IosPlatformUri)?.path ?: throw IllegalArgumentException("Unsupported uri")
    val dir = audioRecordsDirPath(context)
    val dest = "$dir/$fileName"
    if (!iosCopyFile(source, dest)) throw IllegalStateException("Could not copy selected file")
    oldPath?.let { if (it != dest) iosDeleteFile(it) }
    return dest
}

actual suspend fun saveAvatarFromUri(context: PlatformContext, uri: PlatformUri): String? {
    val source = (uri as? IosPlatformUri)?.path ?: return null
    val dest = iosDocumentsDir() + "/avatar.jpg"
    return if (iosCopyFile(source, dest) && iosFileSize(dest) > 0L) dest else null
}

actual suspend fun deleteAvatarFile(context: PlatformContext) {
    iosDeleteFile(iosDocumentsDir() + "/avatar.jpg")
}

actual suspend fun exportLocalFileToUri(
    context: PlatformContext,
    sourcePath: String,
    uri: PlatformUri
): Boolean {
    val iosUri = uri as? IosPlatformUri ?: return false
    val ok = iosCopyFile(sourcePath, iosUri.path)
    if (ok) iosUri.afterWrite?.invoke(iosUri.path)
    return ok
}

actual suspend fun exportNoteMarkdownToUri(
    context: PlatformContext,
    note: NoteEntity,
    outputUri: PlatformUri
): Boolean {
    val iosUri = outputUri as? IosPlatformUri ?: return false
    val dest = iosUri.path
    val cleanSummary = note.summary
        ?.replace(Regex("<!--BINOT_META:.*?-->"), "")
        ?.trimEnd()
    val body = when {
        !cleanSummary.isNullOrBlank() -> cleanSummary
        note.rawText.isNotBlank() -> note.rawText
        else -> ""
    }
    val title = note.title.ifBlank { "Untitled" }
    val content = "# $title\n\n$body\n"
    val written = iosWriteText(dest, content)
    if (written) iosUri.afterWrite?.invoke(dest)
    return written
}

actual fun requiredPermissionsAfterRestore(backgroundRecordingEnabled: Boolean): List<String> = emptyList()

actual suspend fun downloadApk(
    context: PlatformContext,
    url: String,
    version: String,
    onProgress: (percent: Int) -> Unit,
    onCompleted: (PlatformUri?) -> Unit,
    onFailed: () -> Unit
) {
    // iOS updates ship through the App Store / AltStore, never self-installed APKs.
    onFailed()
}

actual fun promptInstallApk(context: PlatformContext, uri: PlatformUri?): Boolean = false
 
