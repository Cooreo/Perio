package com.perio.app.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.perio.app.BuildConfig
import com.perio.domain.update.UpdateInfo
import com.perio.domain.update.UpdateVersionComparator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

sealed interface UpdateCheckResult {
    data class Available(val info: UpdateInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object Failed : UpdateCheckResult
}

sealed interface UpdateDownloadResult {
    data class ReadyToInstall(val apkFile: File) : UpdateDownloadResult
    data class Error(val message: String) : UpdateDownloadResult
}

/**
 * Lightweight HTTPS-only auto-updater that inspects the repository's `releases/` folder
 * via the GitHub Contents API, compares semantic versions embedded in `.apk` filenames
 * against the installed version, verifies optional companion `.sha256` files, and hands off
 * to the Android system installer through FileProvider.
 */
class UpdateManager(private val context: Context) {

    suspend fun fetchLatestUpdate(
        releasesApiUrl: String = BuildConfig.RELEASES_API_URL,
        currentVersionName: String = BuildConfig.VERSION_NAME,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (!releasesApiUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext UpdateCheckResult.Failed
        }
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(releasesApiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                useCaches = false
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Perio-Android/${BuildConfig.VERSION_NAME}")
            }
            if (connection.responseCode !in 200..299) {
                return@withContext UpdateCheckResult.Failed
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val files = UpdateVersionComparator.parseGitHubContentsJson(body)
            val newer = UpdateVersionComparator.findLatestUpdateFromFiles(
                currentVersionName = currentVersionName,
                files = files,
            )

            if (newer != null) {
                UpdateCheckResult.Available(newer)
            } else {
                UpdateCheckResult.UpToDate
            }
        } catch (_: Throwable) {
            UpdateCheckResult.Failed
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun downloadAndVerifyApk(
        info: UpdateInfo,
        onProgress: (Float) -> Unit,
    ): UpdateDownloadResult = withContext(Dispatchers.IO) {
        if (!info.downloadUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext UpdateDownloadResult.Error("Insecure download URL rejected.")
        }

        // Fetch companion .sha256 checksum first if published alongside the APK
        val expectedSha256: String? = info.sha256Url?.let { shaUrl ->
            fetchExpectedSha256(shaUrl)
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val tempFile = File(updatesDir, "perio-update-tmp.apk")
        val finalFile = File(updatesDir, "perio-update.apk")
        tempFile.delete()

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(info.downloadUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 12_000
                readTimeout = 25_000
                setRequestProperty("User-Agent", "Perio-Android/${BuildConfig.VERSION_NAME}")
            }
            if (connection.responseCode !in 200..299) {
                return@withContext UpdateDownloadResult.Error("Could not download the update.")
            }

            val totalBytes = connection.contentLengthLong
            val digest = MessageDigest.getInstance("SHA-256")
            var downloadedBytes = 0L

            connection.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloadedBytes += read
                        if (totalBytes > 0L) {
                            onProgress((downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                    output.flush()
                }
            }

            if (expectedSha256 != null) {
                val actualHex = digest.digest().joinToString(separator = "") { byte ->
                    "%02x".format(byte)
                }
                if (!UpdateVersionComparator.isChecksumValid(actualHex, expectedSha256)) {
                    tempFile.delete()
                    return@withContext UpdateDownloadResult.Error(
                        "Verification failed — checksum didn't match. Download discarded.",
                    )
                }
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }

            onProgress(1f)
            UpdateDownloadResult.ReadyToInstall(finalFile)
        } catch (_: Throwable) {
            tempFile.delete()
            UpdateDownloadResult.Error("Download interrupted. Try again when online.")
        } finally {
            connection?.disconnect()
        }
    }

    private fun fetchExpectedSha256(url: String): String? {
        if (!url.startsWith("https://", ignoreCase = true)) return null
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 8_000
                readTimeout = 8_000
            }
            if (connection.responseCode !in 200..299) return null
            val text = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            UpdateVersionComparator.extractSha256Hex(text)
        } catch (_: Throwable) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    fun canRequestPackageInstalls(): Boolean = try {
        context.packageManager.canRequestPackageInstalls()
    } catch (_: Throwable) {
        false
    }

    fun buildInstallPermissionIntent(): Intent = Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}"),
    )

    fun launchSystemInstaller(apkFile: File): Boolean = try {
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: Throwable) {
        false
    }
}
