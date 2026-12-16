package com.obinot.app.platform

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

// iOS Compose screens are placeholders for now (the iOS UI is SwiftUI and uses
// native pickers/share); these compile-safe stubs unblock moving shared
// screens to commonMain. Wire UIApplication.sharedApplication / UIDocumentPicker
// or ShareLink in 5c-4.

@Composable
actual fun rememberExternalUrlOpener(): (String) -> Unit = remember { { _ -> } }

@Composable
actual fun rememberFileSaveLauncher(): FileSaveLauncher = remember {
    object : FileSaveLauncher {
        override fun launch(
            suggestedName: String,
            produceBytes: suspend () -> ByteArray?,
            onDone: (Boolean) -> Unit
        ) {
            onDone(false)
        }
    }
}

private object IosPlatformContext : PlatformContext()

@Composable
actual fun rememberPlatformContext(): PlatformContext = remember { IosPlatformContext }

@Composable
actual fun rememberDocumentPicker(mimeTypes: Array<String>): DocumentPicker = remember {
    object : DocumentPicker {
        override fun launch(onPicked: (PlatformUri?) -> Unit) {
            onPicked(null)
        }
    }
}

@Composable
actual fun rememberFileCreateLauncher(mimeType: String): FileCreateLauncher = remember {
    object : FileCreateLauncher {
        override fun launch(suggestedName: String, onPicked: (PlatformUri?) -> Unit) {
            onPicked(null)
        }
    }
}

@Composable
actual fun rememberTextSharer(): (String) -> Unit = remember { { _ -> } }

@Composable
actual fun rememberIsLandscape(): Boolean = false

@Composable
actual fun rememberAppVersionName(): String = remember { "3.0" }

@Composable
actual fun rememberFlagPref(key: String, defaultValue: Boolean): FlagPref = remember(key, defaultValue) {
    object : FlagPref {
        override val value: Boolean = defaultValue
        override fun set(newValue: Boolean) {}
    }
}

@Composable
actual fun rememberFileSharer(): (PlatformUri, String, String?) -> Unit = remember { { _, _, _ -> } }

@Composable
actual fun rememberFileDropImporter(
    snackbarHostState: SnackbarHostState,
    onHoverChange: (Boolean) -> Unit,
    onImportFile: suspend (PlatformUri) -> Int?,
    onFirstImported: (Int) -> Unit
): Modifier = Modifier

@Composable
actual fun PlatformFilePickerSheetHost(
    onDismiss: () -> Unit,
    onFileSelected: (PlatformUri) -> Unit
) {
    // iOS uses the native SwiftUI file importer in 5c-3.
}

@Composable
actual fun PlatformAudioFilePickerSheetHost(
    onDismiss: () -> Unit,
    onFileSelected: (PlatformUri) -> Unit
) {
    // iOS uses the native SwiftUI file importer in 5c-3.
}
