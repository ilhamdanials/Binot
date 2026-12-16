package com.obinot.app.viewmodel

import android.app.DownloadManager
import android.content.Context
import android.os.Build
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.obinot.core.R
import com.obinot.app.data.LabelEntity
import com.obinot.app.data.LabelRepository
import com.obinot.app.data.NoteEntity
import com.obinot.app.data.NoteRepository
import com.obinot.app.data.providers.ProviderHttp
import com.obinot.app.data.SettingsRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import io.ktor.client.plugins.ResponseException
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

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
    private var downloadedApkUri: Uri? = null

    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val notesListType = Types.newParameterizedType(List::class.java, NoteEntity::class.java)
    private val notesAdapter = moshi.adapter<List<NoteEntity>>(notesListType)

    fun saveUserName(name: String) {
        viewModelScope.launch { settingsRepository.saveUserName(name) }
    }

    /** Copia la imagen elegida con el Photo Picker a filesDir/avatar.jpg (offline, sin permisos). */
    fun saveProfileAvatar(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val dest = File(appContext.filesDir, "avatar.jpg")
                val tmp = File(appContext.filesDir, "avatar_tmp.jpg")
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    tmp.outputStream().use { output -> input.copyTo(output) }
                } ?: return@launch
                if (tmp.exists() && tmp.length() > 0) {
                    if (dest.exists()) dest.delete()
                    if (!tmp.renameTo(dest)) {
                        tmp.copyTo(dest, overwrite = true)
                        tmp.delete()
                    }
                    settingsRepository.saveProfileAvatarPath(dest.absolutePath)
                } else {
                    tmp.delete()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun clearProfileAvatar(context: Context) {
        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            try {
                File(appContext.filesDir, "avatar.jpg").delete()
            } catch (_: Exception) { }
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
        viewModelScope.launch(Dispatchers.IO) {
            try {
                noteRepository.resetAllSummaries()
                launch(Dispatchers.Main) { onResult("Preferences applied! Old AI results have been reset.") }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onResult("Failed to apply preferences: ${e.message}") }
            }
        }
    }

    fun exportBackup(context: Context, uri: Uri, onResult: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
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

                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    ZipOutputStream(outputStream).use { zos ->
                        val notesForJson: List<NoteEntity> = notes.map { note ->
                            val audioPath: String? = note.audioPath
                            val audioFileName: String? = if (audioPath != null) File(audioPath).name else null
                            note.copy(audioPath = audioFileName)
                        }
                        val notesJson = notesAdapter.toJson(notesForJson)
                        writeBytesToZip(zos, "notes.json", notesJson.toByteArray(Charsets.UTF_8))

                        notes.forEach { note ->
                            val audioPath = note.audioPath
                            if (audioPath != null) {
                                val audioFile = File(audioPath)
                                if (audioFile.exists()) {
                                    writeStoredFileToZip(zos, "audio/${audioFile.name}", audioFile)
                                }
                            }
                        }

                        val labelsArray = JSONArray()
                        labels.forEach { label ->
                            val labelObj = JSONObject()
                            labelObj.put("name", label.name)
                            labelObj.put("colorHex", label.colorHex)
                            labelsArray.put(labelObj)
                        }
                        val labelsObj = JSONObject()
                        labelsObj.put("version", BACKUP_FORMAT_VERSION)
                        labelsObj.put("labels", labelsArray)
                        writeBytesToZip(zos, "labels.json", labelsObj.toString().toByteArray(Charsets.UTF_8))

                        // Profile avatar image is stored locally only and intentionally
                        // excluded from backups so .binotbak stays small.
                        val settingsObj = JSONObject()
                        settingsObj.put("userName", userName)
                        settingsObj.put("themeMode", themeMode)
                        settingsObj.put("recordMode", recordMode)
                        settingsObj.put("aiProvider", aiProvider)
                        settingsObj.put("aiLanguage", aiLanguage)
                        settingsObj.put("aiTask", aiTask)
                        settingsObj.put("aiFormat", aiFormat)
                        settingsObj.put("autoCompressionMode", autoCompressionMode)
                        settingsObj.put("liveTranscriptEnabled", liveTranscript)
                        settingsObj.put("backgroundRecordingEnabled", backgroundRecording)
                        settingsObj.put("nativePickerEnabled", nativePicker)
                        settingsObj.put("colorStyle", colorStyle)
                        writeBytesToZip(zos, "settings.json", settingsObj.toString().toByteArray(Charsets.UTF_8))

                        val metaObj = JSONObject()
                        metaObj.put("formatVersion", BACKUP_FORMAT_VERSION)
                        metaObj.put("createdBy", "Obinot")
                        metaObj.put("exportedAt", System.currentTimeMillis())
                        metaObj.put("appVersion", "2.0.0")
                        writeBytesToZip(zos, "obinot_backup_meta.json", metaObj.toString().toByteArray(Charsets.UTF_8))
                    }
                }
                launch(Dispatchers.Main) { onResult(context.getString(R.string.backup_successful)) }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onResult(context.getString(R.string.backup_failed, e.message ?: "")) }
            }
        }
    }

    fun exportBackupLegacy(context: Context, uri: Uri, onResult: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val notes = noteRepository.getAllNotesSync()

                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    ZipOutputStream(outputStream).use { zos ->
                        val notesForJson: List<NoteEntity> = notes.map { note ->
                            val audioPath: String? = note.audioPath
                            val audioFileName: String? = if (audioPath != null) File(audioPath).name else null
                            note.copy(audioPath = audioFileName)
                        }
                        val jsonStr = notesAdapter.toJson(notesForJson)
                        writeBytesToZip(zos, "notes.json", jsonStr.toByteArray(Charsets.UTF_8))

                        notes.forEach { note ->
                            val audioPath = note.audioPath
                            if (audioPath != null) {
                                val audioFile = File(audioPath)
                                if (audioFile.exists()) {
                                    writeStoredFileToZip(zos, "audio/${audioFile.name}", audioFile)
                                }
                            }
                        }
                    }
                }
                launch(Dispatchers.Main) { onResult(context.getString(R.string.backup_legacy_successful)) }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onResult(context.getString(R.string.backup_legacy_failed, e.message ?: "")) }
            }
        }
    }

    fun importBackup(context: Context, uri: Uri, onResult: (ImportResult) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val audioDir = File(context.filesDir, "audio_records").apply { mkdirs() }
                var notesJson: String? = null
                var labelsJson: String? = null
                var settingsJson: String? = null
                val extractedAudioFiles = mutableMapOf<String, File>()

                try {
                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        ZipInputStream(inputStream).use { zis ->
                            var entry = zis.nextEntry
                            while (entry != null) {
                                val entryName = entry.name
                                if (entryName == "notes.json") {
                                    notesJson = zis.bufferedReader(Charsets.UTF_8).readText()
                                } else if (entryName == "labels.json") {
                                    labelsJson = zis.bufferedReader(Charsets.UTF_8).readText()
                                } else if (entryName == "settings.json") {
                                    settingsJson = zis.bufferedReader(Charsets.UTF_8).readText()
                                } else if (entryName.startsWith("audio/")) {
                                    val fileName = entryName.removePrefix("audio/")
                                    if (fileName.isNotEmpty()) {
                                        val destFile = File(audioDir, fileName)
                                        destFile.outputStream().use { zis.copyTo(it) }
                                        extractedAudioFiles[fileName] = destFile
                                    }
                                }
                                zis.closeEntry()
                                entry = zis.nextEntry
                            }
                        }
                    }
                } catch (e: Exception) {
                    // No es un ZIP. Se intenta fallback JSON puro abajo.
                }

                if (notesJson == null) {
                    val sb = StringBuilder()
                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        BufferedReader(InputStreamReader(inputStream)).use { reader ->
                            var line = reader.readLine()
                            while (line != null) {
                                sb.append(line)
                                line = reader.readLine()
                            }
                        }
                    }
                    notesJson = sb.toString()
                }

                val notes = notesAdapter.fromJson(notesJson!!)
                if (notes == null) {
                    launch(Dispatchers.Main) { onResult(ImportResult(context.getString(R.string.restore_invalid))) }
                    return@launch
                }

                if (settingsJson != null) {
                    try {
                        applyImportedSettings(settingsJson!!)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                if (labelsJson != null) {
                    try {
                        applyImportedLabels(labelsJson!!)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                val remappedNotes = notes.map { note ->
                    val audioFileName = note.audioPath
                    val finalAudioPath: String? = if (audioFileName != null) {
                        extractedAudioFiles[audioFileName]?.absolutePath ?: note.audioPath
                    } else {
                        null
                    }
                    note.copy(audioPath = finalAudioPath)
                }
                noteRepository.deleteAllNotes()
                noteRepository.insertNotes(remappedNotes)

                val isV2 = labelsJson != null || settingsJson != null
                val msg = if (isV2) {
                    context.getString(R.string.restore_successful)
                } else {
                    context.getString(R.string.restore_successful_legacy)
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
                    onResult(ImportResult(context.getString(R.string.restore_failed, e.message ?: "")))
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
        val permissions = mutableListOf<String>()

        // Background recording usa un foreground service con notificación
        // persistente. En Android 13+ sin POST_NOTIFICATIONS el service
        // igual corre, pero la notificación no se muestra.
        val bgRecording = settingsRepository.backgroundRecordingFlow.first()
        if (bgRecording && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(android.Manifest.permission.POST_NOTIFICATIONS)
        }

        return permissions
    }

    private suspend fun applyImportedSettings(settingsJson: String) {
        val obj = JSONObject(settingsJson)
        if (obj.has("userName")) settingsRepository.saveUserName(obj.optString("userName", ""))
        if (obj.has("themeMode")) settingsRepository.saveThemeMode(obj.optInt("themeMode", 0))
        if (obj.has("recordMode")) settingsRepository.saveRecordMode(obj.optInt("recordMode", 0))
        if (obj.has("aiProvider")) settingsRepository.saveAiProvider(obj.optInt("aiProvider", 0))
        if (obj.has("aiLanguage")) settingsRepository.saveAiLanguage(obj.optString("aiLanguage", "English"))
        if (obj.has("aiTask")) settingsRepository.saveAiTask(obj.optInt("aiTask", 0))
        if (obj.has("aiFormat")) settingsRepository.saveAiFormat(obj.optInt("aiFormat", 0))
        if (obj.has("autoCompressionMode")) settingsRepository.saveAutoCompressionMode(obj.optInt("autoCompressionMode", 1))
        if (obj.has("liveTranscriptEnabled")) settingsRepository.saveLiveTranscript(obj.optBoolean("liveTranscriptEnabled", false))
        if (obj.has("backgroundRecordingEnabled")) settingsRepository.saveBackgroundRecording(obj.optBoolean("backgroundRecordingEnabled", false))
        if (obj.has("nativePickerEnabled")) settingsRepository.saveNativePicker(obj.optBoolean("nativePickerEnabled", false))
        if (obj.has("colorStyle")) settingsRepository.saveColorStyle(obj.optInt("colorStyle", 0))
    }

    private suspend fun applyImportedLabels(labelsJson: String) {
        val obj = JSONObject(labelsJson)
        val labelsArray = obj.optJSONArray("labels") ?: return
        for (i in 0 until labelsArray.length()) {
            val labelObj = labelsArray.getJSONObject(i)
            val name = labelObj.optString("name", "").trim()
            if (name.isBlank()) continue
            val hex = labelObj.optString("colorHex", LabelEntity.DEFAULT_COLOR)
            val existing = labelRepository.getLabel(name)
            if (existing == null) {
                labelRepository.createLabel(name, hex)
            } else {
                labelRepository.updateColor(name, hex)
            }
        }
    }

    private fun writeBytesToZip(zos: ZipOutputStream, entryName: String, data: ByteArray) {
        val entry = ZipEntry(entryName)
        entry.method = ZipEntry.DEFLATED
        zos.putNextEntry(entry)
        zos.write(data)
        zos.closeEntry()
    }

    private fun writeStoredFileToZip(zos: ZipOutputStream, entryName: String, source: File) {
        val fileSize = source.length()

        if (fileSize <= MEMORY_COPY_THRESHOLD) {
            val data = source.readBytes()
            val crc = CRC32()
            crc.update(data)
            val entry = ZipEntry(entryName)
            entry.method = ZipEntry.STORED
            entry.size = data.size.toLong()
            entry.compressedSize = data.size.toLong()
            entry.crc = crc.value
            zos.putNextEntry(entry)
            zos.write(data)
            zos.closeEntry()
            return
        }

        val tempFile = File.createTempFile("obinot_backup_", ".tmp", source.parentFile)
        try {
            val crc = CRC32()
            var size = 0L
            source.inputStream().buffered(STREAM_BUFFER_SIZE).use { input ->
                tempFile.outputStream().buffered(STREAM_BUFFER_SIZE).use { output ->
                    val buf = ByteArray(STREAM_BUFFER_SIZE)
                    var len = input.read(buf)
                    while (len > 0) {
                        crc.update(buf, 0, len)
                        output.write(buf, 0, len)
                        size += len
                        len = input.read(buf)
                    }
                }
            }
            val entry = ZipEntry(entryName)
            entry.method = ZipEntry.STORED
            entry.size = size
            entry.compressedSize = size
            entry.crc = crc.value
            zos.putNextEntry(entry)
            tempFile.inputStream().buffered(STREAM_BUFFER_SIZE).use { input ->
                val buf = ByteArray(STREAM_BUFFER_SIZE)
                var len = input.read(buf)
                while (len > 0) {
                    zos.write(buf, 0, len)
                    len = input.read(buf)
                }
            }
            zos.closeEntry()
        } finally {
            tempFile.delete()
        }
    }

    fun checkForUpdate(context: Context, currentVersion: String) {
        _updateState.value = UpdateState.Checking
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val release = ProviderHttp.githubLatestRelease()
                _latestVersionStr.value = release.tag_name
                if (isVersionGreater(release.tag_name, currentVersion)) {
                    apkDownloadUrl = release.assets?.firstOrNull()?.browser_download_url
                    if (apkDownloadUrl != null) {
                        _updateState.value = UpdateState.Available
                    } else {
                        _latestVersionStr.value = context.getString(R.string.update_no_apk)
                        _updateState.value = UpdateState.Error
                    }
                } else {
                    delay(500)
                    _updateState.value = UpdateState.Idle
                }
            } catch (e: ResponseException) {
                val code = e.response.status.value
                e.printStackTrace()
                if (code == 403) _latestVersionStr.value = context.getString(R.string.update_server_limit)
                else if (code == 404) _latestVersionStr.value = context.getString(R.string.update_no_release)
                else _latestVersionStr.value = context.getString(R.string.update_http_error, code)
                _updateState.value = UpdateState.Error
            } catch (e: Exception) {
                e.printStackTrace()
                _latestVersionStr.value = context.getString(R.string.update_network_error)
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

    fun startDownload(context: Context) {
        val url = apkDownloadUrl ?: return
        _updateState.value = UpdateState.Downloading
        _downloadProgress.value = 0

        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle("Obinot Update ${_latestVersionStr.value}")
            .setDescription("Downloading latest version...")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "Obinot_${_latestVersionStr.value}.apk")
            .setMimeType("application/vnd.android.package-archive")

        val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val downloadId = downloadManager.enqueue(request)

        viewModelScope.launch(Dispatchers.IO) {
            var isDownloading = true
            while (isDownloading) {
                val query = DownloadManager.Query().setFilterById(downloadId)
                val cursor = downloadManager.query(query)
                if (cursor != null && cursor.moveToFirst()) {
                    val bytesDownloadedIndex = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                    val bytesTotalIndex = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                    val statusIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)

                    if (bytesDownloadedIndex != -1 && bytesTotalIndex != -1 && statusIndex != -1) {
                        val bytesDownloaded = cursor.getInt(bytesDownloadedIndex)
                        val bytesTotal = cursor.getInt(bytesTotalIndex)
                        val status = cursor.getInt(statusIndex)

                        if (status == DownloadManager.STATUS_SUCCESSFUL) {
                            _downloadProgress.value = 100
                            downloadedApkUri = downloadManager.getUriForDownloadedFile(downloadId)
                            _updateState.value = UpdateState.Downloaded
                            isDownloading = false
                            downloadedApkUri?.let { uri -> promptInstall(context, uri) }
                        } else if (status == DownloadManager.STATUS_FAILED) {
                            _latestVersionStr.value = context.getString(R.string.update_download_failed)
                            _updateState.value = UpdateState.Error
                            isDownloading = false
                        } else {
                            if (bytesTotal > 0) {
                                _downloadProgress.value = ((bytesDownloaded * 100L) / bytesTotal).toInt()
                            }
                        }
                    }
                    cursor.close()
                }
                delay(500)
            }
        }
    }

    fun promptInstall(context: Context, uri: Uri? = downloadedApkUri) {
        if (uri == null) return
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
            _latestVersionStr.value = context.getString(R.string.update_install_failed)
            _updateState.value = UpdateState.Error
        }
    }

    companion object {
        private const val STREAM_BUFFER_SIZE = 64 * 1024
        private const val MEMORY_COPY_THRESHOLD = 5L * 1024 * 1024
        private const val BACKUP_FORMAT_VERSION = 2

        fun provideFactory(
            settingsRepository: SettingsRepository,
            noteRepository: NoteRepository,
            labelRepository: LabelRepository
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(settingsRepository, noteRepository, labelRepository) as T
                }
            }
    }
}