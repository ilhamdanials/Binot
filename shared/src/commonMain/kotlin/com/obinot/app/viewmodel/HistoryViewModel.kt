package com.obinot.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.obinot.core.data.api.GithubRelease
import com.obinot.app.data.LabelEntity
import com.obinot.app.data.LabelRepository
import com.obinot.app.data.NoteEntity
import com.obinot.app.data.NoteRepository
import com.obinot.app.data.providers.ProviderHttp
import com.obinot.core.data.TextChunker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.obinot.app.data.platformNowMillis
import com.obinot.app.platform.PlatformContext
import com.obinot.app.platform.PlatformUri
import com.obinot.app.platform.copyUriToCacheFile
import com.obinot.app.platform.ioDispatcher

class HistoryViewModel(
    private val repository: NoteRepository,
    private val labelRepository: LabelRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedLabels = MutableStateFlow<Set<String>>(emptySet())
    val selectedLabels: StateFlow<Set<String>> = _selectedLabels.asStateFlow()

    private val _isMultiSelectLabelMode = MutableStateFlow(false)
    val isMultiSelectLabelMode: StateFlow<Boolean> = _isMultiSelectLabelMode.asStateFlow()

    private val _sortMode = MutableStateFlow(0)
    val sortMode: StateFlow<Int> = _sortMode.asStateFlow()

    private val _latestRelease = MutableStateFlow<GithubRelease?>(null)
    val latestRelease: StateFlow<GithubRelease?> = _latestRelease.asStateFlow()

    val labelColors: StateFlow<Map<String, String>> = labelRepository.allLabels
        .map { labels -> labels.associate { it.name to it.colorHex } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val trashedNotes: StateFlow<List<NoteEntity>> = repository.trashedNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uniqueLabels: StateFlow<List<String>> = combine(
        repository.getAllLabelStrings(),
        repository.getSystemNote()
    ) { labelStrings, sysNote ->
        val customLabels = sysNote?.rawText
            ?.split("|")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?: emptyList()
        val noteLabels = labelStrings.flatMap { raw ->
            raw.split("|").map { it.trim() }.filter { it.isNotBlank() }
        }
        (customLabels + noteLabels).distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Lista filtrada de notas.
     *
     * Cuando hay query, FTS4 filtra candidatos (MATCH rápido sobre índice
     * invertido) y BM25 en Kotlin los re-rankea por relevancia real. Sin
     * query, se muestran todas y se aplica el sort del usuario.
     *
     * El sort manual NO se aplica cuando hay query: el ranking BM25 sería
     * destruido por un sort distinto. En su lugar, las notas fijadas van
     * primero y el resto preserva el orden de BM25.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredNotes: StateFlow<List<NoteEntity>> = combine(
        _searchQuery,
        _selectedLabels,
        _sortMode
    ) { query, labels, sort -> Triple(query, labels, sort) }
        .flatMapLatest { (query, labels, sort) ->
            val ftsQuery = sanitizeFtsQuery(query)
            val hasQuery = ftsQuery.isNotEmpty()
            val sourceFlow = if (!hasQuery) {
                repository.allNotes
            } else {
                repository.searchNotes(ftsQuery)
            }
            sourceFlow.map { notes ->
                val realNotes = notes.filter { it.title != "[[BINOT_SYSTEM_LABELS]]" }

                val labelFiltered = if (labels.isEmpty()) realNotes else realNotes.filter { note ->
                    val noteLabels = note.label?.split("|")?.map { it.trim() }?.toSet() ?: emptySet()
                    labels.all { it in noteLabels }
                }

                if (!hasQuery) {
                    when (sort) {
                        // 0 = última modificación (timestamp), 1 = creación, 2 = alfabético.
                        1 -> labelFiltered.sortedWith(compareByDescending<NoteEntity> { it.isPinned }.thenByDescending { it.creationMillis() })
                        2 -> labelFiltered.sortedWith(compareByDescending<NoteEntity> { it.isPinned }.thenBy { it.title.lowercase() })
                        else -> labelFiltered.sortedWith(compareByDescending<NoteEntity> { it.isPinned }.thenByDescending { it.timestamp })
                    }
                } else {
                    // Re-ranking BM25 en Kotlin. El documento indexado por BM25
                    // es la concatenación de los campos que FTS4 matchea:
                    // title + summary + rawText. El título pesa más en la
                    // práctica porque es más corto (mayor densidad de término).
                    val ranked = TextChunker.rankByBm25(
                        items = labelFiltered,
                        query = query
                    ) { note ->
                        buildString {
                            append(note.title)
                            append('\n')
                            note.summary?.let { append(it) }
                            append('\n')
                            append(note.rawText)
                        }
                    }
                    // Pinned primero, preservando el orden BM25 dentro de
                    // cada grupo. `partition` es estable.
                    val (pinned, unpinned) = ranked.partition { it.isPinned }
                    pinned + unpinned
                }
            }
        }
        // Filtrar, ordenar y rankear (BM25) fuera del hilo principal.
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch(ioDispatcher) {
            uniqueLabels.collect { labels ->
                if (labels.isNotEmpty()) {
                    try {
                        labelRepository.ensureLabelsExist(labels)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }
    }

    // ============================================================
    // Label color API
    // ============================================================

    fun setLabelColor(label: String, colorHex: String) {
        viewModelScope.launch(ioDispatcher) {
            labelRepository.updateColor(label.trim(), colorHex)
        }
    }

    fun getLabelColor(label: String): String {
        return labelColors.value[label] ?: LabelEntity.DEFAULT_COLOR
    }

    // ============================================================
    // Label filters
    // ============================================================

    fun toggleLabelFilter(label: String) {
        if (_isMultiSelectLabelMode.value) {
            _selectedLabels.value = if (label in _selectedLabels.value) {
                _selectedLabels.value - label
            } else {
                _selectedLabels.value + label
            }
        } else {
            _selectedLabels.value = if (_selectedLabels.value == setOf(label)) {
                emptySet()
            } else {
                setOf(label)
            }
        }
    }

    fun clearLabelFilter() {
        _selectedLabels.value = emptySet()
    }

    fun setMultiSelectLabelMode(enabled: Boolean) {
        _isMultiSelectLabelMode.value = enabled
        if (!enabled) {
            _selectedLabels.value = emptySet()
        }
    }

    fun deleteMultipleLabels(labels: Set<String>) {
        labels.forEach { deleteLabel(it) }
    }

    fun setSortMode(mode: Int) {
        _sortMode.value = mode
    }

    // ============================================================
    // Label CRUD
    // ============================================================

    fun createIndependentLabel(label: String, colorHex: String = LabelEntity.DEFAULT_COLOR) {
        val cleanLabel = label.replace("|", "").trim()
        if (cleanLabel.isBlank()) return

        viewModelScope.launch(ioDispatcher) {
            val sysNote = repository.getSystemNoteSync()

            if (sysNote != null) {
                val existingLabels = sysNote.rawText.split("|").map { it.trim() }.filter { it.isNotBlank() }.toMutableSet()
                if (!existingLabels.contains(cleanLabel)) {
                    existingLabels.add(cleanLabel)
                    repository.update(sysNote.copy(
                        rawText = existingLabels.joinToString("|"),
                        timestamp = platformNowMillis()
                    ))
                }
            } else {
                val newSysNote = NoteEntity(
                    title = "[[BINOT_SYSTEM_LABELS]]",
                    rawText = cleanLabel,
                    summary = null,
                    timestamp = platformNowMillis()
                )
                repository.insert(newSysNote)
            }

            labelRepository.createLabel(cleanLabel, colorHex)
        }
    }

    fun renameLabel(oldLabel: String, newLabel: String) {
        val cleanOld = oldLabel.trim()
        val cleanNew = newLabel.replace("|", "").trim()
        if (cleanOld.isBlank() || cleanNew.isBlank() || cleanOld == cleanNew) return

        viewModelScope.launch(ioDispatcher) {
            val candidateNotes = repository.getNotesWithLabelSync(cleanOld)

            candidateNotes.forEach { note ->
                val labels = note.label?.split("|")?.map { it.trim() }?.filter { it.isNotBlank() } ?: emptyList()
                if (labels.contains(cleanOld)) {
                    val updatedLabels = labels.map { if (it == cleanOld) cleanNew else it }.distinct()
                    repository.update(note.copy(
                        label = updatedLabels.joinToString("|"),
                        timestamp = platformNowMillis()
                    ))
                }
            }

            val sysNote = repository.getSystemNoteSync()
            if (sysNote != null) {
                val existingLabels = sysNote.rawText.split("|").map { it.trim() }.filter { it.isNotBlank() }.toMutableSet()
                if (existingLabels.remove(cleanOld)) {
                    existingLabels.add(cleanNew)
                    repository.update(sysNote.copy(
                        rawText = existingLabels.joinToString("|"),
                        timestamp = platformNowMillis()
                    ))
                }
            }

            val oldEntity = labelRepository.getLabel(cleanOld)
            if (oldEntity != null) {
                labelRepository.deleteLabel(cleanOld)
                labelRepository.createLabel(cleanNew, oldEntity.colorHex)
            } else {
                labelRepository.createLabel(cleanNew)
            }

            if (cleanOld in _selectedLabels.value) {
                _selectedLabels.value = (_selectedLabels.value - cleanOld) + cleanNew
            }
        }
    }

    fun deleteLabel(label: String) {
        val cleanLabel = label.trim()
        if (cleanLabel.isBlank()) return

        viewModelScope.launch(ioDispatcher) {
            val candidateNotes = repository.getNotesWithLabelSync(cleanLabel)

            candidateNotes.forEach { note ->
                val labels = note.label?.split("|")?.map { it.trim() }?.filter { it.isNotBlank() } ?: emptyList()
                if (labels.contains(cleanLabel)) {
                    val updatedLabels = labels.filter { it != cleanLabel }
                    val newLabelString = if (updatedLabels.isEmpty()) null else updatedLabels.joinToString("|")
                    repository.update(note.copy(
                        label = newLabelString,
                        timestamp = platformNowMillis()
                    ))
                }
            }

            val sysNote = repository.getSystemNoteSync()
            if (sysNote != null) {
                val existingLabels = sysNote.rawText.split("|").map { it.trim() }.filter { it.isNotBlank() }.toMutableSet()
                if (existingLabels.remove(cleanLabel)) {
                    if (existingLabels.isEmpty()) {
                        repository.deleteById(sysNote.id)
                    } else {
                        repository.update(sysNote.copy(
                            rawText = existingLabels.joinToString("|"),
                            timestamp = platformNowMillis()
                        ))
                    }
                }
            }

            labelRepository.deleteLabel(cleanLabel)

            if (cleanLabel in _selectedLabels.value) {
                _selectedLabels.value = _selectedLabels.value - cleanLabel
            }
        }
    }

    // ============================================================
    // App update
    // ============================================================

    fun checkForAppUpdate(currentVersion: String) {
        if (_latestRelease.value != null) return
        viewModelScope.launch(ioDispatcher) {
            try {
                val release = ProviderHttp.githubLatestRelease()
                if (isVersionGreater(release.tag_name, currentVersion)) {
                    _latestRelease.value = release
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    private fun isVersionGreater(latest: String, current: String): Boolean {
        val l = latest.replace("v", "").replace("V", "").split(".").map { it.toIntOrNull() ?: 0 }
        val c = current.replace("v", "").replace("V", "").split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(l.size, c.size)) {
            val lVal = l.getOrNull(i) ?: 0
            val cVal = c.getOrNull(i) ?: 0
            if (lVal > cVal) return true
            if (lVal < cVal) return false
        }
        return false
    }

    fun dismissUpdateNotification() {
        _latestRelease.value = null
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // ============================================================
    // Trash / Undo / Bulk ops
    // ============================================================

    private val _recentlyDeleted = MutableStateFlow<List<NoteEntity>>(emptyList())
    val recentlyDeleted: StateFlow<List<NoteEntity>> = _recentlyDeleted.asStateFlow()

    fun deleteMultiple(ids: Set<Int>) {
        viewModelScope.launch {
            val notesToTrash = ids.mapNotNull { repository.getNoteById(it) }
            _recentlyDeleted.value = notesToTrash
            notesToTrash.forEach { repository.update(it.copy(isTrashed = true)) }
        }
    }

    fun undoDelete() {
        viewModelScope.launch {
            _recentlyDeleted.value.forEach { note ->
                repository.update(note.copy(isTrashed = false))
            }
            _recentlyDeleted.value = emptyList()
        }
    }

    fun clearRecentlyDeleted() {
        _recentlyDeleted.value = emptyList()
    }

    fun restoreMultipleFromTrash(ids: Set<Int>) {
        viewModelScope.launch {
            ids.forEach { id ->
                val note = repository.getNoteById(id)
                if (note != null) repository.update(note.copy(isTrashed = false))
            }
        }
    }

    fun deletePermanentlyMultiple(ids: Set<Int>) {
        viewModelScope.launch {
            ids.forEach { id -> repository.deleteById(id) }
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrash()
        }
    }

    fun cloneMultiple(ids: Set<Int>) {
        viewModelScope.launch {
            ids.forEach { id ->
                val note = repository.getNoteById(id)
                if (note != null) {
                    // La copia es una nota nueva: su creación y modificación son ahora.
                    val now = platformNowMillis()
                    val clonedNote = note.copy(
                        id = 0,
                        title = "${note.title} (Copy)",
                        isPinned = false,
                        timestamp = now,
                        createdAt = now
                    )
                    repository.insert(clonedNote)
                }
            }
        }
    }

    fun togglePinMultiple(ids: Set<Int>, pinState: Boolean) {
        viewModelScope.launch {
            ids.forEach { id ->
                val note = repository.getNoteById(id)
                if (note != null) {
                    repository.update(note.copy(isPinned = pinState))
                }
            }
        }
    }

    fun importAudio(context: PlatformContext, uri: PlatformUri, onResult: (Int) -> Unit) {
        viewModelScope.launch(ioDispatcher) {
            try {
                val fileName = "Binot_Import_${platformNowMillis()}.mp3"
                val path = copyUriToCacheFile(context, uri, fileName)

                val note = NoteEntity(title = "Imported Audio", rawText = "", summary = null, audioPath = path)
                val id = repository.insert(note).toInt()
                launch(Dispatchers.Main) { onResult(id) }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    companion object {
        fun provideFactory(
            repository: NoteRepository,
            labelRepository: LabelRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { HistoryViewModel(repository, labelRepository) }
        }
    }
}

/**
 * Sanitiza el input del usuario para que sea un query válido de FTS4.
 *
 * FTS4 acepta prefix matching con `token*` directamente, sin comillas.
 * Los caracteres especiales (`-`, `:`, `(`, `)`, `"`) se filtran con el
 * split. Los tokens resultantes son solo letras/números/underscore.
 *
 * Ejemplos:
 *  - "hello world"     → "hello* world*"
 *  - "reunión, lunes!" → "reunión* lunes*"
 *  - "a-b"             → "a* b*"
 *  - "!!!"             → "" (el caller lo trata como query vacío → allNotes)
 */
private fun sanitizeFtsQuery(input: String): String {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return ""
    return trimmed
        .split(Regex("[^\\p{L}\\p{N}_]+"))
        .filter { it.isNotBlank() }
        .joinToString(" ") { "$it*" }
}