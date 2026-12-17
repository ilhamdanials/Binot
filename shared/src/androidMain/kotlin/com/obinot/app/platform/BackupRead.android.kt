package com.obinot.app.platform

import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.buffer
import okio.source

actual suspend fun readBackupArchive(
    context: PlatformContext,
    uri: PlatformUri
): BackupArchive = withContext(Dispatchers.IO) {
    val audioDir = File(context.filesDir, "audio_records").apply { mkdirs() }.absolutePath
    context.contentResolver.openInputStream(uri)?.use { inputStream ->
        inputStream.source().buffer().use { source ->
            readBackupArchiveFromSource(source, audioDir)
        }
    } ?: BackupArchive(notes = null, labelsJson = null, settingsJson = null, audioPaths = emptyMap())
}
