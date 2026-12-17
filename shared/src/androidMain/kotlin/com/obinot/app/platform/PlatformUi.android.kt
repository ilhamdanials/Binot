package com.obinot.app.platform

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.obinot.app.resources.*
import com.obinot.app.ui.components.AudioFilePickerSheet
import com.obinot.app.ui.components.ObinotFilePickerSheet
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

/** Desenvuelve ContextWrapper hasta encontrar la Activity que aloja la ventana. */
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
actual fun rememberExternalUrlOpener(): (String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { url ->
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: Exception) {
                // No browser / bad url: ignore silently, matching previous behavior.
            }
        }
    }
}

private class PendingSave(
    val produceBytes: suspend () -> ByteArray?,
    val onDone: (Boolean) -> Unit
)

@Composable
actual fun rememberFileSaveLauncher(): FileSaveLauncher {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<PendingSave?>(null) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/*")
    ) { uri ->
        val request = pending
        pending = null
        if (uri != null && request != null) {
            scope.launch {
                val bytes = request.produceBytes()
                val saved = if (bytes != null) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } != null
                    } catch (_: Exception) {
                        false
                    }
                } else {
                    false
                }
                request.onDone(saved)
            }
        }
    }

    return remember(launcher) {
        object : FileSaveLauncher {
            override fun launch(
                suggestedName: String,
                produceBytes: suspend () -> ByteArray?,
                onDone: (Boolean) -> Unit
            ) {
                pending = PendingSave(produceBytes, onDone)
                launcher.launch(suggestedName)
            }
        }
    }
}

@Composable
actual fun rememberPlatformContext(): PlatformContext = LocalContext.current

@Composable
actual fun rememberDocumentPicker(mimeTypes: Array<String>): DocumentPicker {
    val pending = remember { mutableStateOf<((PlatformUri?) -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val callback = pending.value
        pending.value = null
        callback?.invoke(uri)
    }
    return remember(launcher) {
        object : DocumentPicker {
            override fun launch(onPicked: (PlatformUri?) -> Unit) {
                pending.value = onPicked
                launcher.launch(mimeTypes)
            }
        }
    }
}

@Composable
actual fun rememberFileCreateLauncher(mimeType: String): FileCreateLauncher {
    val pending = remember { mutableStateOf<((PlatformUri?) -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(mimeType)) { uri ->
        val callback = pending.value
        pending.value = null
        callback?.invoke(uri)
    }
    return remember(launcher, mimeType) {
        object : FileCreateLauncher {
            override fun launch(suggestedName: String, onPicked: (PlatformUri?) -> Unit) {
                pending.value = onPicked
                launcher.launch(suggestedName)
            }
        }
    }
}

@Composable
actual fun rememberIsLandscape(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
}

@Composable
actual fun rememberAppVersionName(): String {
    val context = LocalContext.current
    return remember(context) {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }
}

@Composable
actual fun rememberFlagPref(key: String, defaultValue: Boolean): FlagPref {
    val context = LocalContext.current
    return remember(context, key, defaultValue) {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        object : FlagPref {
            override val value: Boolean = prefs.getBoolean(key, defaultValue)
            override fun set(newValue: Boolean) {
                prefs.edit().putBoolean(key, newValue).apply()
            }
        }
    }
}

@Composable
actual fun rememberFileSharer(): (PlatformUri, String, String?) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { uri, mimeType, text ->
            try {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    if (text != null) putExtra(Intent.EXTRA_TEXT, text)
                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                }
                context.startActivity(Intent.createChooser(send, null))
            } catch (_: Exception) {
                // No share target: ignore.
            }
        }
    }
}

@Composable
actual fun rememberFileDropImporter(
    snackbarHostState: SnackbarHostState,
    onHoverChange: (Boolean) -> Unit,
    onImportFile: suspend (PlatformUri) -> Int?,
    onFirstImported: (Int) -> Unit
): Modifier {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Los callbacks cambian de identidad en cada recomposición; se leen a través
    // de State para no recrear el DragAndDropTarget en medio de un arrastre.
    val currentHoverChange = rememberUpdatedState(onHoverChange)
    val currentImportFile = rememberUpdatedState(onImportFile)
    val currentFirstImported = rememberUpdatedState(onFirstImported)
    val target = remember(context, scope, snackbarHostState) {
        object : DragAndDropTarget {
            override fun onStarted(event: DragAndDropEvent) {
                currentHoverChange.value(true)
            }

            override fun onEntered(event: DragAndDropEvent) {
                currentHoverChange.value(true)
            }

            override fun onExited(event: DragAndDropEvent) {
                currentHoverChange.value(false)
            }

            override fun onEnded(event: DragAndDropEvent) {
                currentHoverChange.value(false)
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                currentHoverChange.value(false)
                val activity = context.findActivity()
                val androidEvent = event.toAndroidDragEvent()
                val permission = activity?.requestDragAndDropPermissions(androidEvent)

                val uris = mutableListOf<PlatformUri>()
                val clipData = androidEvent.clipData
                if (clipData != null) {
                    for (i in 0 until clipData.itemCount) {
                        clipData.getItemAt(i).uri?.let { uris.add(it) }
                    }
                }
                if (uris.isEmpty()) {
                    permission?.release()
                    return false
                }

                var firstImportedId: Int? = null
                var successCount = 0
                var failCount = 0
                scope.launch {
                    for (uri in uris) {
                        val newId = currentImportFile.value(uri)
                        if (newId != null) {
                            successCount++
                            if (firstImportedId == null) firstImportedId = newId
                        } else {
                            failCount++
                        }
                    }
                    permission?.release()
                    val msg = when {
                        failCount == 0 && successCount > 1 -> getString(Res.string.record_imported_multiple, successCount)
                        failCount == 0 -> getString(Res.string.record_imported_success)
                        successCount == 0 -> getString(Res.string.record_imported_none)
                        else -> getString(Res.string.record_imported_partial, successCount, failCount)
                    }
                    snackbarHostState.showSnackbar(msg)
                    if (firstImportedId != null && uris.size == 1) {
                        currentFirstImported.value(firstImportedId)
                    }
                }
                return true
            }
        }
    }
    // Se decide por los MIME types que trae el ClipDescription del arrastre.
    // Consultar `contentResolver.getType(uri)` aquí falla o devuelve null
    // porque el permiso sobre la URI recién se concede al soltar
    // (requestDragAndDropPermissions), y el drag nunca se aceptaba.
    val shouldStart: (DragAndDropEvent) -> Boolean = remember {
        { event ->
            val types = event.mimeTypes()
            types.isEmpty() || types.any { mimeType ->
                mimeType.startsWith("audio/") ||
                    mimeType == "application/zip" ||
                    mimeType == "application/octet-stream" ||
                    mimeType.startsWith("application/") ||
                    mimeType == "*/*"
            }
        }
    }
    return Modifier.dragAndDropTarget(
        shouldStartDragAndDrop = shouldStart,
        target = target
    )
}

@Composable
actual fun PlatformFilePickerSheetHost(
    onDismiss: () -> Unit,
    onFileSelected: (PlatformUri) -> Unit
) {
    ObinotFilePickerSheet(onDismiss = onDismiss, onFileSelected = onFileSelected)
}

@Composable
actual fun PlatformAudioFilePickerSheetHost(
    onDismiss: () -> Unit,
    onFileSelected: (PlatformUri) -> Unit
) {
    AudioFilePickerSheet(onDismiss = onDismiss, onFileSelected = onFileSelected)
}

@Composable
actual fun rememberMicrophonePermission(): MicrophonePermissionState {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { allowed -> granted = allowed }
    return MicrophonePermissionState(
        hasPermission = granted,
        request = { launcher.launch(Manifest.permission.RECORD_AUDIO) }
    )
}

@Composable
actual fun rememberNotificationPermissionRequester(): () -> Unit {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Denied still lets the feature work; only the notification is hidden. */ }
    return {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
actual fun rememberTextSharer(): (String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { text ->
            try {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                context.startActivity(Intent.createChooser(send, null))
            } catch (_: Exception) {
                // No activity can handle the share intent: ignore.
            }
        }
    }
}
