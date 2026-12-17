package com.obinot.app.platform

import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import com.obinot.app.utils.PlatformAudioCompressor
import com.obinot.app.utils.RecordingService
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

actual typealias PlatformContext = Context
actual typealias PlatformUri = Uri

actual fun startRecordingService(context: PlatformContext) = RecordingService.start(context)

actual fun stopRecordingService(context: PlatformContext) = RecordingService.stop(context)

actual suspend fun audioDurationMs(path: String): Long = withContext(Dispatchers.IO) {
    try {
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(path)
        val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
        retriever.release()
        durationStr?.toLongOrNull() ?: 0L
    } catch (e: Exception) {
        0L
    }
}

actual fun audioRecordsDirPath(context: PlatformContext): String =
    File(context.filesDir, "audio_records").apply { mkdirs() }.absolutePath

actual suspend fun compressAudio(
    inputPath: String,
    outputPath: String,
    targetBitrate: Int,
    onProgress: (percent: Int) -> Unit
): CompressedAudio? = withContext(Dispatchers.IO) {
    val result = PlatformAudioCompressor.compress(
        File(inputPath),
        File(outputPath),
        targetBitrate,
        onProgress
    )
    if (result is PlatformAudioCompressor.Result.Success) {
        CompressedAudio(
            outputPath = result.outputFile.absolutePath,
            originalSize = result.originalSize,
            newSize = result.newSize
        )
    } else {
        null
    }
}

actual fun createAudioPlayer(path: String, onCompletion: () -> Unit): AudioPlayerHandle {
    val player = MediaPlayer().apply {
        setDataSource(path)
        prepare()
        setOnCompletionListener { onCompletion() }
    }
    return object : AudioPlayerHandle {
        override val isPlaying: Boolean get() = player.isPlaying
        override val durationMs: Int get() = player.duration
        override val positionMs: Int get() = player.currentPosition
        override fun play() { player.start() }
        override fun pause() { player.pause() }
        override fun seekTo(positionMs: Int) { player.seekTo(positionMs) }
        override fun release() { player.release() }
    }
}

actual fun platformIsEmulator(): Boolean =
    Build.FINGERPRINT.contains("generic") || Build.MODEL.contains("Emulator")
