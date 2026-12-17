package com.obinot.app.platform

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import kotlinx.coroutines.delay

actual fun requiredPermissionsAfterRestore(backgroundRecordingEnabled: Boolean): List<String> {
    val permissions = mutableListOf<String>()
    // Background recording usa un foreground service con notificación
    // persistente. En Android 13+ sin POST_NOTIFICATIONS el service
    // igual corre, pero la notificación no se muestra.
    if (backgroundRecordingEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        permissions.add(android.Manifest.permission.POST_NOTIFICATIONS)
    }
    return permissions
}

actual suspend fun downloadApk(
    context: PlatformContext,
    url: String,
    version: String,
    onProgress: (percent: Int) -> Unit,
    onCompleted: (PlatformUri?) -> Unit,
    onFailed: () -> Unit
) {
    try {
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle("Obinot Update $version")
            .setDescription("Downloading latest version...")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "Obinot_$version.apk")
            .setMimeType("application/vnd.android.package-archive")

        val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val downloadId = downloadManager.enqueue(request)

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

                    when (status) {
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            onProgress(100)
                            isDownloading = false
                            onCompleted(downloadManager.getUriForDownloadedFile(downloadId))
                        }
                        DownloadManager.STATUS_FAILED -> {
                            isDownloading = false
                            onFailed()
                        }
                        else -> {
                            if (bytesTotal > 0) {
                                onProgress(((bytesDownloaded * 100L) / bytesTotal).toInt())
                            }
                        }
                    }
                }
                cursor.close()
            }
            if (isDownloading) delay(500)
        }
    } catch (e: Exception) {
        e.printStackTrace()
        onFailed()
    }
}

actual fun promptInstallApk(context: PlatformContext, uri: PlatformUri?): Boolean {
    if (uri == null) return false
    return try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
        }
        context.startActivity(intent)
        true
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}
