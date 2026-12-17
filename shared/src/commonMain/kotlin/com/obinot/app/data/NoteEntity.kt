package com.obinot.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "notes",
    indices = [
        // Índice compuesto para la query principal (getAllNotes / getRecentNotes):
        // WHERE isTrashed = 0 ORDER BY isPinned DESC, timestamp DESC.
        // SQLite resuelve el WHERE + el ORDER BY en una sola pasada de índice.
        Index(value = ["isTrashed", "isPinned", "timestamp"], name = "index_notes_isTrashed_isPinned_timestamp"),

        // Índice para la query del trash: WHERE isTrashed = 1 ORDER BY timestamp DESC.
        // Sin este, SQLite reusaría el compuesto pero filtrando por isPinned primero.
        Index(value = ["isTrashed", "timestamp"], name = "index_notes_isTrashed_timestamp"),

        // Índice para el lookup puntual de la nota sintética [[BINOT_SYSTEM_LABELS]].
        // Se consulta desde el init de HistoryViewModel, ResultViewModel y varios CRUD de labels.
        Index(value = ["title"], name = "index_notes_title")
    ]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val rawText: String,
    val summary: String?,
    /** Última modificación (se actualiza al editar título, resumen, labels, etc.). */
    val timestamp: Long = platformNowMillis(),
    /**
     * Fecha de creación de la nota. `0` en notas importadas desde backups
     * anteriores a 3.2 o creadas sin pasar por el repositorio: en ese caso
     * [creationMillis] cae a [timestamp] como mejor aproximación.
     */
    val createdAt: Long = 0,
    val isPinned: Boolean = false,
    val audioPath: String? = null,
    val label: String? = null,
    val isTrashed: Boolean = false,
    val originalRawText: String? = null,
    val highlightsInfo: String? = null, // Format: JSON Array String -> [{"text":"highlighted_word", "note":"user_note"}]
    // Format: JSON Array String -> [{"role":"user","content":"..."},{"role":"assistant","content":"..."}]
    // Se persiste con la nota. NO se incluye en el .binot (exportNoteToBinot tiene
    // su propio data.json explícito sin este campo). SÍ se incluye en el backup
    // .obinotbak, porque el backup serializa NoteEntity completa con kotlinx.serialization.
    val chatHistory: String? = null,
    // Colores de texto por rol Material: JSON [{"text":"...","role":"primary"}]. Ver utils/ColorSpans.
    // El summary se guarda limpio (sin etiquetas); va en .binot y en el backup.
    val colorSpans: String? = null,
    // Emoji opcional elegido por el usuario para identificar la nota.
    val emoji: String? = null
) {
    /** Fecha de creación efectiva: [createdAt] si existe, si no [timestamp]. */
    fun creationMillis(): Long = if (createdAt > 0L) createdAt else timestamp
}