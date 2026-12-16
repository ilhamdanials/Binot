package com.obinot.app.platform

import com.obinot.app.data.NoteEntity
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun readNotesAdapter(): JsonAdapter<List<NoteEntity>> {
    val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    val listType = Types.newParameterizedType(List::class.java, NoteEntity::class.java)
    return moshi.adapter<List<NoteEntity>>(listType)
}

actual suspend fun readBackupArchive(
    context: PlatformContext,
    uri: PlatformUri
): BackupArchive = withContext(Dispatchers.IO) {
    val audioDir = File(context.filesDir, "audio_records").apply { mkdirs() }
    var notesJson: String? = null
    var labelsJson: String? = null
    var settingsJson: String? = null
    val extractedAudioFiles = mutableMapOf<String, String>()

    try {
        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            ZipInputStream(inputStream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val entryName = entry.name
                    if (entryName == "notes.json") {
                        notesJson = zis.bufferedReader(Charsets.UTF_8).readText()
                    } else if (entryName == "labels.json") {
                        labelsJson = zis.bufferedReader(Charsets.UTF_8).readText()
                    } else if (entryName == "settings.json") {
                        settingsJson = zis.bufferedReader(Charsets.UTF_8).readText()
                    } else if (entryName.startsWith("audio/")) {
                        val fileName = entryName.removePrefix("audio/")
                        if (fileName.isNotEmpty()) {
                            val destFile = File(audioDir, fileName)
                            destFile.outputStream().use { zis.copyTo(it) }
                            extractedAudioFiles[fileName] = destFile.absolutePath
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
    } catch (e: Exception) {
        // No es un ZIP. Se intenta fallback JSON puro abajo.
    }

    if (notesJson == null) {
        val sb = StringBuilder()
        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            BufferedReader(InputStreamReader(inputStream)).use { reader ->
                var line = reader.readLine()
                while (line != null) {
                    sb.append(line)
                    line = reader.readLine()
                }
            }
        }
        notesJson = sb.toString()
    }

    val notes = notesJson?.let { readNotesAdapter().fromJson(it) }
    BackupArchive(
        notes = notes,
        labelsJson = labelsJson,
        settingsJson = settingsJson,
        audioPaths = extractedAudioFiles
    )
}
