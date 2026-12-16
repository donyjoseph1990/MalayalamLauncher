package com.malayalam.launcher.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class GitHubReleaseInfo(
    val tagName: String,
    val title: String,
    val notes: String,
    val apkUrl: String,
    val sizeMb: String,
    val sizeBytes: Long = 0L
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val release: GitHubReleaseInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

sealed class InstallOutcome {
    data object InstallerLaunched : InstallOutcome()
    data object PermissionRequired : InstallOutcome()
    data class Failed(val reason: String) : InstallOutcome()
}

object GitHubUpdater {

    private const val REPO_LATEST_API =
        "https://api.github.com/repos/donyjoseph1990/MalayalamLauncher/releases/latest"

    fun getInstalledVersionName(context: Context): String {
        return try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }

    suspend fun checkForUpdate(context: Context): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(REPO_LATEST_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "MalayalamLauncher-Android")
            }
            val code = conn.responseCode
            if (code == 404) return@withContext UpdateCheckResult.UpToDate(getInstalledVersionName(context))
            if (code !in 200..299) return@withContext UpdateCheckResult.Error("GitHub check failed (HTTP $code)")

            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val tagName = json.optString("tag_name", "").trim()
            val title = json.optString("name", tagName).ifBlank { tagName }
            val notes = json.optString("body", "New update available.")
            val assets = json.optJSONArray("assets")

            var apkUrl = ""
            var sizeBytes = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    if (asset.optString("name", "").endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", "")
                        sizeBytes = asset.optLong("size", 0L)
                        break
                    }
                }
            }

            val installedVer = getInstalledVersionName(context)
            if (tagName.isBlank() || apkUrl.isBlank()) return@withContext UpdateCheckResult.UpToDate(installedVer)

            if (isRemoteNewer(tagName, installedVer)) {
                val mb = if (sizeBytes > 0L) String.format("%.1f MB", sizeBytes / (1024.0 * 1024.0)) else ""
                UpdateCheckResult.UpdateAvailable(
                    GitHubReleaseInfo(tagName, title, notes, apkUrl, mb, sizeBytes)
                )
            } else {
                UpdateCheckResult.UpToDate(installedVer)
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Network error")
        }
    }

    private fun isRemoteNewer(remoteTag: String, localVersion: String): Boolean {
        val remoteParts = remoteTag.removePrefix("v").removePrefix("V").split(".")
            .map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val localParts = localVersion.removePrefix("v").removePrefix("V").split(".")
            .map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(remoteParts.size, localParts.size)) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    suspend fun downloadAndInstallApk(
        context: Context,
        release: GitHubReleaseInfo,
        onProgress: (Float) -> Unit
    ): InstallOutcome = withContext(Dispatchers.IO) {
        try {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val targetFile = File(updatesDir, "MalayalamLauncher-${release.tagName}.apk")
            val tempFile = File(updatesDir, "MalayalamLauncher-${release.tagName}.tmp")

            val alreadyValid = targetFile.exists() &&
                (release.sizeBytes <= 0L || targetFile.length() == release.sizeBytes) &&
                context.packageManager.getPackageArchiveInfo(targetFile.absolutePath, 0) != null

            if (!alreadyValid) {
                targetFile.delete()
                tempFile.delete()
                val conn = (URL(release.apkUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 15000
                    readTimeout = 30000
                    setRequestProperty("User-Agent", "MalayalamLauncher-Android")
                }
                val totalBytes = if (conn.contentLengthLong > 0L) conn.contentLengthLong else release.sizeBytes
                conn.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(8192)
                        var downloaded = 0L
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                withContext(Dispatchers.Main) {
                                    onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                                }
                            }
                        }
                    }
                }
                if (totalBytes > 0L && tempFile.length() != totalBytes) {
                    tempFile.delete()
                    return@withContext InstallOutcome.Failed("Download incomplete. Please try again.")
                }
                if (context.packageManager.getPackageArchiveInfo(tempFile.absolutePath, 0) == null) {
                    tempFile.delete()
                    return@withContext InstallOutcome.Failed("APK file verification failed. Please retry.")
                }
                tempFile.renameTo(targetFile)
            }

            withContext(Dispatchers.Main) {
                onProgress(1f)
                launchPackageInstaller(context, targetFile)
            }
        } catch (e: Exception) {
            InstallOutcome.Failed(e.message ?: "Download failed")
        }
    }

    private fun launchPackageInstaller(context: Context, apkFile: File): InstallOutcome {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(permIntent)
            return InstallOutcome.PermissionRequired
        }

        val apkUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return InstallOutcome.InstallerLaunched
    }
}
