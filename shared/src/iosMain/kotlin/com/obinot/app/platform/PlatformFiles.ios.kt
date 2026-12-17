package com.obinot.app.platform

import com.obinot.app.data.LabelRepository
import com.obinot.app.data.NoteEntity
import com.obinot.app.data.NoteRepository
import com.obinot.app.data.platformNowMillis
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import no.synth.kmpzip.io.readBytes
import no.synth.kmpzip.okio.asInputStream
import no.synth.kmpzip.okio.asOutputStream
import no.synth.kmpzip.zip.ZipConstants
import no.synth.kmpzip.zip.ZipEntry
import no.synth.kmpzip.zip.ZipInputStream
import no.synth.kmpzip.zip.ZipOutputStream
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.buffer
import okio.use

private const val BINOT_FORMAT_VERSION = 2

private fun readBytesOf(path: String): ByteArray? =
    try {
        FileSystem.SYSTEM.read(path.toPath()) { readByteArray() }
    } catch (_: Exception) {
        null
    }

/** Android parity: backs up via common zip codec writing straight to a file path. */
actual suspend fun writeBackupZip(
    context: PlatformContext,
    uri: PlatformUri,
    notes: List<NoteEntity>,
    labelsJson: String,
    settingsJson: String,
    formatVersion: Int
) {
    val path = (uri as? IosPlatformUri)?.path ?: return
    try {
        val fs = FileSystem.SYSTEM
        val target = path.toPath()
        target.parent?.let { fs.createDirectories(it) }
        fs.sink(target).buffer().use { sink ->
            writeBackupZipToSink(
                sink = sink,
                notes = notes,
                labelsJson = labelsJson,
                settingsJson = settingsJson,
                formatVersion = formatVersion
            )
        }
    } catch (_: Exception) {
        // ignore: caller reports failure through UI
    }
}

actual suspend fun writeLegacyBackupZip(
    context: PlatformContext,
    uri: PlatformUri,
    notes: List<NoteEntity>
) {
    val path = (uri as? IosPlatformUri)?.path ?: return
    try {
        val fs = FileSystem.SYSTEM
        val target = path.toPath()
        target.parent?.let { fs.createDirectories(it) }
        fs.sink(target).buffer().use { sink ->
            writeLegacyBackupZipToSink(sink = sink, notes = notes)
        }
    } catch (_: Exception) {
        // ignore
    }
}

actual suspend fun readBackupArchive(
    context: PlatformContext,
    uri: PlatformUri
): BackupArchive {
    val path = (uri as? IosPlatformUri)?.path
        ?: return BackupArchive(null, null, null, emptyMap())
    val audioDir = audioRecordsDirPath(context)
    return try {
        FileSystem.SYSTEM.source(path.toPath()).buffer().use { source ->
            readBackupArchiveFromSource(source, audioDir)
        }
    } catch (_: Exception) {
        BackupArchive(null, null, null, emptyMap())
    }
}

private fun writeBytesFile(path: String, bytes: ByteArray): Boolean =
    try {
        val fs = FileSystem.SYSTEM
        val target = path.toPath()
        target.parent?.let { fs.createDirectories(it) }
        fs.write(target) { write(bytes, 0, bytes.size) }
        true
    } catch (_: Exception) {
        false
    }

private val CRC32_TABLE = IntArray(256) { i ->
    var c = i
    repeat(8) {
        c = if (c and 1 != 0) (c ushr 1) xor 0xEDB88320.toInt() else c ushr 1
    }
    c
}

private fun crc32(bytes: ByteArray): Long {
    var crc = -1
    for (b in bytes) {
        crc = (crc ushr 8) xor CRC32_TABLE[(crc xor b.toInt()) and 0xFF]
    }
    return crc.inv().toLong() and 0xFFFFFFFFL
}

private fun writeZipBytes(zos: ZipOutputStream, name: String, bytes: ByteArray) {
    val entry = ZipEntry(name)
    entry.method = ZipConstants.DEFLATED
    zos.putNextEntry(entry)
    zos.write(bytes)
    zos.closeEntry()
}

private fun writeBinotZip(sink: okio.BufferedSink, note: NoteEntity, labelColors: Map<String, String>) {
    ZipOutputStream(sink.asOutputStream()).use { zos ->
        val dataJson = buildJsonObject {
            put("version", BINOT_FORMAT_VERSION)
            put("createdBy", "Obinot")
            put("title", note.title)
            put("rawText", note.rawText)
            put("summary", note.summary)
            put("highlightsInfo", note.highlightsInfo)
            put("colorSpans", note.colorSpans)
            put("emoji", note.emoji)
            put("label", note.label)
            put("hasAudio", note.audioPath != null)
        }.toString()
        writeZipBytes(zos, "data.json", dataJson.encodeToByteArray())

        val noteLabels = note.label
            ?.split("|")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?: emptyList()
        val relevantColors = noteLabels.mapNotNull { name ->
            labelColors[name]?.let { hex -> name to hex }
        }.toMap()
        if (relevantColors.isNotEmpty()) {
            val meta = buildJsonObject {
                put("formatVersion", BINOT_FORMAT_VERSION)
                put("exportedAt", platformNowMillis())
                put("appVersion", "2.0.0")
                put("labelColors", buildJsonObject {
                    relevantColors.forEach { (name, hex) -> put(name, hex) }
                })
            }.toString()
            writeZipBytes(zos, "obinot_meta.json", meta.encodeToByteArray())
        }

        val audioPath = note.audioPath
        if (audioPath != null) {
            val bytes = readBytesOf(audioPath)
            if (bytes != null && bytes.isNotEmpty()) {
                val entry = ZipEntry("audio.mp4")
                entry.method = ZipConstants.STORED
                entry.size = bytes.size.toLong()
                entry.compressedSize = bytes.size.toLong()
                entry.crc = crc32(bytes)
                zos.putNextEntry(entry)
                zos.write(bytes)
                zos.closeEntry()
            }
        }
    }
}

actual suspend fun exportNoteToBinotFile(
    context: PlatformContext,
    note: NoteEntity,
    colors: Map<String, String>
): BinotExportOutcome =
    try {
        val dir = iosCachesDir() + "/shared_notes"
        val fs = FileSystem.SYSTEM
        fs.createDirectories(dir.toPath())
        val safeTitle = note.title.ifBlank { "Obinot_Note" }.replace(Regex("[^a-zA-Z0-9.-]"), "_")
        val outPath = "$dir/$safeTitle.binot"
        fs.sink(outPath.toPath()).buffer().use { sink ->
            writeBinotZip(sink, note, colors)
        }
        if (iosFileSize(outPath) > 0L) {
            BinotExportOutcome(IosPlatformUri(outPath), false, false)
        } else {
            BinotExportOutcome(null, false, false)
        }
    } catch (_: Exception) {
        BinotExportOutcome(null, false, false)
    }

private fun jsonStr(obj: JsonObject, key: String): String? =
    obj[key]?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.jsonPrimitive?.contentOrNull

/**
 * iOS equivalent of Android's `ImportExportHelper.importFile`: reads a `.binot`
 * archive (ZIP with data.json / obinot_meta.json / audio.mp4) or falls back to
 * importing a raw audio file as a pending-transcription note.
 */
internal object IosNoteImporter {
    suspend fun importFile(
        uri: PlatformUri,
        repository: NoteRepository,
        labelRepository: LabelRepository? = null
    ): Int? {
        val path = (uri as? IosPlatformUri)?.path ?: return null
        val bytes = readBytesOf(path) ?: return null
        if (bytes.isEmpty()) return null

        var isBinot = false
        var dataJson: String? = null
        var metaJson: String? = null
        var audioBytes: ByteArray? = null
        try {
            val tmp = iosCachesDir() + "/import_probe.bin"
            if (writeBytesFile(tmp, bytes)) {
                FileSystem.SYSTEM.source(tmp.toPath()).buffer().use { source ->
                    ZipInputStream(source.asInputStream()).use { zip ->
                        while (true) {
                            val entry = zip.nextEntry ?: break
                            when (entry.name) {
                                "data.json" -> {
                                    isBinot = true
                                    dataJson = zip.readBytes().decodeToString()
                                }
                                "obinot_meta.json" -> metaJson = zip.readBytes().decodeToString()
                                "audio.mp4" -> audioBytes = zip.readBytes()
                            }
                        }
                    }
                }
                iosDeleteFile(tmp)
            }
        } catch (_: Exception) {
            // Not a ZIP: plain audio import below.
        }

        return try {
            if (isBinot && !dataJson.isNullOrEmpty()) {
                val json = Json.parseToJsonElement(dataJson!!).jsonObject
                var finalAudioPath: String? = null
                val hasAudio = json["hasAudio"]?.takeIf { it !is kotlinx.serialization.json.JsonNull }
                    ?.jsonPrimitive?.booleanOrNull == true
                val audioData = audioBytes
                if (hasAudio && audioData != null && audioData.isNotEmpty()) {
                    val dir = audioRecordsDirPath(IosPlatformContext)
                    val dest = "$dir/RECORD_${platformNowMillis()}.mp4"
                    if (writeBytesFile(dest, audioData)) finalAudioPath = dest
                }

                val noteLabels = jsonStr(json, "label")
                    ?.split("|")
                    ?.map { it.trim() }
                    ?.filter { it.isNotBlank() }
                    ?: emptyList()
                if (labelRepository != null && metaJson != null) {
                    try {
                        val meta = Json.parseToJsonElement(metaJson!!).jsonObject
                        val colors = meta["labelColors"]
                            ?.takeIf { it !is kotlinx.serialization.json.JsonNull }
                            ?.jsonObject
                        if (colors != null) {
                            for (labelName in noteLabels) {
                                val hex = jsonStr(colors, labelName).orEmpty()
                                if (hex.isNotBlank()) {
                                    val existing = labelRepository.getLabel(labelName)
                                    if (existing == null) {
                                        labelRepository.createLabel(labelName, hex)
                                    } else {
                                        labelRepository.updateColor(labelName, hex)
                                    }
                                } else {
                                    labelRepository.createLabel(labelName)
                                }
                            }
                        }
                    } catch (_: Exception) {
                        // Malformed meta: labels fall back to defaults.
                    }
                }

                val newNote = NoteEntity(
                    title = jsonStr(json, "title") ?: "",
                    rawText = jsonStr(json, "rawText") ?: "",
                    summary = jsonStr(json, "summary")?.takeIf { it.isNotBlank() },
                    highlightsInfo = jsonStr(json, "highlightsInfo")?.takeIf { it.isNotBlank() },
                    colorSpans = jsonStr(json, "colorSpans")?.takeIf { it.isNotBlank() },
                    emoji = jsonStr(json, "emoji")?.takeIf { it.isNotBlank() },
                    label = jsonStr(json, "label")?.takeIf { it.isNotBlank() },
                    audioPath = finalAudioPath
                )
                repository.insert(newNote).toInt()
            } else {
                val dir = audioRecordsDirPath(IosPlatformContext)
                val dest = "$dir/RECORD_${platformNowMillis()}.mp4"
                if (!writeBytesFile(dest, bytes)) return null
                val newNote = NoteEntity(
                    title = "",
                    rawText = com.obinot.core.data.AudioMarkers.PENDING_TRANSCRIPTION,
                    summary = null,
                    audioPath = dest
                )
                repository.insert(newNote).toInt()
            }
        } catch (_: Exception) {
            null
        }
    }
}


