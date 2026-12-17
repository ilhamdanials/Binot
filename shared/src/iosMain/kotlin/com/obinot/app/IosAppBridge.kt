package com.obinot.app

import com.obinot.app.data.NoteEntity
import com.obinot.app.data.SettingsRepository
import com.obinot.app.data.platformNowMillis
import com.obinot.app.platform.IosNoteImporter
import com.obinot.app.platform.IosPlatformContext
import com.obinot.app.platform.IosPlatformUri
import com.obinot.app.platform.audioRecordsDirPath
import com.obinot.app.platform.iosCopyFile
import com.obinot.core.data.AudioMarkers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

/**
 * Swift-facing bridge.
 *
 * SKIE turns these `suspend fun`s into real Swift `async` functions
 * (`try await IosAppBridge.shared.readGeminiKey()`), callable from any thread
 * with cancellation. Backed by the shared `SettingsRepository` (DataStore) so
 * the native SwiftUI Settings screen and the Android app persist the same keys.
 *
 * [openNoteRequest] is an internal (not Swift-exported) signal consumed by the
 * Compose navigation host to open the Result screen for a freshly imported note.
 */
object IosAppBridge {
    private val container: IosAppContainer get() = sharedIosContainer
    private val settings: SettingsRepository get() = container.settingsRepository

    internal val openNoteRequest = MutableStateFlow<Int?>(null)
    internal val themeModeEvent = MutableStateFlow<Int?>(null)
    internal val colorStyleEvent = MutableStateFlow<Int?>(null)

    /** Immediate (non-suspending) theme updates for SwiftUI → Compose reactivity. */
    fun setThemeModeEvent(mode: Int) {
        themeModeEvent.value = mode
    }

    fun setColorStyleEvent(style: Int) {
        colorStyleEvent.value = style
    }

    suspend fun readGeminiKey(): String = settings.geminiApiKeyFlow.first()
    suspend fun readGroqKey(): String = settings.groqApiKeyFlow.first()
    suspend fun readAiProvider(): Int = settings.aiProviderFlow.first()
    suspend fun readAiLanguage(): String = settings.aiLanguageFlow.first()
    suspend fun readBlurEnabled(): Boolean = settings.blurEnabledFlow.first()
    suspend fun readColorStyle(): Int = settings.colorStyleFlow.first()
    suspend fun readThemeMode(): Int = settings.themeModeFlow.first()
    suspend fun readUserName(): String = settings.userNameFlow.first()
    suspend fun readAppLanguage(): String = settings.appLanguageFlow.first()

    suspend fun saveGeminiKey(key: String) = settings.saveGeminiApiKey(key)
    suspend fun saveGroqKey(key: String) = settings.saveGroqApiKey(key)
    suspend fun saveAiProvider(provider: Int) = settings.saveAiProvider(provider)
    suspend fun saveAiLanguage(language: String) = settings.saveAiLanguage(language)
    suspend fun saveBlurEnabled(enabled: Boolean) = settings.saveBlurEnabled(enabled)
    suspend fun saveColorStyle(style: Int) = settings.saveColorStyle(style)
    suspend fun saveThemeMode(mode: Int) = settings.saveThemeMode(mode)
    suspend fun saveUserName(name: String) = settings.saveUserName(name)
    suspend fun saveAppLanguage(lang: String) = settings.saveAppLanguage(lang)

    /** Empties the notes table (Settings → "Borrar todas las notas"). */
    suspend fun deleteAllNotes() = container.noteRepository.deleteAllNotes()

    /**
     * Copies a finished recording (`filePath` in the app's temp dir) into
     * `Documents/audio_records`, inserts a pending-transcription note and asks
     * Compose to open it. Returns the new note id, or null when the import failed.
     */
    suspend fun importRecording(filePath: String): Int? {
        return try {
            val dir = audioRecordsDirPath(IosPlatformContext)
            val dest = "$dir/RECORD_${platformNowMillis()}.m4a"
            if (!iosCopyFile(filePath, dest)) return null
            val note = NoteEntity(
                title = "",
                rawText = AudioMarkers.PENDING_TRANSCRIPTION,
                summary = null,
                audioPath = dest
            )
            val id = container.noteRepository.insert(note).toInt()
            openNoteRequest.value = id
            id
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Imports a `.binot` archive (or a plain audio file) opened from the Files
     * app. Returns the new note id and requests Compose to open it.
     */
    suspend fun importBinotFile(filePath: String): Int? {
        return try {
            val id = IosNoteImporter.importFile(
                uri = IosPlatformUri(filePath),
                repository = container.noteRepository,
                labelRepository = container.labelRepository
            )
            if (id != null) openNoteRequest.value = id
            id
        } catch (_: Exception) {
            null
        }
    }

    /** Clears the pending "open note" request after Compose handled it. */
    fun consumeOpenNoteRequest() {
        openNoteRequest.value = null
    }
}
