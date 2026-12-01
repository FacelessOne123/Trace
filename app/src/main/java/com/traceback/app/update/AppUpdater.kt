package com.traceback.app.update

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Checks GitHub Releases for a newer TraceBack build, downloads it and hands
 * it to the system package installer.
 */
object AppUpdater {

    private const val REPO = "FacelessOne123/Trace"
    private const val LATEST_RELEASE_URL = "https://api.github.com/repos/$REPO/releases/latest"
    private const val RELEASES_URL = "https://api.github.com/repos/$REPO/releases?per_page=10"
    private const val USER_AGENT = "TraceBack-Android"

    data class UpdateInfo(
        val versionName: String,
        val releaseNotes: String,
        val downloadUrl: String,
        val assetName: String,
        val sha256: String?
    )

    sealed interface CheckResult {
        data class UpToDate(val currentVersion: String) : CheckResult
        data class Available(val update: UpdateInfo) : CheckResult
        data class Failure(val message: String) : CheckResult
    }

    fun installedVersionName(context: Context): String =
        packageInfo(context).versionName ?: "1.0"

    fun installedVersionCode(context: Context): Long =
        PackageInfoCompat.getLongVersionCode(packageInfo(context))

    private fun packageInfo(context: Context) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }

    fun checkForUpdate(context: Context): CheckResult {
        return try {
            val latest = requestJson(LATEST_RELEASE_URL)
            when (latest.status) {
                HttpURLConnection.HTTP_OK -> resultFromRelease(context, JSONObject(latest.body))

                HttpURLConnection.HTTP_NOT_FOUND -> {
                    // `/releases/latest` 404s when the repository is private or when no
                    // published release exists. The list endpoint tells those cases apart.
                    val list = requestJson(RELEASES_URL)
                    when (list.status) {
                        HttpURLConnection.HTTP_OK -> {
                            val releases = JSONArray(list.body)
                            val release = (0 until releases.length())
                                .mapNotNull { releases.optJSONObject(it) }
                                .firstOrNull {
                                    !it.optBoolean("draft") && !it.optBoolean("prerelease")
                                }
                            if (release != null) {
                                resultFromRelease(context, release)
                            } else {
                                CheckResult.Failure("No published release found on GitHub yet.")
                            }
                        }

                        HttpURLConnection.HTTP_NOT_FOUND -> CheckResult.Failure(
                            "GitHub returned HTTP 404. The Trace repository must be public " +
                                "and have a published release."
                        )

                        else -> CheckResult.Failure("GitHub returned HTTP ${list.status}.")
                    }
                }

                HttpURLConnection.HTTP_FORBIDDEN -> CheckResult.Failure(
                    "GitHub rate limit reached. Try again later."
                )

                else -> CheckResult.Failure("GitHub returned HTTP ${latest.status}.")
            }
        } catch (e: Exception) {
            CheckResult.Failure(e.message ?: "Could not reach GitHub.")
        }
    }

    private data class Response(val status: Int, val body: String)

    private fun requestJson(url: String): Response {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        return try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            Response(status, body)
        } finally {
            connection.disconnect()
        }
    }

    private fun resultFromRelease(context: Context, json: JSONObject): CheckResult {
        val tag = json.optString("tag_name")
        if (tag.isBlank()) {
            return CheckResult.Failure("Latest release has no version tag.")
        }

        val assets = json.optJSONArray("assets")
        var apkName: String? = null
        var apkUrl: String? = null
        var digest: String? = null
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkName = name
                    apkUrl = asset.optString("browser_download_url")
                    digest = asset.optString("digest").takeIf { it.isNotBlank() }
                    break
                }
            }
        }
        if (apkName.isNullOrBlank() || apkUrl.isNullOrBlank()) {
            return CheckResult.Failure("Latest release does not contain an APK.")
        }

        val remoteVersion = tag.trim().removePrefix("v").removePrefix("V")
        val currentVersion = installedVersionName(context)
        return if (isNewerVersion(remoteVersion, currentVersion)) {
            CheckResult.Available(
                UpdateInfo(
                    versionName = remoteVersion,
                    releaseNotes = json.optString("body").trim(),
                    downloadUrl = apkUrl,
                    assetName = apkName,
                    sha256 = digest?.removePrefix("sha256:")
                )
            )
        } else {
            CheckResult.UpToDate(currentVersion)
        }
    }

    fun downloadApk(context: Context, update: UpdateInfo, onProgress: (Int) -> Unit): File {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val target = File(dir, update.assetName)

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(update.downloadUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
            }
            val status = connection.responseCode
            if (status == HttpURLConnection.HTTP_NOT_FOUND) {
                throw IOException(
                    "Update download returned HTTP 404. The release asset is no longer available."
                )
            }
            if (status !in 200..299) {
                throw IOException("Download failed (HTTP $status).")
            }

            val total = connection.contentLengthLong
            connection.inputStream.use { input ->
                FileOutputStream(target).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var downloaded = 0L
                    var lastPercent = -1
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0) {
                            val percent = ((downloaded * 100) / total).toInt()
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent)
                            }
                        }
                    }
                }
            }
        } finally {
            connection?.disconnect()
        }

        val expected = update.sha256
        if (!expected.isNullOrBlank()) {
            val actual = sha256(target)
            if (!actual.equals(expected, ignoreCase = true)) {
                target.delete()
                throw IOException("Downloaded APK failed the integrity check.")
            }
        }
        return target
    }

    fun canInstallPackages(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun installApk(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            clipData = ClipData.newRawUri("TraceBack update", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun isNewerVersion(remote: String, current: String): Boolean {
        val remoteParts = versionParts(remote)
        val currentParts = versionParts(current)
        val size = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until size) {
            val remotePart = remoteParts.getOrElse(i) { 0 }
            val currentPart = currentParts.getOrElse(i) { 0 }
            if (remotePart != currentPart) return remotePart > currentPart
        }
        return false
    }

    private fun versionParts(version: String): List<Int> =
        version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .split('.', '-', '+')
            .map { part -> part.filter(Char::isDigit).toIntOrNull() ?: 0 }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
