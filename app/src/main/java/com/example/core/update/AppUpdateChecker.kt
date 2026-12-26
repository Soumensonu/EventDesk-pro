package com.example.core.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val htmlUrl: String
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: AppReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

sealed interface InstallLaunchResult {
    data object LaunchedInstaller : InstallLaunchResult
    data object OpenedUnknownSourcesSettings : InstallLaunchResult
    data class Failed(val message: String) : InstallLaunchResult
}

object AppUpdateChecker {
    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/Soumensonu/EventDesk-pro/releases/latest"
    private const val UPDATES_CACHE_DIR = "updates"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    val currentVersionDisplay: String
        get() = "v${BuildConfig.VERSION_NAME.trimStart('v', 'V')}"

    suspend fun checkForUpdates(): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(LATEST_RELEASE_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "EventDesk-Pro-Android/${BuildConfig.VERSION_NAME}")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext UpdateCheckResult.Error(
                        "Unable to check updates right now (HTTP ${response.code})."
                    )
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext UpdateCheckResult.Error("Empty response from update server.")
                }

                val json = JSONObject(body)
                if (json.optBoolean("draft", false) || json.optBoolean("prerelease", false)) {
                    return@withContext UpdateCheckResult.UpToDate(currentVersionDisplay)
                }

                val tagName = json.optString("tag_name").trim()
                if (tagName.isBlank()) {
                    return@withContext UpdateCheckResult.UpToDate(currentVersionDisplay)
                }

                val remoteVersion = tagName.trimStart('v', 'V').trim()
                val assets = json.optJSONArray("assets")
                var apkUrl = ""
                var apkName = ""
                var apkSize = 0L

                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url")
                            apkName = name
                            apkSize = asset.optLong("size", 0L)
                            break
                        }
                    }
                }

                if (apkUrl.isBlank()) {
                    return@withContext UpdateCheckResult.UpToDate(currentVersionDisplay)
                }

                val hasUpdate = isNewerVersion(
                    remoteVersion = remoteVersion,
                    localVersion = BuildConfig.VERSION_NAME,
                    localVersionCode = BuildConfig.VERSION_CODE
                )

                if (!hasUpdate) {
                    return@withContext UpdateCheckResult.UpToDate(currentVersionDisplay)
                }

                val releaseName = json.optString("name").ifBlank { "EventDesk Pro v$remoteVersion" }
                val rawNotes = json.optString("body").trim()
                    .ifBlank { "Bug fixes, stability updates, and performance improvements." }
                val htmlUrl = json.optString("html_url")

                UpdateCheckResult.UpdateAvailable(
                    AppReleaseInfo(
                        tagName = tagName,
                        versionName = remoteVersion,
                        releaseName = releaseName,
                        releaseNotes = rawNotes,
                        apkDownloadUrl = apkUrl,
                        apkFileName = apkName.ifBlank { "EventDeskPro-v$remoteVersion.apk" },
                        apkSizeBytes = apkSize,
                        htmlUrl = htmlUrl
                    )
                )
            }
        } catch (_: Exception) {
            UpdateCheckResult.Error("Couldn't reach the update server. Check your internet connection.")
        }
    }

    internal fun isNewerVersion(
        remoteVersion: String,
        localVersion: String,
        localVersionCode: Int
    ): Boolean {
        val remoteParts = parseVersionParts(remoteVersion)
        val localParts = parseVersionParts(localVersion)

        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }

        // If semantic segments match, also honor an embedded build number (1.0.<build>)
        val remoteBuild = remoteParts.getOrNull(2)
        if (remoteBuild != null && remoteParts.size >= 3 && remoteBuild > localVersionCode) {
            return true
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim()
            .trimStart('v', 'V')
            .substringBefore('-')
            .substringBefore('+')
        return cleaned.split('.')
            .mapNotNull { part -> part.filter(Char::isDigit).toIntOrNull() }
    }

    suspend fun downloadApk(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.cacheDir, UPDATES_CACHE_DIR).apply {
                if (exists()) {
                    listFiles()?.forEach { file ->
                        if (file.isFile && file.name.endsWith(".apk", ignoreCase = true)) {
                            file.delete()
                        }
                    }
                } else {
                    mkdirs()
                }
            }

            val safeName = release.versionName.filter { it.isLetterOrDigit() || it == '.' || it == '-' }
                .ifBlank { "latest" }
            val targetFile = File(dir, "eventdesk-update-$safeName.apk")

            val request = Request.Builder()
                .url(release.apkDownloadUrl)
                .header("Accept", "application/octet-stream")
                .header("User-Agent", "EventDesk-Pro-Android/${BuildConfig.VERSION_NAME}")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Download failed (HTTP ${response.code}).")
                    )
                }
                val body = response.body
                    ?: return@withContext Result.failure(IllegalStateException("Empty download stream."))

                val totalBytes = if (body.contentLength() > 0L) body.contentLength() else release.apkSizeBytes
                var downloadedBytes = 0L
                var lastReportTime = 0L

                body.byteStream().use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            val now = System.currentTimeMillis()
                            if (now - lastReportTime >= 100L || (totalBytes > 0L && downloadedBytes >= totalBytes)) {
                                lastReportTime = now
                                withContext(Dispatchers.Main) {
                                    onProgress(downloadedBytes, totalBytes)
                                }
                            }
                        }
                        output.flush()
                    }
                }

                if (targetFile.length() <= 0L) {
                    targetFile.delete()
                    return@withContext Result.failure(IllegalStateException("Downloaded file was empty."))
                }
                Result.success(targetFile)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun launchInstallerOrPermission(context: Context, apkFile: File): InstallLaunchResult {
        if (!apkFile.exists()) {
            return InstallLaunchResult.Failed("Downloaded update file is missing. Please retry.")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            return try {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(settingsIntent)
                InstallLaunchResult.OpenedUnknownSourcesSettings
            } catch (_: ActivityNotFoundException) {
                InstallLaunchResult.Failed(
                    "Please enable 'Install unknown apps' for EventDesk Pro in Android Settings."
                )
            }
        }

        return try {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            InstallLaunchResult.LaunchedInstaller
        } catch (_: Exception) {
            InstallLaunchResult.Failed("Could not open the Android installer. Please try again.")
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) String.format("%.1f MB", mb) else "${(bytes / 1024.0).toInt()} KB"
    }
}
