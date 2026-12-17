package com.obinot.app.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath
import platform.Foundation.NSHomeDirectory

/**
 * iOS settings DataStore stored under the app's Documents directory.
 * Same file name/format (`settings.preferences_pb`) as the Android DataStore.
 */
internal fun createIosSettingsDataStore(): DataStore<Preferences> {
    val path = "${NSHomeDirectory()}/Documents/settings.preferences_pb"
    return PreferenceDataStoreFactory.createWithPath(produceFile = { path.toPath() })
}
