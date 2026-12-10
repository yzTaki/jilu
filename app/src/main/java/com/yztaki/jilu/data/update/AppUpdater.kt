package com.yztaki.jilu.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.yztaki.jilu.BuildConfig
import com.yztaki.jilu.data.serialization.SubscriptionJsonCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class GitHubReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val changelog: String,
    val htmlUrl: String,
    val publishedAt: String,
    val apkAssetName: String?,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: GitHubReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String, val latestVersion: String) : UpdateCheckResult
    data object NoReleaseYet : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

sealed interface ApkInstallLaunchResult {
    data object LaunchedInstaller : ApkInstallLaunchResult
    data object NeedsInstallPermission : ApkInstallLaunchResult
    data class Failed(val message: String) : ApkInstallLaunchResult
}

object AppUpdater {

    val githubRepoUrl: String
        get() = "https://github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}"

    val githubReleasesUrl: String
        get() = "$githubRepoUrl/releases"

    suspend fun checkForUpdate(
        owner: String = BuildConfig.GITHUB_OWNER,
        repo: String = BuildConfig.GITHUB_REPO,
        currentVersion: String = BuildConfig.VERSION_NAME
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val apiUrl = "https://api.github.com/repos/$owner/$repo/releases/latest"
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Jilu-Android/$currentVersion")
            }

            when (val code = connection.responseCode) {
                HttpURLConnection.HTTP_OK -> {
                    val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val release = parseReleaseJson(body)
                        ?: return@withContext UpdateCheckResult.Error("版本信息解析失败")
                    if (isNewerVersion(latest = release.versionName, current = currentVersion)) {
                        UpdateCheckResult.UpdateAvailable(release)
                    } else {
                        UpdateCheckResult.UpToDate(
                            currentVersion = normalizeVersion(currentVersion),
                            latestVersion = release.versionName
                        )
                    }
                }
                HttpURLConnection.HTTP_NOT_FOUND -> UpdateCheckResult.NoReleaseYet
                403 -> UpdateCheckResult.Error("GitHub 接口访问受限（请求过于频繁），请稍后再试")
                else -> UpdateCheckResult.Error("检查更新失败（HTTP $code）")
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error("无法连接到 GitHub，请检查网络后重试")
        } finally {
            connection?.disconnect()
        }
    }

    fun parseReleaseJson(json: String): GitHubReleaseInfo? {
        val root = runCatching { SubscriptionJsonCodec.parseJson(json) }.getOrNull() as? Map<*, *>
            ?: return null
        val tagName = (root["tag_name"] as? String)?.trim().orEmpty()
        if (tagName.isEmpty()) return null

        val versionName = normalizeVersion(tagName)
        val title = (root["name"] as? String)?.trim().takeUnless { it.isNullOrEmpty() } ?: tagName
        val changelog = (root["body"] as? String)?.trim().orEmpty()
        val htmlUrl = (root["html_url"] as? String)?.trim().orEmpty()
        val publishedAt = (root["published_at"] as? String)?.trim().orEmpty()

        val assets = (root["assets"] as? List<*>)
            ?.mapNotNull { it as? Map<*, *> }
            .orEmpty()

        val apkAssets = assets.filter { asset ->
            val assetName = (asset["name"] as? String).orEmpty()
            val url = (asset["browser_download_url"] as? String).orEmpty()
            assetName.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")
        }

        // Prefer release APK over debug APK if both are uploaded
        val chosenAsset = apkAssets.firstOrNull {
            val n = (it["name"] as? String).orEmpty()
            n.contains("release", ignoreCase = true) && !n.contains("debug", ignoreCase = true)
        } ?: apkAssets.firstOrNull()

        return GitHubReleaseInfo(
            tagName = tagName,
            versionName = versionName,
            title = title,
            changelog = changelog,
            htmlUrl = htmlUrl,
            publishedAt = publishedAt,
            apkAssetName = chosenAsset?.get("name") as? String,
            apkDownloadUrl = chosenAsset?.get("browser_download_url") as? String,
            apkSizeBytes = (chosenAsset?.get("size") as? Number)?.toLong() ?: 0L
        )
    }

    fun normalizeVersion(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V")

    /**
     * Returns true when [latest] is strictly newer than [current].
     * Supports semantic versions such as 1.0.0, v1.2.3, 1.2.3-beta.1.
     */
    fun isNewerVersion(latest: String, current: String): Boolean {
        val latestCore = normalizeVersion(latest).substringBefore('-')
        val currentCore = normalizeVersion(current).substringBefore('-')

        val latestParts = latestCore.split('.').map { it.toIntOrNull() ?: 0 }
        val currentParts = currentCore.split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(latestParts.size, currentParts.size)

        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }

        // If core numbers match, a stable release is newer than a pre-release (e.g. 1.1.0 > 1.1.0-beta)
        val latestIsPre = normalizeVersion(latest).contains('-')
        val currentIsPre = normalizeVersion(current).contains('-')
        return !latestIsPre && currentIsPre
    }

    suspend fun downloadApk(
        context: Context,
        release: GitHubReleaseInfo,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val downloadUrl = release.apkDownloadUrl
            ?: return@withContext Result.failure(IllegalStateException("该版本未提供可直接下载的 APK 文件"))

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean stale APKs from previous versions
        updatesDir.listFiles()?.forEach { old ->
            if (old.isFile && old.name.endsWith(".apk")) old.delete()
        }

        val safeFileName = (release.apkAssetName ?: "jilu-${release.versionName}.apk")
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val targetFile = File(updatesDir, safeFileName)
        val tempFile = File(updatesDir, "$safeFileName.part")

        var connection: HttpURLConnection? = null
        try {
            connection = openFollowingRedirects(downloadUrl, currentVersion = BuildConfig.VERSION_NAME)
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext Result.failure(IllegalStateException("下载失败（HTTP ${connection.responseCode}）"))
            }

            val totalBytes = connection.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
            var downloaded = 0L
            val buffer = ByteArray(16 * 1024)

            connection.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
            }

            if (downloaded <= 0L) {
                tempFile.delete()
                return@withContext Result.failure(IllegalStateException("下载的安装包为空"))
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            onProgress(1f)
            Result.success(targetFile)
        } catch (e: Exception) {
            tempFile.delete()
            Result.failure(IllegalStateException("下载中断：${e.message ?: "网络连接异常"}"))
        } finally {
            connection?.disconnect()
        }
    }

    private fun openFollowingRedirects(initialUrl: String, currentVersion: String): HttpURLConnection {
        var urlStr = initialUrl
        repeat(5) {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "Jilu-Android/$currentVersion")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) return conn
                urlStr = location
            } else {
                return conn
            }
        }
        throw IllegalStateException("重定向次数过多")
    }

    fun launchApkInstall(context: Context, apkFile: File): ApkInstallLaunchResult {
        if (!apkFile.exists()) {
            return ApkInstallLaunchResult.Failed("安装包文件不存在，请重新下载")
        }
        if (!context.packageManager.canRequestPackageInstalls()) {
            val permissionIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(permissionIntent) }
            return ApkInstallLaunchResult.NeedsInstallPermission
        }

        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
            ApkInstallLaunchResult.LaunchedInstaller
        }.getOrElse { err ->
            ApkInstallLaunchResult.Failed("无法拉起系统安装器：${err.message ?: "请尝试从浏览器下载安装"}")
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            String.format("%.1f MB", mb)
        } else {
            String.format("%.0f KB", bytes / 1024.0)
        }
    }
}
