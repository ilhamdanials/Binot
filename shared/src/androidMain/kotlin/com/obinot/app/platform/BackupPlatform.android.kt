package com.obinot.app.platform

import com.obinot.app.data.NoteEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.buffer
import okio.sink

/*
 * Android glue for `.obinotbak`: the archive format (ZIP + JSON) lives in
 * commonMain (BackupCodec.kt). Here we only bridge the SAF Uri to okio streams.
 */

actual suspend fun writeBackupZip(
    context: PlatformContext,
    uri: PlatformUri,
    notes: List<NoteEntity>,
    labelsJson: String,
    settingsJson: String,
    formatVersion: Int
): Unit = withContext(Dispatchers.IO) {
    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
        writeBackupZipToSink(
            sink = outputStream.sink().buffer(),
            notes = notes,
            labelsJson = labelsJson,
            settingsJson = settingsJson,
            formatVersion = formatVersion
        )
    }
    Unit
}

actual suspend fun writeLegacyBackupZip(
    context: PlatformContext,
    uri: PlatformUri,
    notes: List<NoteEntity>
): Unit = withContext(Dispatchers.IO) {
    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
        writeLegacyBackupZipToSink(outputStream.sink().buffer(), notes)
    }
    Unit
}
