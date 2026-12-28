package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

sealed class DownloadState {
    object Idle : DownloadState()
    data class Progress(
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val percent: Int
    ) : DownloadState()
    data class Completed(val file: File) : DownloadState()
    data class Error(val message: String) : DownloadState()
}

object ApkInstallerHelper {

    fun getUpdatesDirectory(context: Context): File {
        val dir = File(context.cacheDir, "updates")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun getDownloadedApkFile(context: Context, version: String): File {
        val safeVersion = version.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(getUpdatesDirectory(context), "BentokiNotes-v$safeVersion.apk")
    }

    /**
     * Checks that [file] exists, has content, and starts with ZIP/APK magic bytes ('P', 'K').
     * Prevents accidentally trying to install a cached HTML web page as an APK.
     */
    fun isValidApkFile(file: File): Boolean {
        if (!file.exists() || file.length() < 4L) return false
        return runCatching {
            file.inputStream().use { input ->
                val header = ByteArray(2)
                input.read(header) == 2 && header[0] == 'P'.code.toByte() && header[1] == 'K'.code.toByte()
            }
        }.getOrDefault(false)
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openUnknownAppSourcesSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun launchPackageInstaller(context: Context, apkFile: File): Result<Unit> {
        return runCatching {
            if (!apkFile.exists() || apkFile.length() == 0L) {
                throw IllegalStateException("APK file is missing or empty: ${apkFile.absolutePath}")
            }
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, apkFile)

            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            // Create system chooser so user can pick Android Package Installer
            val chooser = Intent.createChooser(installIntent, "Choose Package Installer").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        }
    }

    /**
     * Downloads an APK from the given [downloadUrl] to the app's cache directory,
     * following HTTP redirects and emitting progress updates.
     */
    fun downloadApkStream(
        context: Context,
        downloadUrl: String,
        targetVersion: String
    ): Flow<DownloadState> = flow {
        emit(DownloadState.Progress(0L, 0L, 0))

        if (downloadUrl.isBlank()) {
            emit(DownloadState.Error("No APK download URL available for this release"))
            return@flow
        }

        val targetFile = getDownloadedApkFile(context, targetVersion)
        val tempFile = File(targetFile.parentFile, "${targetFile.name}.download")

        try {
            var currentUrl = downloadUrl
            var connection: HttpURLConnection? = null
            var redirects = 0
            val maxRedirects = 6

            while (redirects < maxRedirects) {
                val url = URL(currentUrl)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", "BentokiNotes-AppUpdater")
                    setRequestProperty("Accept", "application/octet-stream, application/vnd.android.package-archive, */*")
                }

                val status = connection.responseCode
                if (status in 300..399) {
                    val location = connection.getHeaderField("Location")
                    connection.disconnect()
                    if (location.isNullOrBlank()) {
                        emit(DownloadState.Error("Redirect location missing (HTTP $status)"))
                        return@flow
                    }
                    currentUrl = if (location.startsWith("http://") || location.startsWith("https://")) {
                        location
                    } else {
                        URL(url, location).toString()
                    }
                    redirects++
                } else if (status in 200..299) {
                    break
                } else {
                    connection.disconnect()
                    emit(DownloadState.Error("Server returned HTTP $status"))
                    return@flow
                }
            }

            if (redirects >= maxRedirects || connection == null) {
                emit(DownloadState.Error("Too many redirects while downloading update"))
                return@flow
            }

            val contentType = connection.contentType.orEmpty().lowercase()
            if (contentType.contains("text/html")) {
                connection.disconnect()
                emit(DownloadState.Error("Release link returned a web page instead of an APK file."))
                return@flow
            }

            val totalBytes = connection.contentLengthLong.let { if (it > 0L) it else 0L }
            var downloadedBytes = 0L

            tempFile.parentFile?.mkdirs()
            if (tempFile.exists()) tempFile.delete()

            connection.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    var lastEmittedPercent = -1

                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloadedBytes += read

                        val percent = if (totalBytes > 0L) {
                            ((downloadedBytes * 100) / totalBytes).toInt().coerceIn(0, 100)
                        } else {
                            -1
                        }

                        if (percent != lastEmittedPercent || downloadedBytes == totalBytes) {
                            lastEmittedPercent = percent
                            emit(DownloadState.Progress(downloadedBytes, totalBytes, percent))
                        }
                    }
                    output.flush()
                }
            }
            connection.disconnect()

            if (!isValidApkFile(tempFile)) {
                tempFile.delete()
                emit(DownloadState.Error("Downloaded file is not a valid APK package."))
                return@flow
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            emit(DownloadState.Completed(targetFile))
        } catch (e: CancellationException) {
            tempFile.delete()
            throw e
        } catch (e: Exception) {
            tempFile.delete()
            emit(DownloadState.Error(e.message ?: "Failed to download update APK"))
        }
    }.flowOn(Dispatchers.IO)
}
