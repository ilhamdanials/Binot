package com.obinot.app.platform

import com.obinot.app.data.NoteEntity
import com.obinot.app.data.platformNowMillis
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import no.synth.kmpzip.io.InputStream as KmpInputStream
import no.synth.kmpzip.io.readBytes
import no.synth.kmpzip.okio.asInputStream
import no.synth.kmpzip.okio.asOutputStream
import no.synth.kmpzip.zip.ZipConstants
import no.synth.kmpzip.zip.ZipEntry
import no.synth.kmpzip.zip.ZipInputStream
import no.synth.kmpzip.zip.ZipOutputStream
import okio.BufferedSink
import okio.BufferedSource
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.buffer
import okio.use

internal const val BACKUP_APP_VERSION = "2.0.0"

/**
 * JSON encoder for note backups. Produces the same shape Moshi used to emit
 * for `notes.json` (all non-null fields, defaults included, nulls omitted) so
 * `.obinotbak` archives stay compatible in both directions.
 */
private val BACKUP_JSON = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = false
    isLenient = true
}

internal fun encodeBackupNotes(notes: List<NoteEntity>): String =
    BACKUP_JSON.encodeToString(ListSerializer(NoteEntity.serializer()), notes)

internal fun decodeBackupNotes(raw: String): List<NoteEntity>? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty() || trimmed == "null") return null
    return BACKUP_JSON.decodeFromString(ListSerializer(NoteEntity.serializer()), trimmed)
}

/**
 * [KmpInputStream] that replays [prefix] before delegating to [rest].
 * Used to sniff the ZIP magic bytes without losing them for the ZIP reader.
 */
private class PrefixedInputStream(
    private val prefix: ByteArray,
    private val rest: KmpInputStream
) : KmpInputStream() {
    private var pos = 0

    override fun read(): Int {
        if (pos < prefix.size) return prefix[pos++].toInt() and 0xFF
        return rest.read()
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (len == 0) return 0
        if (pos < prefix.size) {
            val n = minOf(len, prefix.size - pos)
            prefix.copyInto(b, off, pos, pos + n)
            pos += n
            return n
        }
        return rest.read(b, off, len)
    }

    override fun available(): Int = (prefix.size - pos) + rest.available()

    override fun close() {
        rest.close()
    }
}

/**
 * Reads a `.obinotbak` from [source]: a ZIP archive (v2 with labels/settings,
 * or legacy notes-only) or a bare `notes.json` document (Binot 1.x).
 * Audio entries are extracted to [audioDirPath].
 */
internal fun readBackupArchiveFromSource(source: BufferedSource, audioDirPath: String): BackupArchive {
    val input = source.asInputStream()
    val header = ByteArray(4)
    var headerRead = 0
    while (headerRead < 4) {
        val n = input.read(header, headerRead, 4 - headerRead)
        if (n == -1) break
        headerRead += n
    }
    val isZip = headerRead >= 2 &&
        header[0] == 'P'.code.toByte() &&
        header[1] == 'K'.code.toByte()
    if (!isZip) {
        val rest = input.readBytes()
        val raw = (header.copyOf(headerRead) + rest).decodeToString()
        return BackupArchive(
            notes = decodeBackupNotes(raw),
            labelsJson = null,
            settingsJson = null,
            audioPaths = emptyMap()
        )
    }
    return readBackupZipFromStream(PrefixedInputStream(header.copyOf(headerRead), input), audioDirPath)
}

private fun readBackupZipFromStream(input: KmpInputStream, audioDirPath: String): BackupArchive {
    var notesJson: String? = null
    var labelsJson: String? = null
    var settingsJson: String? = null
    val audioPaths = mutableMapOf<String, String>()
    ZipInputStream(input).use { zip ->
        while (true) {
            val entry = zip.nextEntry ?: break
            when {
                entry.name == "notes.json" -> notesJson = zip.readBytes().decodeToString()
                entry.name == "labels.json" -> labelsJson = zip.readBytes().decodeToString()
                entry.name == "settings.json" -> settingsJson = zip.readBytes().decodeToString()
                entry.name.startsWith("audio/") -> {
                    val fileName = entry.name.removePrefix("audio/").substringAfterLast('/')
                    if (fileName.isNotEmpty()) {
                        val destPath = "$audioDirPath/$fileName"
                        FileSystem.SYSTEM.write(destPath.toPath()) {
                            val buf = ByteArray(64 * 1024)
                            while (true) {
                                val n = zip.read(buf, 0, buf.size)
                                if (n == -1) break
                                write(buf, 0, n)
                            }
                        }
                        audioPaths[fileName] = destPath
                    }
                }
            }
        }
    }
    return BackupArchive(
        notes = notesJson?.let { decodeBackupNotes(it) },
        labelsJson = labelsJson,
        settingsJson = settingsJson,
        audioPaths = audioPaths
    )
}

/** Writes a v2 `.obinotbak` ZIP to [sink]. Closes [sink] when done. */
internal fun writeBackupZipToSink(
    sink: BufferedSink,
    notes: List<NoteEntity>,
    labelsJson: String,
    settingsJson: String,
    formatVersion: Int
) {
    ZipOutputStream(sink.asOutputStream()).use { zos ->
        writeNotesJsonEntry(zos, notes)
        writeAudioEntriesToZip(zos, notes)
        writeBytesToZip(zos, "labels.json", labelsJson.encodeToByteArray())
        writeBytesToZip(zos, "settings.json", settingsJson.encodeToByteArray())
        val metaJson = buildJsonObject {
            put("formatVersion", formatVersion)
            put("createdBy", "Obinot")
            put("exportedAt", platformNowMillis())
            put("appVersion", BACKUP_APP_VERSION)
        }.toString()
        writeBytesToZip(zos, "obinot_backup_meta.json", metaJson.encodeToByteArray())
    }
}

/** Writes the legacy backup ZIP (notes.json + audio entries only). */
internal fun writeLegacyBackupZipToSink(sink: BufferedSink, notes: List<NoteEntity>) {
    ZipOutputStream(sink.asOutputStream()).use { zos ->
        writeNotesJsonEntry(zos, notes)
        writeAudioEntriesToZip(zos, notes)
    }
}

private fun writeNotesJsonEntry(zos: ZipOutputStream, notes: List<NoteEntity>) {
    // In the archive only the audio file name is stored (never the local absolute path).
    val notesForJson = notes.map { note ->
        note.copy(audioPath = note.audioPath?.substringAfterLast('/'))
    }
    writeBytesToZip(zos, "notes.json", encodeBackupNotes(notesForJson).encodeToByteArray())
}

private fun writeBytesToZip(zos: ZipOutputStream, entryName: String, data: ByteArray) {
    val entry = ZipEntry(entryName)
    entry.method = ZipConstants.DEFLATED
    zos.putNextEntry(entry)
    zos.write(data)
    zos.closeEntry()
}

private fun writeAudioEntriesToZip(zos: ZipOutputStream, notes: List<NoteEntity>) {
    for (note in notes) {
        val audioPath = note.audioPath ?: continue
        val path = audioPath.toPath()
        if (!FileSystem.SYSTEM.exists(path)) continue
        val fileName = audioPath.substringAfterLast('/')
        if (fileName.isEmpty()) continue
        val size = FileSystem.SYSTEM.metadataOrNull(path)?.size ?: 0L
        val crc = crc32OfFile(path)
        val entry = ZipEntry("audio/$fileName")
        entry.method = ZipConstants.STORED
        entry.size = size
        entry.compressedSize = size
        entry.crc = crc
        zos.putNextEntry(entry)
        FileSystem.SYSTEM.source(path).buffer().use { source ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = source.read(buf)
                if (n == -1) break
                zos.write(buf, 0, n)
            }
        }
        zos.closeEntry()
    }
}

private val CRC32_TABLE = IntArray(256) { i ->
    var c = i
    repeat(8) {
        c = if (c and 1 != 0) (c ushr 1) xor 0xEDB88320.toInt() else c ushr 1
    }
    c
}

private fun crc32OfFile(path: okio.Path): Long {
    var crc = -1
    FileSystem.SYSTEM.source(path).buffer().use { source ->
        val buf = ByteArray(64 * 1024)
        while (true) {
            val n = source.read(buf)
            if (n == -1) break
            for (i in 0 until n) {
                crc = (crc ushr 8) xor CRC32_TABLE[(crc xor buf[i].toInt()) and 0xFF]
            }
        }
    }
    return crc.inv().toLong() and 0xFFFFFFFFL
}
