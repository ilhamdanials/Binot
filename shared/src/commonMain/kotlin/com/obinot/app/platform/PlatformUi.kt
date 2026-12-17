package com.obinot.app.platform

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Platform hooks used by shared Compose screens (commonMain) that need
 * user-interaction the OS owns:
 *  - [rememberExternalUrlOpener]: open a URL in the system browser
 *  - [rememberFileSaveLauncher]: ask the user where to save a file and write it
 *
 * Both are @Composable so no application context has to be threaded through.
 */
interface FileSaveLauncher {
    /**
     * Shows the platform "save file" UI with [suggestedName]. Once the user
     * picks a destination, [produceBytes] is invoked and its result written;
     * [onDone] reports whether the file was saved ([produceBytes] returning
     * null or a cancelled picker yields false).
     */
    fun launch(
        suggestedName: String,
        produceBytes: suspend () -> ByteArray?,
        onDone: (Boolean) -> Unit
    )
}

@Composable
expect fun rememberExternalUrlOpener(): (String) -> Unit

@Composable
expect fun rememberFileSaveLauncher(): FileSaveLauncher

/** Opens the system document picker ([mimeTypes] as in Intent.setType / array). */
interface DocumentPicker {
    fun launch(onPicked: (PlatformUri?) -> Unit)
}

/** Lets the user pick the destination URI for a new file of a given MIME type. */
interface FileCreateLauncher {
    fun launch(suggestedName: String, onPicked: (PlatformUri?) -> Unit)
}

@Composable
expect fun rememberDocumentPicker(mimeTypes: Array<String>): DocumentPicker

@Composable
expect fun rememberFileCreateLauncher(mimeType: String): FileCreateLauncher

/** Returns a function that opens the system share sheet with plain text. */
@Composable
expect fun rememberTextSharer(): (String) -> Unit

/** The platform application context (Android: LocalContext.current). */
@Composable
expect fun rememberPlatformContext(): PlatformContext

/** True when the device is in landscape orientation. */
@Composable
expect fun rememberIsLandscape(): Boolean

/** App version name shown in the UI (Android: PackageManager versionName). */
@Composable
expect fun rememberAppVersionName(): String

/** Small persisted boolean preference (Android: SharedPreferences "app_prefs"). */
interface FlagPref {
    val value: Boolean
    fun set(newValue: Boolean)
}

@Composable
expect fun rememberFlagPref(key: String, defaultValue: Boolean): FlagPref

/** Shares a file URI through the system share sheet with optional plain text. */
@Composable
expect fun rememberFileSharer(): (uri: PlatformUri, mimeType: String, text: String?) -> Unit

/**
 * Drop-target modifier for importing files dragged onto the screen.
 * [onHoverChange] notifies drag hover state; [onImportFile] handles each URI;
 * [onFirstImported] is called with the first imported note id when exactly one
 * file was dropped.
 */
@Composable
expect fun rememberFileDropImporter(
    snackbarHostState: SnackbarHostState,
    onHoverChange: (Boolean) -> Unit,
    onImportFile: suspend (PlatformUri) -> Int?,
    onFirstImported: (Int) -> Unit
): Modifier

/** Hosts the custom native file-picker sheet (Android: ObinotFilePickerSheet). */
@Composable
expect fun PlatformFilePickerSheetHost(
    onDismiss: () -> Unit,
    onFileSelected: (PlatformUri) -> Unit
)

/** Audio-first variant of the native file picker (Android: AudioFilePickerSheet). */
@Composable
expect fun PlatformAudioFilePickerSheetHost(
    onDismiss: () -> Unit,
    onFileSelected: (PlatformUri) -> Unit
)

/** Microphone permission state + request callback for RecordScreen. */
class MicrophonePermissionState(
    val hasPermission: Boolean,
    val request: () -> Unit
)

@Composable
expect fun rememberMicrophonePermission(): MicrophonePermissionState

/** Requests the platform notification permission (no-op on iOS). */
@Composable
expect fun rememberNotificationPermissionRequester(): () -> Unit
