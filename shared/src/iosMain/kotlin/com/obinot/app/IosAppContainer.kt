package com.obinot.app

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.obinot.app.data.AppDatabase
import com.obinot.app.data.LabelRepository
import com.obinot.app.data.NoteRepository
import com.obinot.app.data.SettingsRepository
import com.obinot.app.data.createIosSettingsDataStore
import com.obinot.app.utils.AudioRecorder
import com.obinot.app.utils.IosAudioRecorder
import kotlinx.coroutines.Dispatchers
import platform.Foundation.NSHomeDirectory
import com.obinot.app.platform.ioDispatcher

/**
 * iOS counterpart of `AppContainer` (androidMain). Shares the same Room
 * schema/migrations and the same DataStore file format as Android.
 */
class IosAppContainer {
    val database: AppDatabase by lazy { createIosDatabase() }

    val noteRepository: NoteRepository by lazy { NoteRepository(database.noteDao()) }

    val labelRepository: LabelRepository by lazy { LabelRepository(database.labelDao()) }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(createIosSettingsDataStore())
    }

    val audioRecorderManager: AudioRecorder by lazy { IosAudioRecorder() }
}

/** Single app container shared by the SwiftUI bridge and the Compose entry point. */
internal val sharedIosContainer: IosAppContainer by lazy { IosAppContainer() }

internal fun createIosDatabase(): AppDatabase {
    val dbPath = "${NSHomeDirectory()}/Documents/binot_db"
    return Room.databaseBuilder<AppDatabase>(name = dbPath)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(ioDispatcher)
        .addMigrations(
            AppDatabase.MIGRATION_3_4,
            AppDatabase.MIGRATION_4_5,
            AppDatabase.MIGRATION_5_6,
            AppDatabase.MIGRATION_6_7,
            AppDatabase.MIGRATION_7_8,
            AppDatabase.MIGRATION_8_9,
            AppDatabase.MIGRATION_9_10,
            AppDatabase.MIGRATION_10_11,
            AppDatabase.MIGRATION_11_12,
            AppDatabase.MIGRATION_12_13
        )
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
}
