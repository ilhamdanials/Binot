package com.obinot.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {

    companion object {
        val USER_NAME_KEY = stringPreferencesKey("user_name")

        // --- API KEYS (listas, separadas por \n) ---
        // A partir de 2.2 soportamos rotación: cada provider puede tener
        // hasta N keys. La primera es la "principal". Las listas se serializan
        // como strings con separator \n (las API keys no contienen \n).
        val GEMINI_API_KEYS = stringPreferencesKey("gemini_api_keys")
        val GROQ_API_KEYS = stringPreferencesKey("groq_api_keys")

        // --- API KEYS (singular, retrocompat con <=2.1.1) ---
        // Se leen si las listas nuevas no existen. Se limpian cuando el user
        // guarda algo con la UI nueva (evita duplicaciones).
        val API_KEY = stringPreferencesKey("api_key")
        val GROQ_API_KEY = stringPreferencesKey("groq_api_key")

        // --- KEY ROTATION (Release 2) ---
        val KEY_ROTATION_ENABLED = booleanPreferencesKey("key_rotation_enabled")
        // Alpha unlock: permite más de 3 keys por provider (hasta 6).
        val ALPHA_UNLOCKED = booleanPreferencesKey("alpha_unlocked")


        // --- GLOBAL AI PREFERENCES ---
        val THEME_MODE_KEY = intPreferencesKey("theme_mode")
        val RECORD_MODE_KEY = intPreferencesKey("record_mode")
        val AI_PROVIDER_KEY = intPreferencesKey("ai_provider")

        val AI_LANGUAGE_KEY = stringPreferencesKey("ai_language")
        val AI_TASK_KEY = intPreferencesKey("ai_task")
        val AI_FORMAT_KEY = intPreferencesKey("ai_format")
        val BACKGROUND_RECORDING_KEY = booleanPreferencesKey("background_recording_enabled")

        val LIVE_TRANSCRIPT_KEY = booleanPreferencesKey("live_transcript_enabled")

        val AUTO_COMPRESSION_MODE_KEY = intPreferencesKey("auto_compression_mode")

        val MIX_COUNTER_KEY = intPreferencesKey("mix_counter")

        val BLUR_ENABLED_KEY = booleanPreferencesKey("frosted_blur_enabled")

        val NATIVE_PICKER_KEY = booleanPreferencesKey("native_audio_picker_enabled")
        val NATIVE_PICKER_MIGRATED_KEY = booleanPreferencesKey("native_picker_migrated")

        val COLOR_STYLE_KEY = intPreferencesKey("color_style")
        val DUO_MODE_MIGRATION_PROMPTED_KEY = booleanPreferencesKey("duo_mode_migration_prompted")

        /** Ruta local app-internal de la foto de perfil (filesDir/avatar.jpg). */
        val PROFILE_AVATAR_PATH_KEY = stringPreferencesKey("profile_avatar_path")

        /** Default nuevo (fresh installs): Duo Mode, último índice del enum ColorStyle. */
        const val COLOR_STYLE_DUO_MODE = 7

        /** Default histórico previo a Duo Mode (Tonal Spot), usado para "Keep Current Theme". */
        const val COLOR_STYLE_LEGACY_DEFAULT = 0

        val APP_LANGUAGE_KEY = stringPreferencesKey("app_language")

        val AUTO_PROCESS_KEY = booleanPreferencesKey("auto_process_enabled")

        /** Muestra un carrusel opcional de imágenes de Wikipedia al final de la nota. */
        val NOTE_IMAGES_ENABLED_KEY = booleanPreferencesKey("note_images_enabled")

        val READING_FONT_KEY = intPreferencesKey("reading_font")

        val AI_CHAT_TOOLTIP_SHOWN_KEY = booleanPreferencesKey("ai_chat_tooltip_shown")

        val BINOT_TAB_PERMISSION_PROMPTED_KEY = booleanPreferencesKey("binot_tab_permission_prompted")

        /** Separator para serializar listas de API keys en DataStore. */
        private const val KEY_LIST_SEPARATOR = "\n"

        /**
         * Valor especial para el idioma de procesamiento IA: usar el del
         * sistema en el momento de la request. El nombre se resuelve al
         * idioma soportado más cercano (ISO code → nombre). Va acá como
         * constante pública para que el ViewModel y la UI lo usen sin
         * duplicar el literal.
         */
        const val AI_LANGUAGE_SYSTEM = "System"

        /** Convierte una lista de keys a string para persistir. */
        fun joinKeys(keys: List<String>): String =
            keys.map { it.trim() }.filter { it.isNotBlank() }
                .joinToString(KEY_LIST_SEPARATOR)

        /** Convierte un string persistido a lista de keys. */
        fun splitKeys(stored: String?): List<String> =
            stored?.split(KEY_LIST_SEPARATOR)
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?: emptyList()

        /**
         * Resuelve el valor almacenado al nombre de idioma real que se manda
         * al modelo. Si el valor es AI_LANGUAGE_SYSTEM, mapea el locale del
         * sistema a un idioma soportado. Ej: es-PA → "Spanish", pt-BR →
         * "Portuguese", de-AT → "German". Si el idioma del sistema no está
         * en la lista soportada, cae a English.
         */
        fun resolveAiLanguage(stored: String): String {
            if (stored != AI_LANGUAGE_SYSTEM) return stored
            val iso = java.util.Locale.getDefault().language.lowercase()
            return ISO_TO_AI_LANGUAGE[iso] ?: "English"
        }

        private val ISO_TO_AI_LANGUAGE = mapOf(
            "en" to "English",
            "es" to "Spanish",
            "de" to "German",
            "fr" to "French",
            "pt" to "Portuguese",
            "it" to "Italian",
            "ja" to "Japanese",
            "ko" to "Korean",
            "zh" to "Chinese (Simplified)",
            "ar" to "Arabic",
            "ru" to "Russian",
            "hi" to "Hindi",
            "bn" to "Bengali",
            "ur" to "Urdu",
            "tr" to "Turkish",
            "vi" to "Vietnamese",
            "th" to "Thai",
            "nl" to "Dutch",
            "pl" to "Polish",
            "sv" to "Swedish",
            "ms" to "Malay",
            "id" to "Indonesia"
        )
    }

    // ============================================================
    // API KEYS (nuevas, listas)
    // ============================================================

    /**
     * Lista completa de API keys de Gemini. Retrocompat: si la lista nueva
     * no existe pero la key singular vieja sí, la devuelve como lista de 1.
     */
    val geminiApiKeysFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val fromList = splitKeys(prefs[GEMINI_API_KEYS])
        if (fromList.isNotEmpty()) fromList
        else prefs[API_KEY]?.takeIf { it.isNotBlank() }?.let { listOf(it) } ?: emptyList()
    }

    val groqApiKeysFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val fromList = splitKeys(prefs[GROQ_API_KEYS])
        if (fromList.isNotEmpty()) fromList
        else prefs[GROQ_API_KEY]?.takeIf { it.isNotBlank() }?.let { listOf(it) } ?: emptyList()
    }

    // --- Retrocompat: singular flows. Devuelven la primera key, o "". ---

    val geminiApiKeyFlow: Flow<String> = geminiApiKeysFlow.map { it.firstOrNull() ?: "" }
    val groqApiKeyFlow: Flow<String> = groqApiKeysFlow.map { it.firstOrNull() ?: "" }

    // ============================================================
    // Otros flows
    // ============================================================

    val userNameFlow: Flow<String> = context.dataStore.data.map { it[USER_NAME_KEY] ?: "" }
    val themeModeFlow: Flow<Int> = context.dataStore.data.map { it[THEME_MODE_KEY] ?: 0 }
    val recordModeFlow: Flow<Int> = context.dataStore.data.map { it[RECORD_MODE_KEY] ?: 0 }
    // 0 = Gemini, 1 = Groq, 2 = Dynamic. Migración: el viejo 2 (NVIDIA) y el
    // viejo 3 (Dynamic) pasan a 2.
    val aiProviderFlow: Flow<Int> = context.dataStore.data.map {
        when (val p = it[AI_PROVIDER_KEY] ?: 0) { 2, 3 -> 2; else -> p.coerceIn(0, 2) }
    }
    val backgroundRecordingFlow: Flow<Boolean> = context.dataStore.data.map { it[BACKGROUND_RECORDING_KEY] ?: false }
    val liveTranscriptFlow: Flow<Boolean> = context.dataStore.data.map { it[LIVE_TRANSCRIPT_KEY] ?: false }

    val aiLanguageFlow: Flow<String> = context.dataStore.data.map { it[AI_LANGUAGE_KEY] ?: AI_LANGUAGE_SYSTEM }
    val aiTaskFlow: Flow<Int> = context.dataStore.data.map { it[AI_TASK_KEY] ?: 0 }
    val aiFormatFlow: Flow<Int> = context.dataStore.data.map { it[AI_FORMAT_KEY] ?: 0 }

    val autoCompressionModeFlow: Flow<Int> = context.dataStore.data.map { it[AUTO_COMPRESSION_MODE_KEY] ?: 1 }
    val mixCounterFlow: Flow<Int> = context.dataStore.data.map { it[MIX_COUNTER_KEY] ?: 0 }
    val colorStyleFlow: Flow<Int> = context.dataStore.data.map { it[COLOR_STYLE_KEY] ?: COLOR_STYLE_DUO_MODE }
    /** Valor realmente persistido (null si nunca eligió estilo). Para la migración a Duo Mode. */
    val storedColorStyleFlow: Flow<Int?> = context.dataStore.data.map { it[COLOR_STYLE_KEY] }
    val duoModeMigrationPromptedFlow: Flow<Boolean> = context.dataStore.data.map { it[DUO_MODE_MIGRATION_PROMPTED_KEY] ?: false }
    val appLanguageFlow: Flow<String> = context.dataStore.data.map { it[APP_LANGUAGE_KEY] ?: "device" }
    val autoProcessFlow: Flow<Boolean> = context.dataStore.data.map { it[AUTO_PROCESS_KEY] ?: true }
    val noteImagesEnabledFlow: Flow<Boolean> = context.dataStore.data.map { it[NOTE_IMAGES_ENABLED_KEY] ?: false }
    val readingFontFlow: Flow<Int> = context.dataStore.data.map { it[READING_FONT_KEY] ?: 0 }
    val profileAvatarPathFlow: Flow<String?> = context.dataStore.data.map { it[PROFILE_AVATAR_PATH_KEY] }

    // --- Key rotation flags ---
    val keyRotationEnabledFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_ROTATION_ENABLED] ?: false }
    val alphaUnlockedFlow: Flow<Boolean> = context.dataStore.data.map { it[ALPHA_UNLOCKED] ?: false }


    /**
     * Native picker: default ON desde 2.2. Para usuarios que actualizan desde
     * versiones anteriores, forzamos la activación una sola vez vía
     * NATIVE_PICKER_MIGRATED_KEY. Si el usuario después lo desactiva
     * manualmente (saveNativePicker), el flag queda seteado y respetamos su
     * elección.
     */
    val nativePickerFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        val migrated = prefs[NATIVE_PICKER_MIGRATED_KEY] ?: false
        if (!migrated) {
            true
        } else {
            prefs[NATIVE_PICKER_KEY] ?: true
        }
    }

    val aiChatTooltipShownFlow: Flow<Boolean> = context.dataStore.data.map { it[AI_CHAT_TOOLTIP_SHOWN_KEY] ?: false }
    val binotTabPermissionPromptedFlow: Flow<Boolean> = context.dataStore.data.map { it[BINOT_TAB_PERMISSION_PROMPTED_KEY] ?: false }

    // ============================================================
    // Setters — API keys (nuevos, listas)
    // ============================================================

    suspend fun saveGeminiApiKeys(keys: List<String>) {
        context.dataStore.edit { prefs ->
            prefs[GEMINI_API_KEYS] = joinKeys(keys)
            // Limpiamos la key singular vieja para evitar duplicaciones
            // cuando el user guarda desde la UI nueva.
            prefs.remove(API_KEY)
        }
    }

    suspend fun saveGroqApiKeys(keys: List<String>) {
        context.dataStore.edit { prefs ->
            prefs[GROQ_API_KEYS] = joinKeys(keys)
            prefs.remove(GROQ_API_KEY)
        }
    }

    // --- Retrocompat: los setters viejos guardan lista de 1. ---

    suspend fun saveGeminiApiKey(key: String) = saveGeminiApiKeys(listOf(key))
    suspend fun saveGroqApiKey(key: String) = saveGroqApiKeys(listOf(key))

    // ============================================================
    // Setters — key rotation
    // ============================================================

    suspend fun saveKeyRotationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_ROTATION_ENABLED] = enabled }
    }

    suspend fun saveAlphaUnlocked(enabled: Boolean) {
        context.dataStore.edit { it[ALPHA_UNLOCKED] = enabled }
    }

    // ============================================================
    // Setters — resto
    // ============================================================

    suspend fun saveUserName(name: String) {
        context.dataStore.edit { it[USER_NAME_KEY] = name }
    }

    suspend fun saveProfileAvatarPath(path: String?) {
        context.dataStore.edit { prefs ->
            if (path.isNullOrBlank()) prefs.remove(PROFILE_AVATAR_PATH_KEY)
            else prefs[PROFILE_AVATAR_PATH_KEY] = path
        }
    }

    suspend fun saveThemeMode(mode: Int) {
        context.dataStore.edit { it[THEME_MODE_KEY] = mode }
    }

    suspend fun saveRecordMode(mode: Int) {
        context.dataStore.edit { it[RECORD_MODE_KEY] = mode }
    }

    suspend fun saveAiProvider(provider: Int) {
        context.dataStore.edit { it[AI_PROVIDER_KEY] = provider.coerceIn(0, 2) }
    }

    suspend fun saveAiLanguage(language: String) {
        context.dataStore.edit { it[AI_LANGUAGE_KEY] = language }
    }

    suspend fun saveAiTask(task: Int) {
        context.dataStore.edit { it[AI_TASK_KEY] = task }
    }

    suspend fun saveAiFormat(format: Int) {
        context.dataStore.edit { it[AI_FORMAT_KEY] = format }
    }

    suspend fun saveBackgroundRecording(enabled: Boolean) {
        context.dataStore.edit { it[BACKGROUND_RECORDING_KEY] = enabled }
    }

    suspend fun saveLiveTranscript(enabled: Boolean) {
        context.dataStore.edit { it[LIVE_TRANSCRIPT_KEY] = enabled }
    }

    suspend fun saveAutoCompressionMode(mode: Int) {
        context.dataStore.edit { it[AUTO_COMPRESSION_MODE_KEY] = mode.coerceIn(0, 2) }
    }

    /**
     * Persiste la elección del native picker y marca la migración como hecha.
     */
    suspend fun saveNativePicker(enabled: Boolean) {
        context.dataStore.edit {
            it[NATIVE_PICKER_KEY] = enabled
            it[NATIVE_PICKER_MIGRATED_KEY] = true
        }
    }

    /**
     * Migración one-time: activa el native picker para todos los usuarios
     * existentes. Idempotente.
     */
    suspend fun migrateNativePickerIfNeeded() {
        context.dataStore.edit { prefs ->
            val alreadyMigrated = prefs[NATIVE_PICKER_MIGRATED_KEY] ?: false
            if (!alreadyMigrated) {
                prefs[NATIVE_PICKER_KEY] = true
                prefs[NATIVE_PICKER_MIGRATED_KEY] = true
            }
        }
    }

    suspend fun saveColorStyle(style: Int) {
        context.dataStore.edit { it[COLOR_STYLE_KEY] = style.coerceIn(0, COLOR_STYLE_DUO_MODE) }
    }

    /**
     * Onboarding de usuario nuevo: guarda el nombre y marca la migración a Duo
     * Mode como resuelta en una sola transacción (evita que el modal de
     * migración aparezca para usuarios recién instalados).
     */
    suspend fun saveUserNameAndMarkDuoMigrationPrompted(name: String) {
        context.dataStore.edit { prefs ->
            prefs[USER_NAME_KEY] = name
            prefs[DUO_MODE_MIGRATION_PROMPTED_KEY] = true
        }
    }

    /**
     * Resuelve la elección única de tema para usuarios existentes:
     * - switchToDuo = true: persiste Duo Mode (índice 7).
     * - switchToDuo = false: conserva el estilo guardado; si nunca hubo uno,
     *   persiste el default histórico (Tonal Spot, índice 0).
     */
    suspend fun completeDuoModeMigration(switchToDuo: Boolean) {
        context.dataStore.edit { prefs ->
            if (switchToDuo) {
                prefs[COLOR_STYLE_KEY] = COLOR_STYLE_DUO_MODE
            } else if (prefs[COLOR_STYLE_KEY] == null) {
                prefs[COLOR_STYLE_KEY] = COLOR_STYLE_LEGACY_DEFAULT
            }
            prefs[DUO_MODE_MIGRATION_PROMPTED_KEY] = true
        }
    }

    suspend fun incrementMixCounter(): Int {
        var result = 0
        context.dataStore.edit { prefs ->
            result = ((prefs[MIX_COUNTER_KEY] ?: 0) + 1) % 1000
            prefs[MIX_COUNTER_KEY] = result
        }
        return result
    }

    suspend fun resetMixCounter() {
        context.dataStore.edit { it[MIX_COUNTER_KEY] = 0 }
    }

    val blurEnabledFlow: Flow<Boolean> = context.dataStore.data.map { it[BLUR_ENABLED_KEY] ?: true }

    suspend fun saveBlurEnabled(enabled: Boolean) {
        context.dataStore.edit { it[BLUR_ENABLED_KEY] = enabled }
    }

    suspend fun saveAppLanguage(lang: String) {
        context.dataStore.edit { it[APP_LANGUAGE_KEY] = lang }
    }

    suspend fun saveAutoProcess(enabled: Boolean) {
        context.dataStore.edit { it[AUTO_PROCESS_KEY] = enabled }
    }

    suspend fun saveNoteImagesEnabled(enabled: Boolean) {
        context.dataStore.edit { it[NOTE_IMAGES_ENABLED_KEY] = enabled }
    }

    suspend fun saveReadingFont(mode: Int) {
        context.dataStore.edit { it[READING_FONT_KEY] = mode.coerceIn(0, 2) }
    }

    suspend fun saveAiChatTooltipShown(shown: Boolean) {
        context.dataStore.edit { it[AI_CHAT_TOOLTIP_SHOWN_KEY] = shown }
    }

    suspend fun saveBinotTabPermissionPrompted(shown: Boolean) {
        context.dataStore.edit { it[BINOT_TAB_PERMISSION_PROMPTED_KEY] = shown }
    }
}