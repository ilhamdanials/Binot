package com.obinot.app.platform

import android.os.Build
import com.obinot.app.data.NoteEntity
import com.obinot.app.utils.ImportExportHelper
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

actual suspend fun copyUriToCacheFile(
    context: PlatformContext,
    uri: PlatformUri,
    fileName: String
): String = withContext(Dispatchers.IO) {
    val inputStream = context.contentResolver.openInputStream(uri)
    val file = File(context.cacheDir, fileName)
    val outputStream = FileOutputStream(file)
    inputStream?.copyTo(outputStream)
    inputStream?.close()
    outputStream.close()
    file.absolutePath
}

actual suspend fun replaceAudioFile(
    context: PlatformContext,
    uri: PlatformUri,
    fileName: String,
    oldPath: String?
): String = withContext(Dispatchers.IO) {
    val audioDir = File(context.filesDir, "audio_records").apply { mkdirs() }
    val newFile = File(audioDir, fileName)
    context.contentResolver.openInputStream(uri)?.use { input ->
        newFile.outputStream().use { output -> input.copyTo(output) }
    } ?: throw Exception("Could not open selected file")
    oldPath?.let { old -> try { File(old).delete() } catch (_: Exception) {} }
    newFile.absolutePath
}

actual suspend fun saveAvatarFromUri(context: PlatformContext, uri: PlatformUri): String? =
    withContext(Dispatchers.IO) {
        try {
            val appContext = context.applicationContext
            val dest = File(appContext.filesDir, "avatar.jpg")
            val tmp = File(appContext.filesDir, "avatar_tmp.jpg")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                tmp.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext null
            if (tmp.exists() && tmp.length() > 0) {
                if (dest.exists()) dest.delete()
                if (!tmp.renameTo(dest)) {
                    tmp.copyTo(dest, overwrite = true)
                    tmp.delete()
                }
                dest.absolutePath
            } else {
                tmp.delete()
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

actual suspend fun deleteAvatarFile(context: PlatformContext) {
    withContext(Dispatchers.IO) {
        try {
            val appContext = context.applicationContext
            File(appContext.filesDir, "avatar.jpg").delete()
        } catch (_: Exception) { }
    }
}

actual suspend fun exportLocalFileToUri(
    context: PlatformContext,
    sourcePath: String,
    uri: PlatformUri
): Boolean = withContext(Dispatchers.IO) {
    val sourceFile = File(sourcePath)
    context.contentResolver.openOutputStream(uri)?.use { output ->
        sourceFile.inputStream().use { input -> input.copyTo(output) }
    }
    true
}

actual suspend fun exportNoteMarkdownToUri(
    context: PlatformContext,
    note: NoteEntity,
    outputUri: PlatformUri
): Boolean = ImportExportHelper.exportNoteToMarkdownUri(context, note, outputUri)

actual suspend fun exportNoteToBinotFile(
    context: PlatformContext,
    note: NoteEntity,
    colors: Map<String, String>
): BinotExportOutcome {
    val shareUri = ImportExportHelper.exportNoteToBinot(context, note, colors)
    val attempted = shareUri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    val saved = if (attempted) {
        val safeName = "${note.title.ifBlank { "Obinot_Note" }}.binot"
        ImportExportHelper.copyUriToDocuments(context, shareUri!!, safeName) != null
    } else {
        false
    }
    return BinotExportOutcome(shareUri, attempted, saved)
}
