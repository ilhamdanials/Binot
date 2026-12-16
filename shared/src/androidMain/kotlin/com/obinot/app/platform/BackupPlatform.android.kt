package com.obinot.app.platform

import com.obinot.app.data.NoteEntity
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val STREAM_BUFFER_SIZE = 64 * 1024
private const val MEMORY_COPY_THRESHOLD = 5L * 1024 * 1024
private const val BACKUP_APP_VERSION = "2.0.0"

private fun notesAdapter(): JsonAdapter<List<NoteEntity>> {
    val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    val listType = Types.newParameterizedType(List::class.java, NoteEntity::class.java)
    return moshi.adapter<List<NoteEntity>>(listType)
}

actual suspend fun writeBackupZip(
    context: PlatformContext,
    uri: PlatformUri,
    notes: List<NoteEntity>,
    labelsJson: String,
    settingsJson: String,
    formatVersion: Int
): Unit = withContext(Dispatchers.IO) {
    val adapter = notesAdapter()
    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
        ZipOutputStream(outputStream).use { zos ->
            val notesForJson: List<NoteEntity> = notes.map { note ->
                val audioPath: String? = note.audioPath
                val audioFileName: String? = if (audioPath != null) File(audioPath).name else null
                note.copy(audioPath = audioFileName)
            }
            writeBytesToZip(zos, "notes.json", adapter.toJson(notesForJson).toByteArray(Charsets.UTF_8))

            notes.forEach { note ->
                val audioPath = note.audioPath
                if (audioPath != null) {
                    val audioFile = File(audioPath)
                    if (audioFile.exists()) {
                        writeStoredFileToZip(zos, "audio/${audioFile.name}", audioFile)
                    }
                }
            }

            writeBytesToZip(zos, "labels.json", labelsJson.toByteArray(Charsets.UTF_8))
            writeBytesToZip(zos, "settings.json", settingsJson.toByteArray(Charsets.UTF_8))

            val metaObj = JSONObject()
            metaObj.put("formatVersion", formatVersion)
            metaObj.put("createdBy", "Obinot")
            metaObj.put("exportedAt", System.currentTimeMillis())
            metaObj.put("appVersion", BACKUP_APP_VERSION)
            writeBytesToZip(zos, "obinot_backup_meta.json", metaObj.toString().toByteArray(Charsets.UTF_8))
        }
    }
    Unit
}

actual suspend fun writeLegacyBackupZip(
    context: PlatformContext,
    uri: PlatformUri,
    notes: List<NoteEntity>
): Unit = withContext(Dispatchers.IO) {
    val adapter = notesAdapter()
    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
        ZipOutputStream(outputStream).use { zos ->
            val notesForJson: List<NoteEntity> = notes.map { note ->
                val audioPath: String? = note.audioPath
                val audioFileName: String? = if (audioPath != null) File(audioPath).name else null
                note.copy(audioPath = audioFileName)
            }
            writeBytesToZip(zos, "notes.json", adapter.toJson(notesForJson).toByteArray(Charsets.UTF_8))

            notes.forEach { note ->
                val audioPath = note.audioPath
                if (audioPath != null) {
                    val audioFile = File(audioPath)
                    if (audioFile.exists()) {
                        writeStoredFileToZip(zos, "audio/${audioFile.name}", audioFile)
                    }
                }
            }
        }
    }
    Unit
}

private fun writeBytesToZip(zos: ZipOutputStream, entryName: String, data: ByteArray) {
    val entry = ZipEntry(entryName)
    entry.method = ZipEntry.DEFLATED
    zos.putNextEntry(entry)
    zos.write(data)
    zos.closeEntry()
}

private fun writeStoredFileToZip(zos: ZipOutputStream, entryName: String, source: File) {
    val fileSize = source.length()

    if (fileSize <= MEMORY_COPY_THRESHOLD) {
        val data = source.readBytes()
        val crc = CRC32()
        crc.update(data)
        val entry = ZipEntry(entryName)
        entry.method = ZipEntry.STORED
        entry.size = data.size.toLong()
        entry.compressedSize = data.size.toLong()
        entry.crc = crc.value
        zos.putNextEntry(entry)
        zos.write(data)
        zos.closeEntry()
        return
    }

    val tempFile = File.createTempFile("obinot_backup_", ".tmp", source.parentFile)
    try {
        val crc = CRC32()
        var size = 0L
        source.inputStream().buffered(STREAM_BUFFER_SIZE).use { input ->
            tempFile.outputStream().buffered(STREAM_BUFFER_SIZE).use { output ->
                val buf = ByteArray(STREAM_BUFFER_SIZE)
                var len = input.read(buf)
                while (len > 0) {
                    crc.update(buf, 0, len)
                    output.write(buf, 0, len)
                    size += len
                    len = input.read(buf)
                }
            }
        }
        val entry = ZipEntry(entryName)
        entry.method = ZipEntry.STORED
        entry.size = size
        entry.compressedSize = size
        entry.crc = crc.value
        zos.putNextEntry(entry)
        tempFile.inputStream().buffered(STREAM_BUFFER_SIZE).use { input ->
            val buf = ByteArray(STREAM_BUFFER_SIZE)
            var len = input.read(buf)
            while (len > 0) {
                zos.write(buf, 0, len)
                len = input.read(buf)
            }
        }
        zos.closeEntry()
    } finally {
        tempFile.delete()
    }
}
