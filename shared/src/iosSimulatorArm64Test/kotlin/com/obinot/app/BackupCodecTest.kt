package com.obinot.app

import com.obinot.app.data.NoteEntity
import com.obinot.app.platform.encodeBackupNotes
import com.obinot.app.platform.readBackupArchiveFromSource
import com.obinot.app.platform.writeBackupZipToSink
import com.obinot.app.platform.writeLegacyBackupZipToSink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.buffer
import okio.sink
import okio.source
import platform.Foundation.NSTemporaryDirectory

class BackupCodecTest {

    private fun tempDir(name: String): Path {
        val dir = "${NSTemporaryDirectory()}obinot_backup_test_${name}".toPath()
        FileSystem.SYSTEM.deleteRecursively(dir, mustExist = false)
        FileSystem.SYSTEM.createDirectories(dir)
        return dir
    }

    @Test
    fun backupRoundTripKeepsNotesSettingsAndAudio() {
        val dir = tempDir("roundtrip")
        val audioFile = dir / "RECORD_test.mp4"
        val payload = "audio-payload".encodeToByteArray()
        FileSystem.SYSTEM.write(audioFile) { write(payload, 0, payload.size) }

        val notes = listOf(
            NoteEntity(
                id = 1,
                title = "Alpha",
                rawText = "hello",
                summary = "## Hi\n\nbody",
                audioPath = audioFile.toString(),
                label = "Work",
                isPinned = true
            )
        )
        val labelsJson = """{"version":2,"labels":[{"name":"Work","colorHex":"#FF8A80"}]}"""
        val settingsJson = """{"userName":"Alex","themeMode":1}"""

        val zipPath = dir / "backup.obinotbak"
        FileSystem.SYSTEM.sink(zipPath).buffer().use { sink ->
            writeBackupZipToSink(sink, notes, labelsJson, settingsJson, 2)
        }

        val outDir = dir / "extracted"
        FileSystem.SYSTEM.createDirectories(outDir)
        val archive = FileSystem.SYSTEM.source(zipPath).buffer().use { source ->
            readBackupArchiveFromSource(source, outDir.toString())
        }
        val restored = archive.notes ?: error("notes missing")
        assertEquals(1, restored.size)
        val note = restored.first()
        assertEquals("Alpha", note.title)
        assertEquals("hello", note.rawText)
        assertEquals("## Hi\n\nbody", note.summary)
        assertEquals("Work", note.label)
        assertTrue(note.isPinned)
        assertEquals("RECORD_test.mp4", note.audioPath)
        assertEquals(labelsJson, archive.labelsJson)
        assertEquals(settingsJson, archive.settingsJson)
        val extractedAudio = archive.audioPaths["RECORD_test.mp4"] ?: error("audio missing")
        assertEquals("audio-payload", FileSystem.SYSTEM.read(extractedAudio.toPath()) { readUtf8() })
    }

    @Test
    fun legacyJsonBackupIsReadAsNotes() {
        val dir = tempDir("legacy")
        val json = encodeBackupNotes(listOf(NoteEntity(title = "Legacy", rawText = "old", summary = null)))
        val rawPath = dir / "notes.json"
        val bytes = json.encodeToByteArray()
        FileSystem.SYSTEM.write(rawPath) { write(bytes, 0, bytes.size) }
        val archive = FileSystem.SYSTEM.source(rawPath).buffer().use { source ->
            readBackupArchiveFromSource(source, dir.toString())
        }
        val restored = archive.notes ?: error("notes missing")
        assertEquals(1, restored.size)
        assertEquals("Legacy", restored.first().title)
        assertEquals(null, archive.labelsJson)
        assertEquals(null, archive.settingsJson)
    }

    @Test
    fun legacyZipWithoutSettingsIsSupported() {
        val dir = tempDir("legacyzip")
        val zipPath = dir / "legacy.obinotbak"
        FileSystem.SYSTEM.sink(zipPath).buffer().use { sink ->
            writeLegacyBackupZipToSink(sink, listOf(NoteEntity(title = "Old", rawText = "r", summary = null)))
        }
        val archive = FileSystem.SYSTEM.source(zipPath).buffer().use { source ->
            readBackupArchiveFromSource(source, dir.toString())
        }
        val restored = archive.notes ?: error("notes missing")
        assertEquals("Old", restored.first().title)
        assertEquals(null, archive.labelsJson)
    }

    @Test
    fun jsonFormatMatchesLegacyMoshiShape() {
        val json = encodeBackupNotes(listOf(NoteEntity(id = 2, title = "T", rawText = "R", summary = null)))
        // Non-null fields (including defaults) are present; nulls are omitted.
        assertTrue(json.contains("\"title\":\"T\""))
        assertTrue(json.contains("\"isPinned\":false"))
        assertTrue(json.contains("\"isTrashed\":false"))
        assertFalse(json.contains("\"summary\""))
        assertFalse(json.contains("null"))
    }
}
