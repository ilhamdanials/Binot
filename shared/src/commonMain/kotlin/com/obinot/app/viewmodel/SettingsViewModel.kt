package com.obinot.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.obinot.app.data.LabelEntity
import com.obinot.app.data.LabelRepository
import com.obinot.app.data.NoteEntity
import com.obinot.app.data.NoteRepository
import com.obinot.app.data.SettingsRepository
import com.obinot.app.data.providers.ProviderHttp
import com.obinot.app.platform.PlatformContext
import com.obinot.app.platform.PlatformUri
import com.obinot.app.platform.appStrings
import com.obinot.app.platform.deleteAvatarFile
import com.obinot.app.platform.downloadApk
import com.obinot.app.platform.promptInstallApk
import com.obinot.app.platform.readBackupArchive
import com.obinot.app.platform.requiredPermissionsAfterRestore
import com.obinot.app.platform.saveAvatarFromUri
import com.obinot.app.platform.writeBackupZip
import com.obinot.app.platform.writeLegacyBackupZip
import io.ktor.client.plugins.ResponseException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import com.obinot.app.platform.ioDispatcher

enum class UpdateState { Idle, Checking, Available, Downloading, Downloaded, Error }

/**
 * Resultado de importar un backup.
 *
 * [message] es el texto a mostrar en el snackbar (éxito o error).
 * [permissionsToRequest] son los permisos del sistema que hay que pedirle
 * al usuario porque el backup ACTIVÓ una feature que los necesita. Ej: si
 * el backup tenía background recording activado, hace falta
 * POST_NOTIFICATIONS para que el foreground service sea visible.
 *
 * El launcher de permisos vive en el composable (Activity-scoped), no acá,
 * por eso el ViewModel devuelve la lista y el composable la ejecuta.
 */
data class ImportResult(
    val message: String,
    val permissionsToRequest: List<String> = emptyList()
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val noteRepository: NoteRepository,
    private val labelRepository: LabelRepository
) : ViewModel() {

    private val _isDataLoaded = MutableStateFlow(false)
    val isDataLoaded: StateFlow<Boolean> = _isDataLoaded.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.userNameFlow.first()
            settingsRepository.duoModeMigrationPromptedFlow.first()
            _isDataLoaded.value = true
        }
    }

    val userName: StateFlow<String> = settingsRepository.userNameFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    val apiKey: StateFlow<String> = settingsRepository.geminiApiKeyFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    val groqApiKey: StateFlow<String> = settingsRepository.groqApiKeyFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    val geminiApiKeys: StateFlow<List<String>> = settingsRepository.geminiApiKeysFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val groqApiKeys: StateFlow<List<String>> = settingsRepository.groqApiKeysFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val keyRotationEnabled: StateFlow<Boolean> = settingsRepository.keyRotationEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val alphaUnlocked: StateFlow<Boolean> = settingsRepository.alphaUnlockedFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val blurEnabled: StateFlow<Boolean> = settingsRepository.blurEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val readingFont: StateFlow<Int> = settingsRepository.readingFontFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val profileAvatarPath: StateFlow<String?> = settingsRepository.profileAvatarPathFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val themeMode: StateFlow<Int> = settingsRepository.themeModeFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val recordMode: StateFlow<Int> = settingsRepository.recordModeFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val aiProvider: StateFlow<Int> = settingsRepository.aiProviderFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val aiLanguage: StateFlow<String> = settingsRepository.aiLanguageFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "English"
    )

    val aiTask: StateFlow<Int> = settingsRepository.aiTaskFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val aiFormat: StateFlow<Int> = settingsRepository.aiFormatFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val backgroundRecordingEnabled: StateFlow<Boolean> = settingsRepository.backgroundRecordingFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val liveTranscriptEnabled: StateFlow<Boolean> = settingsRepository.liveTranscriptFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val autoCompressionMode: StateFlow<Int> = settingsRepository.autoCompressionModeFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 1
    )

    val colorStyle: StateFlow<Int> = settingsRepository.colorStyleFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsRepository.COLOR_STYLE_DUO_MODE
    )

    /** Estilo realmente guardado por el usuario (null = nunca eligió; default histórico). */
    val storedColorStyle: StateFlow<Int?> = settingsRepository.storedColorStyleFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null
    )

    val duoModeMigrationPrompted: StateFlow<Boolean> = settingsRepository.duoModeMigrationPromptedFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    val nativePickerEnabled: StateFlow<Boolean> = settingsRepository.nativePickerFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val appLanguage: StateFlow<String> = settingsRepository.appLanguageFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "device"
    )

    val autoProcessEnabled: StateFlow<Boolean> = settingsRepository.autoProcessFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val noteImagesEnabled: StateFlow<Boolean> = settingsRepository.noteImagesEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    private val _updateState = MutableStateFlow(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val _downloadProgress = MutableStateFlow(0)
    val downloadProgress: StateFlow<Int> = _downloadProgress.asStateFlow()

    private val _latestVersionStr = MutableStateFlow("")
    val latestVersionStr: StateFlow<String> = _latestVersionStr.asStateFlow()

    private var apkDownloadUrl: String? = null
    private var downloadedApkUri: PlatformUri? = null

    fun saveUserName(name: String) {
        viewModelScope.launch { settingsRepository.saveUserName(name) }
    }

    /** Copia la imagen elegida con el Photo Picker a filesDir/avatar.jpg (offline, sin permisos). */
    fun saveProfileAvatar(context: PlatformContext, uri: PlatformUri) {
        viewModelScope.launch(ioDispatcher) {
            try {
                val path = saveAvatarFromUri(context, uri)
                if (path != null) {
                    settingsRepository.saveProfileAvatarPath(path)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun clearProfileAvatar(context: PlatformContext) {
        viewModelScope.launch(ioDispatcher) {
            deleteAvatarFile(context)
            settingsRepository.saveProfileAvatarPath(null)
        }
    }

    /** Onboarding completo (usuario nuevo): nombre + migración a Duo ya resuelta. */
    fun completeOnboardingUserName(name: String) {
        viewModelScope.launch { settingsRepository.saveUserNameAndMarkDuoMigrationPrompted(name) }
    }

    /** Elección única del modal de bienvenida a Duo Mode para usuarios existentes. */
    fun completeDuoModeMigration(switchToDuo: Boolean) {
        viewModelScope.launch { settingsRepository.completeDuoModeMigration(switchToDuo) }
    }

    fun saveApiKey(key: String) {
        viewModelScope.launch { settingsRepository.saveGeminiApiKey(key) }
    }

    fun saveGroqApiKey(key: String) {
        viewModelScope.launch { settingsRepository.saveGroqApiKey(key) }
    }

    fun saveGeminiApiKeys(keys: List<String>) {
        viewModelScope.launch { settingsRepository.saveGeminiApiKeys(keys) }
    }

    fun saveGroqApiKeys(keys: List<String>) {
        viewModelScope.launch { settingsRepository.saveGroqApiKeys(keys) }
    }

    fun saveKeyRotationEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.saveKeyRotationEnabled(enabled) }
    }

    fun saveAlphaUnlocked(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.saveAlphaUnlocked(enabled) }
    }

    fun saveBlurEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.saveBlurEnabled(enabled) }
    }

    fun saveThemeMode(mode: Int) {
        viewModelScope.launch { settingsRepository.saveThemeMode(mode) }
    }

    fun saveRecordMode(mode: Int) {
        viewModelScope.launch { settingsRepository.saveRecordMode(mode) }
    }

    fun saveAiProvider(provider: Int) {
        viewModelScope.launch { settingsRepository.saveAiProvider(provider) }
    }

    fun saveBackgroundRecording(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.saveBackgroundRecording(enabled) }
    }

    fun saveLiveTranscript(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.saveLiveTranscript(enabled) }
    }

    fun saveAiLanguage(language: String) {
        viewModelScope.launch { settingsRepository.saveAiLanguage(language) }
    }

    fun saveAiTask(task: Int) {
        viewModelScope.launch { settingsRepository.saveAiTask(task) }
    }

    fun saveAiFormat(format: Int) {
        viewModelScope.launch { settingsRepository.saveAiFormat(format) }
    }

    fun saveAutoCompressionMode(mode: Int) {
        viewModelScope.launch { settingsRepository.saveAutoCompressionMode(mode) }
    }

    fun saveNativePicker(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.saveNativePicker(enabled) }
    }

    fun saveColorStyle(style: Int) {
        viewModelScope.launch { settingsRepository.saveColorStyle(style) }
    }

    fun saveAppLanguage(lang: String) {
        viewModelScope.launch { settingsRepository.saveAppLanguage(lang) }
    }

    fun saveReadingFont(mode: Int) {
        viewModelScope.launch { settingsRepository.saveReadingFont(mode) }
    }

    fun saveAutoProcess(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.saveAutoProcess(enabled) }
    }

    fun saveNoteImagesEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.saveNoteImagesEnabled(enabled) }
    }

    fun applyAiPreferencesToAllNotes(onResult: (String) -> Unit) {
        viewModelScope.launch(ioDispatcher) {
            try {
                noteRepository.resetAllSummaries()
                launch(Dispatchers.Main) { onResult("Preferences applied! Old AI results have been reset.") }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onResult("Failed to apply preferences: ${e.message}") }
            }
        }
    }

    fun exportBackup(context: PlatformContext, uri: PlatformUri, onResult: (String) -> Unit) {
        viewModelScope.launch(ioDispatcher) {
            val strings = appStrings(context)
            try {
                val notes = noteRepository.getAllNotesSync()
                val labels = labelRepository.getAllLabelsSync()

                val userName = settingsRepository.userNameFlow.first()
                val themeMode = settingsRepository.themeModeFlow.first()
                val recordMode = settingsRepository.recordModeFlow.first()
                val aiProvider = settingsRepository.aiProviderFlow.first()
                val aiLanguage = settingsRepository.aiLanguageFlow.first()
                val aiTask = settingsRepository.aiTaskFlow.first()
                val aiFormat = settingsRepository.aiFormatFlow.first()
                val autoCompressionMode = settingsRepository.autoCompressionModeFlow.first()
                val liveTranscript = settingsRepository.liveTranscriptFlow.first()
                val backgroundRecording = settingsRepository.backgroundRecordingFlow.first()
                val nativePicker = settingsRepository.nativePickerFlow.first()
                val colorStyle = settingsRepository.colorStyleFlow.first()

                val labelsJson = buildJsonObject {
                    put("version", BACKUP_FORMAT_VERSION)
                    putJsonArray("labels") {
                        labels.forEach { label ->
                            addJsonObject {
                                put("name", label.name)
                                put("colorHex", label.colorHex)
                            }
                        }
                    }
                }.toString()

                // Profile avatar image is stored locally only and intentionally
                // excluded from backups so .binotbak stays small.
                val settingsJson = buildJsonObject {
                    put("userName", userName)
                    put("themeMode", themeMode)
                    put("recordMode", recordMode)
                    put("aiProvider", aiProvider)
                    put("aiLanguage", aiLanguage)
                    put("aiTask", aiTask)
                    put("aiFormat", aiFormat)
                    put("autoCompressionMode", autoCompressionMode)
                    put("liveTranscriptEnabled", liveTranscript)
                    put("backgroundRecordingEnabled", backgroundRecording)
                    put("nativePickerEnabled", nativePicker)
                    put("colorStyle", colorStyle)
                }.toString()

                writeBackupZip(context, uri, notes, labelsJson, settingsJson, BACKUP_FORMAT_VERSION)
                launch(Dispatchers.Main) { onResult(strings.get("backup_successful")) }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onResult(strings.get("backup_failed", e.message ?: "")) }
            }
        }
    }

    fun exportBackupLegacy(context: PlatformContext, uri: PlatformUri, onResult: (String) -> Unit) {
        viewModelScope.launch(ioDispatcher) {
            val strings = appStrings(context)
            try {
                val notes = noteRepository.getAllNotesSync()
                writeLegacyBackupZip(context, uri, notes)
                launch(Dispatchers.Main) { onResult(strings.get("backup_legacy_successful")) }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onResult(strings.get("backup_legacy_failed", e.message ?: "")) }
            }
        }
    }

    fun importBackup(context: PlatformContext, uri: PlatformUri, onResult: (ImportResult) -> Unit) {
        viewModelScope.launch(ioDispatcher) {
            val strings = appStrings(context)
            try {
                val archive = readBackupArchive(context, uri)
                val notes = archive.notes
                if (notes == null) {
                    launch(Dispatchers.Main) { onResult(ImportResult(strings.get("restore_invalid"))) }
                    return@launch
                }

                val importedSettingsJson = archive.settingsJson
                if (importedSettingsJson != null) {
                    try {
                        applyImportedSettings(importedSettingsJson)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                val importedLabelsJson = archive.labelsJson
                if (importedLabelsJson != null) {
                    try {
                        applyImportedLabels(importedLabelsJson)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                val remappedNotes = notes.map { note ->
                    val audioFileName = note.audioPath
                    val finalAudioPath: String? = if (audioFileName != null) {
                        archive.audioPaths[audioFileName] ?: note.audioPath
                    } else {
                        null
                    }
                    note.copy(audioPath = finalAudioPath)
                }
                noteRepository.deleteAllNotes()
                noteRepository.insertNotes(remappedNotes)

                val isV2 = importedLabelsJson != null || importedSettingsJson != null
                val msg = if (isV2) {
                    strings.get("restore_successful")
                } else {
                    strings.get("restore_successful_legacy")
                }

                // Detectar qué permisos activó el backup. Se chequea acá
                // (después de aplicar los settings) porque las flows de
                // DataStore ya tienen los valores nuevos, así que podemos
                // leer el estado real post-restore sin parsear el JSON.
                val requiredPermissions = computeRequiredPermissionsAfterRestore()

                launch(Dispatchers.Main) {
                    onResult(ImportResult(msg, requiredPermissions))
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) {
                    onResult(ImportResult(strings.get("restore_failed", e.message ?: "")))
                }
            }
        }
    }

    /**
     * Devuelve los permisos del sistema que el backup acaba de activar y
     * que el user todavía no tiene concedidos.
     *
     * Puntos de extensión documentados:
     *   - POST_NOTIFICATIONS: activado por `backgroundRecordingEnabled = true`
     *     en API 33+. Sin esto el foreground service igual corre, pero el
     *     user no ve la notificación persistente y piensa que la grabación
     *     se detuvo.
     *
     * Cuando se agregue otra feature que necesite permiso, se suma acá.
     * El composable no necesita saber de esta lógica: solo itera la lista
     * que le devolvemos.
     */
    private suspend fun computeRequiredPermissionsAfterRestore(): List<String> {
        // Background recording usa un foreground service con notificación
        // persistente. En Android 13+ sin POST_NOTIFICATIONS el service
        // igual corre, pero la notificación no se muestra.
        val bgRecording = settingsRepository.backgroundRecordingFlow.first()
        return requiredPermissionsAfterRestore(bgRecording)
    }

    private suspend fun applyImportedSettings(settingsJson: String) {
        val obj = Json.parseToJsonElement(settingsJson) as? JsonObject ?: return
        fun str(name: String, def: String): String = (obj[name] as? JsonPrimitive)?.contentOrNull ?: def
        fun int(name: String, def: Int): Int = (obj[name] as? JsonPrimitive)?.intOrNull ?: def
        fun bool(name: String, def: Boolean): Boolean = (obj[name] as? JsonPrimitive)?.booleanOrNull ?: def
        if (obj.containsKey("userName")) settingsRepository.saveUserName(str("userName", ""))
        if (obj.containsKey("themeMode")) settingsRepository.saveThemeMode(int("themeMode", 0))
        if (obj.containsKey("recordMode")) settingsRepository.saveRecordMode(int("recordMode", 0))
        if (obj.containsKey("aiProvider")) settingsRepository.saveAiProvider(int("aiProvider", 0))
        if (obj.containsKey("aiLanguage")) settingsRepository.saveAiLanguage(str("aiLanguage", "English"))
        if (obj.containsKey("aiTask")) settingsRepository.saveAiTask(int("aiTask", 0))
        if (obj.containsKey("aiFormat")) settingsRepository.saveAiFormat(int("aiFormat", 0))
        if (obj.containsKey("autoCompressionMode")) settingsRepository.saveAutoCompressionMode(int("autoCompressionMode", 1))
        if (obj.containsKey("liveTranscriptEnabled")) settingsRepository.saveLiveTranscript(bool("liveTranscriptEnabled", false))
        if (obj.containsKey("backgroundRecordingEnabled")) settingsRepository.saveBackgroundRecording(bool("backgroundRecordingEnabled", false))
        if (obj.containsKey("nativePickerEnabled")) settingsRepository.saveNativePicker(bool("nativePickerEnabled", false))
        if (obj.containsKey("colorStyle")) settingsRepository.saveColorStyle(int("colorStyle", 0))
    }

    private suspend fun applyImportedLabels(labelsJson: String) {
        val obj = Json.parseToJsonElement(labelsJson) as? JsonObject ?: return
        val labelsArray = obj["labels"] as? JsonArray ?: return
        for (item in labelsArray) {
            val labelObj = item as? JsonObject ?: continue
            val name = ((labelObj["name"] as? JsonPrimitive)?.contentOrNull ?: "").trim()
            if (name.isBlank()) continue
            val hex = (labelObj["colorHex"] as? JsonPrimitive)?.contentOrNull ?: LabelEntity.DEFAULT_COLOR
            val existing = labelRepository.getLabel(name)
            if (existing == null) {
                labelRepository.createLabel(name, hex)
            } else {
                labelRepository.updateColor(name, hex)
            }
        }
    }

    fun checkForUpdate(context: PlatformContext, currentVersion: String) {
        val strings = appStrings(context)
        _updateState.value = UpdateState.Checking
        viewModelScope.launch(ioDispatcher) {
            try {
                val release = ProviderHttp.githubLatestRelease()
                _latestVersionStr.value = release.tag_name
                if (isVersionGreater(release.tag_name, currentVersion)) {
                    apkDownloadUrl = release.assets?.firstOrNull()?.browser_download_url
                    if (apkDownloadUrl != null) {
                        _updateState.value = UpdateState.Available
                    } else {
                        _latestVersionStr.value = strings.get("update_no_apk")
                        _updateState.value = UpdateState.Error
                    }
                } else {
                    delay(500)
                    _updateState.value = UpdateState.Idle
                }
            } catch (e: ResponseException) {
                val code = e.response.status.value
                e.printStackTrace()
                if (code == 403) _latestVersionStr.value = strings.get("update_server_limit")
                else if (code == 404) _latestVersionStr.value = strings.get("update_no_release")
                else _latestVersionStr.value = strings.get("update_http_error", code)
                _updateState.value = UpdateState.Error
            } catch (e: Exception) {
                e.printStackTrace()
                _latestVersionStr.value = strings.get("update_network_error")
                _updateState.value = UpdateState.Error
            }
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

    fun startDownload(context: PlatformContext) {
        val url = apkDownloadUrl ?: return
        _updateState.value = UpdateState.Downloading
        _downloadProgress.value = 0
        val version = _latestVersionStr.value
        viewModelScope.launch(ioDispatcher) {
            val strings = appStrings(context)
            downloadApk(
                context = context,
                url = url,
                version = version,
                onProgress = { percent -> _downloadProgress.value = percent },
                onCompleted = { uri ->
                    _downloadProgress.value = 100
                    downloadedApkUri = uri
                    _updateState.value = UpdateState.Downloaded
                    promptInstall(context, uri)
                },
                onFailed = {
                    _latestVersionStr.value = strings.get("update_download_failed")
                    _updateState.value = UpdateState.Error
                }
            )
        }
    }

    fun promptInstall(context: PlatformContext, uri: PlatformUri? = downloadedApkUri) {
        if (uri == null) return
        val ok = promptInstallApk(context, uri)
        if (!ok) {
            _latestVersionStr.value = appStrings(context).get("update_install_failed")
            _updateState.value = UpdateState.Error
        }
    }

    companion object {
        private const val BACKUP_FORMAT_VERSION = 2

        fun provideFactory(
            settingsRepository: SettingsRepository,
            noteRepository: NoteRepository,
            labelRepository: LabelRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SettingsViewModel(settingsRepository, noteRepository, labelRepository)
            }
        }
    }
}