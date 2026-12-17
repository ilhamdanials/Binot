@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.obinot.app.platform

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.cinterop.useContents
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionRecordPermissionGranted
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSBundle
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIDeviceOrientationDidChangeNotification
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.popoverPresentationController
import platform.UniformTypeIdentifiers.UTType
import platform.UniformTypeIdentifiers.UTTypeAudio
import platform.UniformTypeIdentifiers.UTTypeData
import platform.UniformTypeIdentifiers.UTTypeImage
import platform.UniformTypeIdentifiers.UTTypeItem
import platform.darwin.NSObject

/** Holds the currently presented share sheet target. */
private fun iosPresentActivity(activityItems: List<Any?>) {
    if (activityItems.isEmpty()) return
    val root = iosTopViewController() ?: return
    val sheet = UIActivityViewController(
        activityItems = activityItems,
        applicationActivities = null
    )
    // iPad presents this controller as a popover anchored to the source view.
    sheet.popoverPresentationController?.let { popover ->
        popover.sourceView = root.view
        root.view.bounds.useContents {
            popover.sourceRect = CGRectMake(
                size.width / 2.0,
                size.height / 2.0,
                0.0,
                0.0
            )
        }
    }
    root.presentViewController(sheet, animated = true, completion = null)
}

@Composable
actual fun rememberExternalUrlOpener(): (String) -> Unit = remember {
    { url ->
        val nsUrl = NSURL.URLWithString(url)
        if (nsUrl != null) {
            UIApplication.sharedApplication.openURL(
                url = nsUrl,
                options = emptyMap<Any?, Any>(),
                completionHandler = null
            )
        }
    }
}

@Composable
actual fun rememberPlatformContext(): PlatformContext = remember { IosPlatformContext }

@Composable
actual fun rememberTextSharer(): (String) -> Unit = remember {
    { text -> iosPresentActivity(listOf(text)) }
}

@Composable
actual fun rememberFileSharer(): (PlatformUri, String, String?) -> Unit = remember {
    { uri, _, text ->
        val path = (uri as? IosPlatformUri)?.path
        val items = mutableListOf<Any?>()
        if (path != null) items.add(NSURL.fileURLWithPath(path))
        if (text != null) items.add(text)
        iosPresentActivity(items)
    }
}

@Composable
actual fun rememberFlagPref(key: String, defaultValue: Boolean): FlagPref = remember(key, defaultValue) {
    val defaults = NSUserDefaults.standardUserDefaults
    val hasValue = defaults.objectForKey(key) != null
    object : FlagPref {
        override val value: Boolean = if (hasValue) defaults.boolForKey(key) else defaultValue
        override fun set(newValue: Boolean) {
            defaults.setBool(newValue, forKey = key)
        }
    }
}

@Composable
actual fun rememberAppVersionName(): String = remember {
    (NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String) ?: "3.0"
}

private fun iosIsLandscape(): Boolean {
    val view = iosTopViewController()?.view ?: return false
    return view.bounds.useContents { size.width > size.height }
}

@Composable
actual fun rememberIsLandscape(): Boolean {
    var landscape by remember { mutableStateOf(iosIsLandscape()) }
    DisposableEffect(Unit) {
        val observer = NSNotificationCenter.defaultCenter.addObserverForName(
            name = UIDeviceOrientationDidChangeNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue,
            usingBlock = { _ -> landscape = iosIsLandscape() }
        )
        onDispose {
            NSNotificationCenter.defaultCenter.removeObserver(observer)
        }
    }
    return landscape
}

private fun iosFormatTypes(mimeTypes: Array<String>): List<UTType> {
    val types = mutableListOf<UTType>()
    for (mime in mimeTypes) {
        when {
            mime == "*/*" -> {
                types.add(UTTypeItem)
                UTType.typeWithIdentifier("com.obinot.app.binot")?.let { types.add(it) }
            }
            mime.startsWith("application/") || mime == "application/octet-stream" -> {
                types.add(UTTypeData)
                UTType.typeWithIdentifier("com.obinot.app.binot")?.let { types.add(it) }
            }
            mime.startsWith("audio/") -> types.add(UTTypeAudio)
            mime.startsWith("image/") -> types.add(UTTypeImage)
            else -> types.add(UTTypeItem)
        }
    }
    if (types.isEmpty()) types.add(UTTypeItem)
    return types.distinct()
}

private fun copyPickedUrlToCaches(url: NSURL): IosPlatformUri? {
    val accessing = url.startAccessingSecurityScopedResource()
    try {
        val sourcePath = url.path ?: return null
        val name = url.lastPathComponent?.takeIf { it.isNotBlank() } ?: "picked_file"
        val dest = iosCachesDir() + "/" + name
        iosDeleteFile(dest)
        if (!iosCopyFile(sourcePath, dest)) return null
        return IosPlatformUri(dest)
    } finally {
        if (accessing) url.stopAccessingSecurityScopedResource()
    }
}

private class IosPickerDelegate(
    private val onResult: (IosPlatformUri?) -> Unit
) : NSObject(), UIDocumentPickerDelegateProtocol {
    private var finished = false

    override fun documentPicker(
        controller: UIDocumentPickerViewController,
        didPickDocumentsAtURLs: List<*>
    ) {
        if (finished) return
        finished = true
        val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
        onResult(url?.let { copyPickedUrlToCaches(it) })
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        if (finished) return
        finished = true
        onResult(null)
    }
}

private class IosDocumentPickerHolder(
    private val mimeTypes: Array<String>
) : DocumentPicker {
    private var delegate: IosPickerDelegate? = null

    override fun launch(onPicked: (PlatformUri?) -> Unit) {
        iosRunOnMain {
            val root = iosTopViewController()
            if (root == null) {
                onPicked(null)
                return@iosRunOnMain
            }
            val picker = UIDocumentPickerViewController(
                forOpeningContentTypes = iosFormatTypes(mimeTypes),
                asCopy = true
            )
            val newDelegate = IosPickerDelegate { uri ->
                delegate = null
                onPicked(uri)
            }
            delegate = newDelegate
            picker.delegate = newDelegate
            root.presentViewController(picker, animated = true, completion = null)
        }
    }
}

@Composable
actual fun rememberDocumentPicker(mimeTypes: Array<String>): DocumentPicker {
    val holder = remember(mimeTypes.contentHashCode(), mimeTypes.size) {
        IosDocumentPickerHolder(mimeTypes)
    }
    DisposableEffect(holder) {
        onDispose { /* delegate is released with the holder */ }
    }
    return holder
}

private class IosExportDelegate(
    private val onDone: (Boolean) -> Unit
) : NSObject(), UIDocumentPickerDelegateProtocol {
    private var finished = false

    override fun documentPicker(
        controller: UIDocumentPickerViewController,
        didPickDocumentsAtURLs: List<*>
    ) {
        if (finished) return
        finished = true
        onDone(true)
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        if (finished) return
        finished = true
        onDone(false)
    }
}

private var iosRetainedExportDelegate: IosExportDelegate? = null

private fun iosPresentExportPicker(path: String, onDone: (Boolean) -> Unit) {
    val root = iosTopViewController()
    if (root == null) {
        onDone(false)
        return
    }
    val url = NSURL.fileURLWithPath(path)
    val picker = UIDocumentPickerViewController(
        forExportingURLs = listOf(url),
        asCopy = true
    )
    val newDelegate = IosExportDelegate { done ->
        iosRetainedExportDelegate = null
        onDone(done)
    }
    iosRetainedExportDelegate = newDelegate
    picker.delegate = newDelegate
    root.presentViewController(picker, animated = true, completion = null)
}

@Composable
actual fun rememberFileSaveLauncher(): FileSaveLauncher {
    val scope = rememberCoroutineScope()
    return remember(scope) {
        object : FileSaveLauncher {
            override fun launch(
                suggestedName: String,
                produceBytes: suspend () -> ByteArray?,
                onDone: (Boolean) -> Unit
            ) {
                scope.launch {
                    val bytes = try {
                        produceBytes()
                    } catch (_: Exception) {
                        null
                    }
                    if (bytes == null) {
                        onDone(false)
                        return@launch
                    }
                    val safeName = suggestedName.ifBlank { "obinot_export" }
                    val path = iosCachesDir() + "/shared_exports/" + safeName
                    if (!iosWriteBytes(path, bytes)) {
                        onDone(false)
                        return@launch
                    }
                    iosRunOnMain { iosPresentExportPicker(path, onDone) }
                }
            }
        }
    }
}

@Composable
actual fun rememberFileCreateLauncher(mimeType: String): FileCreateLauncher = remember(mimeType) {
    object : FileCreateLauncher {
        override fun launch(suggestedName: String, onPicked: (PlatformUri?) -> Unit) {
            val safeName = suggestedName.ifBlank { "obinot_export" }
            val path = iosCachesDir() + "/shared_exports/" + safeName
            if (!iosWriteBytes(path, ByteArray(0))) {
                onPicked(null)
                return
            }
            val uri = IosPlatformUri(path)
            uri.afterWrite = { writtenPath ->
                iosRunOnMain {
                    iosPresentExportPicker(writtenPath) { }
                }
            }
            onPicked(uri)
        }
    }
}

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
    // iOS uses the native SwiftUI file importer.
}

@Composable
actual fun PlatformAudioFilePickerSheetHost(
    onDismiss: () -> Unit,
    onFileSelected: (PlatformUri) -> Unit
) {
    // iOS uses the native SwiftUI file importer.
}

private fun iosMicrophoneGranted(): Boolean =
    try {
        AVAudioSession.sharedInstance().recordPermission == AVAudioSessionRecordPermissionGranted
    } catch (_: Exception) {
        false
    }

@Composable
actual fun rememberNotificationPermissionRequester(): () -> Unit = remember { {} }

@Composable
actual fun rememberMicrophonePermission(): MicrophonePermissionState {
    var granted by remember { mutableStateOf(iosMicrophoneGranted()) }
    return MicrophonePermissionState(
        hasPermission = granted,
        request = {
            try {
                AVAudioSession.sharedInstance().requestRecordPermission { allowed ->
                    iosRunOnMain { granted = allowed }
                }
            } catch (_: Exception) {
                // Permission request failed; leave state unchanged.
            }
        }
    )
}
