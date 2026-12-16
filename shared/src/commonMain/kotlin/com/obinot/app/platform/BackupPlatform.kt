package com.obinot.app.platform

import com.obinot.app.data.NoteEntity

// ------------------------------------------------------------
// Backup (.obinotbak)
// ------------------------------------------------------------

/** Contents read from a `.obinotbak` archive (or a legacy bare notes JSON). */
class BackupArchive(
    val notes: List<NoteEntity>?,
    val labelsJson: String?,
    val settingsJson: String?,
    /** Map of audio file name → absolute path of the extracted file. */
    val audioPaths: Map<String, String>
)

/** Writes a v2 backup zip: notes.json + audio entries + labels.json + settings.json + meta. */
expect suspend fun writeBackupZip(
    context: PlatformContext,
    uri: PlatformUri,
    notes: List<NoteEntity>,
    labelsJson: String,
    settingsJson: String,
    formatVersion: Int
)

/** Writes the legacy backup zip: notes.json + audio entries. */
expect suspend fun writeLegacyBackupZip(
    context: PlatformContext,
    uri: PlatformUri,
    notes: List<NoteEntity>
)

/** Reads a backup from [uri], extracting audio entries into `filesDir/audio_records`. */
expect suspend fun readBackupArchive(context: PlatformContext, uri: PlatformUri): BackupArchive

// ------------------------------------------------------------
// App update / APK install
// ------------------------------------------------------------

/** Permissions the restored backup just enabled and that still need requesting. */
expect fun requiredPermissionsAfterRestore(backgroundRecordingEnabled: Boolean): List<String>

/** Downloads the APK with the system DownloadManager, reporting progress 0-100. */
expect suspend fun downloadApk(
    context: PlatformContext,
    url: String,
    version: String,
    onProgress: (percent: Int) -> Unit,
    onCompleted: (PlatformUri?) -> Unit,
    onFailed: () -> Unit
)

/** Launches the package installer for [uri]. Returns false when the intent couldn't start. */
expect fun promptInstallApk(context: PlatformContext, uri: PlatformUri?): Boolean
