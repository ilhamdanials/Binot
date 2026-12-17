package com.obinot.app.data

class NoteRepository(private val noteDao: NoteDao) {
    val allNotes = noteDao.getAllNotes()
    val trashedNotes = noteDao.getTrashedNotes()

    /** Búsqueda Full-Text. El `query` debe venir sanitizado (ver HistoryViewModel). */
    fun searchNotes(query: String) = noteDao.searchNotes(query)

    /** Flow de las últimas notas (sin la system note), para el carrusel de RecordScreen. */
    fun getRecentNotes(limit: Int = 16) = noteDao.getRecentNotes(limit)

    /** Nota sintética que guarda el catálogo manual de labels. */
    fun getSystemNote() = noteDao.getSystemNote()
    suspend fun getSystemNoteSync() = noteDao.getSystemNoteSync()

    /** Proyección liviana: solo los strings de label, sin cargar entidades completas. */
    fun getAllLabelStrings() = noteDao.getAllLabelStrings()

    /**
     * Notas no-trasheadas con el label dado (búsqueda laxa). El caller debe
     * verificar token completo antes de operar.
     */
    suspend fun getNotesWithLabelSync(label: String) = noteDao.getNotesWithLabelSync(label)

    suspend fun getAllNotesSync() = noteDao.getAllNotesSync()
    suspend fun deleteAllNotes() = noteDao.deleteAllNotes()
    suspend fun emptyTrash() = noteDao.emptyTrash()
    suspend fun insertNotes(notes: List<NoteEntity>) =
        noteDao.insertNotes(notes.map { withCreationDate(it) })

    suspend fun insert(note: NoteEntity) = noteDao.insertNote(withCreationDate(note))

    suspend fun update(note: NoteEntity) {
        val createdAt = when {
            note.createdAt > 0L -> note.createdAt
            else -> noteDao.getNoteById(note.id)?.creationMillis() ?: note.timestamp
        }
        noteDao.updateNote(note.copy(createdAt = createdAt))
    }
    suspend fun deleteById(id: Int) = noteDao.deleteNoteById(id)
    suspend fun getNoteById(id: Int) = noteDao.getNoteById(id)

    suspend fun resetAllSummaries() = noteDao.resetAllSummaries()

    suspend fun updateNoteEmoji(noteId: Int, emoji: String?) = noteDao.updateNoteEmoji(noteId, emoji)

    /** Al crear una nota sin fecha de creación explícita, fija la de su timestamp. */
    private fun withCreationDate(note: NoteEntity): NoteEntity =
        if (note.createdAt > 0L) note else note.copy(createdAt = note.timestamp)
}