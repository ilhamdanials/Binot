package com.obinot.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import java.io.File
import okio.Path.Companion.toOkioPath

/**
 * Único DataStore de settings del proceso (Android).
 *
 * Usa exactamente el mismo archivo que el delegate anterior
 * `preferencesDataStore(name = "settings")` → `filesDir/datastore/settings.preferences_pb`,
 * así los usuarios que actualizan conservan sus preferencias.
 *
 * El delegate viejo se eliminó porque `SettingsRepository` ahora vive en
 * commonMain y recibe el `DataStore` por constructor; esta extensión mantiene
 * la API que usan los call-sites Android existentes (`context.dataStore`).
 */
private val lock = Any()
private var instance: DataStore<Preferences>? = null

fun Context.settingsDataStore(): DataStore<Preferences> {
    val appContext = applicationContext ?: this
    return synchronized(lock) {
        instance ?: PreferenceDataStoreFactory.createWithPath(
            produceFile = {
                File(appContext.filesDir, "datastore/settings.preferences_pb").toOkioPath()
            }
        ).also { instance = it }
    }
}

val Context.dataStore: DataStore<Preferences>
    get() = settingsDataStore()
