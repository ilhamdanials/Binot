package com.obinot.app

import com.obinot.app.data.SettingsRepository
import kotlinx.coroutines.flow.first

/**
 * Swift-facing bridge (5c-3).
 *
 * SKIE turns these `suspend fun`s into real Swift `async` functions
 * (`try await IosAppBridge.shared.readGeminiKey()`), callable from any thread
 * with cancellation. Backed by the shared `SettingsRepository` (DataStore) so
 * the native SwiftUI Settings screen and the Android app persist the same keys.
 *
 * Kept deliberately free of Compose/StateFlow properties: per SKIE's rules a
 * StateFlow is only strongly typed in Swift when returned by a top-level
 * function, so suspend read/write functions are the simplest safe contract.
 */
object IosAppBridge {
    private val container: IosAppContainer by lazy { IosAppContainer() }
    private val settings: SettingsRepository get() = container.settingsRepository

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
}
