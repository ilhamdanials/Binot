package com.obinot.app

import com.obinot.app.platform.IosNoteImporter
import com.obinot.app.platform.IosPlatformUri
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Thin Swift-facing bridge for the few things UIKit still handles: incoming
 * `.binot` / audio documents opened from the Files app.
 *
 * [openNoteRequest] is internal (not Swift-exported): the Compose navigation
 * host consumes it to open the Result screen for the imported note.
 */
object IosAppBridge {
    private val container: IosAppContainer get() = sharedIosContainer

    internal val openNoteRequest = MutableStateFlow<Int?>(null)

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
