package com.obinot.app

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.obinot.app.data.AppDatabase
import com.obinot.app.data.NoteEntity
import com.obinot.app.data.SettingsRepository
import com.obinot.app.utils.AudioCompressor
import com.obinot.core.data.TextChunker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import com.obinot.app.platform.ioDispatcher

/**
 * Smoke tests for the shared core on the iOS simulator: pure common logic,
 * Room KMP with the bundled SQLite driver and FTS4 search.
 */
class IosCoreSmokeTest {

    @Test
    fun sharedCoreLogicWorksOnIos() {
        val docs = listOf(
            "Alpha" to "photosynthesis converts light into energy",
            "Beta" to "unrelated cooking recipe"
        )
        val ranked = TextChunker.rankByBm25(docs, "photosynthesis") { it.second }
        assertEquals("Alpha", ranked.first().first)

        val estimate = AudioCompressor.estimate(
            durationMs = 60_000,
            originalBytes = 30L * 1024 * 1024,
            limitBytes = 24L * 1024 * 1024,
            targetSizeMB = 24.0
        )
        assertTrue(estimate.worthCompressing)

        assertEquals("Spanish", SettingsRepository.resolveAiLanguage("Spanish"))
    }

    @Test
    fun roomInMemoryWithFts4Works() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder<AppDatabase>()
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(ioDispatcher)
            .build()
        try {
            val dao = db.noteDao()
            dao.insertNote(NoteEntity(title = "Alpha", rawText = "hello obinot world", summary = null))
            val all = dao.getAllNotes().first()
            assertEquals(1, all.size)
            val matched = dao.searchNotes("obinot*").first()
            assertEquals(1, matched.size)
            assertEquals("Alpha", matched.first().title)
        } finally {
            db.close()
        }
    }
}
