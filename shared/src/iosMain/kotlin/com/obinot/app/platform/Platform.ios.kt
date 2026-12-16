package com.obinot.app.platform

import com.obinot.app.data.NoteEntity

/*
 * iOS stubs for the platform contract used by the ViewModels.
 * The iOS app is not functional yet (Android-only migration); these keep the
 * commonMain declarations satisfied so the shared module stays coherent.
 */

actual abstract class PlatformContext
actual abstract class PlatformUri {
    actual abstract override fun toString(): String
}

private object IosAppStrings : AppStrings {
    override fun get(key: String, vararg args: Any?): String = key
}

actual fun appStrings(context: PlatformContext): AppStrings = IosAppStrings

actual fun startRecordingService(context: PlatformContext) {}
actual fun stopRecordingService(context: PlatformContext) {}

actual suspend fun audioDurationMs(path: String): Long = 0L
actual fun audioRecordsDirPath(context: PlatformContext): String = ""
actual suspend fun compressAudio(
    inputPath: String,
    outputPath: String,
    targetBitrate: Int,
    onProgress: (percent: Int) -> Unit
): CompressedAudio? = null

actual fun createAudioPlayer(path: String, onCompletion: () -> Unit): AudioPlayerHandle =
    object : AudioPlayerHandle {
        override val isPlaying: Boolean = false
        override val durationMs: Int = 0
        override val positionMs: Int = 0
        override fun play() {}
        override fun pause() {}
        override fun seekTo(positionMs: Int) {}
        override fun release() {}
    }

actual suspend fun copyUriToCacheFile(
    context: PlatformContext,
    uri: PlatformUri,
    fileName: String
): String = throw UnsupportedOperationException("Not available on iOS yet")

actual suspend fun replaceAudioFile(
    context: PlatformContext,
    uri: PlatformUri,
    fileName: String,
    oldPath: String?
): String = throw UnsupportedOperationException("Not available on iOS yet")

actual suspend fun saveAvatarFromUri(context: PlatformContext, uri: PlatformUri): String? = null
actual suspend fun deleteAvatarFile(context: PlatformContext) {}
actual suspend fun exportLocalFileToUri(
    context: PlatformContext,
    sourcePath: String,
    uri: PlatformUri
): Boolean = false

actual suspend fun exportNoteMarkdownToUri(
    context: PlatformContext,
    note: NoteEntity,
    outputUri: PlatformUri
): Boolean = false

actual suspend fun exportNoteToBinotFile(
    context: PlatformContext,
    note: NoteEntity,
    colors: Map<String, String>
): BinotExportOutcome = BinotExportOutcome(null, false, false)

actual suspend fun writeBackupZip(
    context: PlatformContext,
    uri: PlatformUri,
    notes: List<NoteEntity>,
    labelsJson: String,
    settingsJson: String,
    formatVersion: Int
) {}

actual suspend fun writeLegacyBackupZip(
    context: PlatformContext,
    uri: PlatformUri,
    notes: List<NoteEntity>
) {}

actual suspend fun readBackupArchive(context: PlatformContext, uri: PlatformUri): BackupArchive =
    BackupArchive(null, null, null, emptyMap())

actual fun requiredPermissionsAfterRestore(backgroundRecordingEnabled: Boolean): List<String> = emptyList()

actual suspend fun downloadApk(
    context: PlatformContext,
    url: String,
    version: String,
    onProgress: (percent: Int) -> Unit,
    onCompleted: (PlatformUri?) -> Unit,
    onFailed: () -> Unit
) {
    onFailed()
}

actual fun promptInstallApk(context: PlatformContext, uri: PlatformUri?): Boolean = false
