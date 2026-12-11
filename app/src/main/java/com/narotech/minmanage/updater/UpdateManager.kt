package com.narotech.minmanage.updater

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.FileProvider
import com.narotech.minmanage.BuildConfig
import com.narotech.minmanage.tools.ToolsEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val releaseNotes: String,
    val isPrerelease: Boolean,
    val publishedAt: String,
    val apkDownloadUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val expectedSha256: String?
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

sealed class ApkVerifyResult {
    data class Valid(val apkFile: File) : ApkVerifyResult()
    data class Invalid(val reason: String) : ApkVerifyResult()
}

object UpdateManager {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun compareVersions(a: String, b: String): Int {
        val partsA = a.trim().removePrefix("v").split(".", "-", "_")
            .mapNotNull { it.toIntOrNull() }
        val partsB = b.trim().removePrefix("v").split(".", "-", "_")
            .mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    suspend fun checkForUpdates(includePrerelease: Boolean = false): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            try {
                val url = "https://api.github.com/repos/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases?per_page=10"
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "MinManage/${BuildConfig.VERSION_NAME}")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.code == 403 || response.code == 429) {
                        return@withContext UpdateCheckResult.Error("GitHub API rate limit reached. Please try again later.")
                    }
                    if (!response.isSuccessful) {
                        return@withContext UpdateCheckResult.Error("Unable to check updates (HTTP ${response.code}).")
                    }
                    val body = response.body?.string() ?: return@withContext UpdateCheckResult.UpToDate(BuildConfig.VERSION_NAME)
                    val releases = JSONArray(body)

                    var bestRelease: ReleaseInfo? = null
                    for (i in 0 until releases.length()) {
                        val obj = releases.getJSONObject(i)
                        if (obj.optBoolean("draft", false)) continue
                        val prerelease = obj.optBoolean("prerelease", false)
                        if (prerelease && !includePrerelease) continue

                        val tag = obj.optString("tag_name", "")
                        val version = tag.removePrefix("v").trim()
                        if (version.isEmpty()) continue

                        val assets = obj.optJSONArray("assets") ?: continue
                        var apkUrl = ""
                        var apkName = ""
                        var apkSize = 0L
                        var shaUrl = ""
                        for (j in 0 until assets.length()) {
                            val asset = assets.getJSONObject(j)
                            val name = asset.optString("name", "")
                            val dl = asset.optString("browser_download_url", "")
                            if (!dl.startsWith("https://")) continue
                            if (name.endsWith(".apk", ignoreCase = true) && apkUrl.isEmpty()) {
                                apkUrl = dl
                                apkName = name
                                apkSize = asset.optLong("size", 0L)
                            } else if (name.endsWith(".sha256", ignoreCase = true) || name.contains("checksum", ignoreCase = true)) {
                                shaUrl = dl
                            }
                        }
                        if (apkUrl.isEmpty()) continue

                        val notes = obj.optString("body", "")
                        val sha256 = fetchSha256FromAsset(shaUrl) ?: extractSha256FromNotes(notes)

                        val candidate = ReleaseInfo(
                            tagName = tag,
                            versionName = version,
                            title = obj.optString("name", tag),
                            releaseNotes = notes,
                            isPrerelease = prerelease,
                            publishedAt = obj.optString("published_at", ""),
                            apkDownloadUrl = apkUrl,
                            apkFileName = apkName,
                            apkSizeBytes = apkSize,
                            expectedSha256 = sha256
                        )

                        if (bestRelease == null || compareVersions(candidate.versionName, bestRelease.versionName) > 0) {
                            bestRelease = candidate
                        }
                    }

                    val currentClean = BuildConfig.VERSION_NAME.substringBefore("-")
                    if (bestRelease != null && compareVersions(bestRelease.versionName, currentClean) > 0) {
                        UpdateCheckResult.UpdateAvailable(bestRelease)
                    } else {
                        UpdateCheckResult.UpToDate(currentClean)
                    }
                }
            } catch (e: Exception) {
                UpdateCheckResult.Error(e.message ?: "Network error while checking for updates.")
            }
        }

    private fun fetchSha256FromAsset(url: String): String? {
        if (url.isBlank() || !url.startsWith("https://github.com/") && !url.startsWith("https://objects.githubusercontent.com/")) {
            return null
        }
        return try {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val text = resp.body?.string()?.trim() ?: return null
                Regex("[a-fA-F0-9]{64}").find(text)?.value?.lowercase()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractSha256FromNotes(notes: String): String? {
        return Regex("(?:sha-?256[:\\s]+)?([a-fA-F0-9]{64})", RegexOption.IGNORE_CASE)
            .find(notes)?.groupValues?.getOrNull(1)?.lowercase()
    }

    suspend fun downloadUpdateApk(
        context: Context,
        release: ReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(
                release.apkDownloadUrl.startsWith("https://github.com/") ||
                    release.apkDownloadUrl.startsWith("https://objects.githubusercontent.com/")
            ) { "Untrusted update download host" }

            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val target = File(updatesDir, release.apkFileName.ifBlank { "MinManage-${release.versionName}.apk" })
            if (target.exists()) target.delete()

            val request = Request.Builder().url(release.apkDownloadUrl).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Download failed with HTTP ${response.code}")
                }
                val body = response.body ?: throw IllegalStateException("Empty download body")
                val total = body.contentLength().takeIf { it > 0 } ?: release.apkSizeBytes
                val buf = ByteArray(32 * 1024)
                var downloaded = 0L

                body.byteStream().use { input ->
                    FileOutputStream(target).use { out ->
                        var read: Int
                        while (input.read(buf).also { read = it } != -1) {
                            out.write(buf, 0, read)
                            downloaded += read
                            onProgress(downloaded, total)
                        }
                    }
                }
            }
            target
        }
    }

    fun verifyDownloadedApk(
        context: Context,
        apkFile: File,
        expectedSha256: String?
    ): ApkVerifyResult {
        if (!apkFile.exists() || apkFile.length() == 0L) {
            return ApkVerifyResult.Invalid("Downloaded APK is missing or empty.")
        }

        // 1. Verify SHA-256 checksum against trusted release metadata
        if (!expectedSha256.isNullOrBlank()) {
            val actualSha = ToolsEngine.sha256(apkFile)
            if (!actualSha.equals(expectedSha256, ignoreCase = true)) {
                return ApkVerifyResult.Invalid("SHA-256 checksum mismatch. The file may be corrupted or tampered.")
            }
        }

        // 2. Verify package identity & signing certificate continuity
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }

        val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
            ?: return ApkVerifyResult.Invalid("Unable to parse downloaded APK package.")

        val currentBasePkg = context.packageName.removeSuffix(".debug")
        if (archiveInfo.packageName != currentBasePkg && archiveInfo.packageName != context.packageName) {
            return ApkVerifyResult.Invalid("Package ID mismatch (${archiveInfo.packageName}).")
        }

        val installedCerts = getCertDigests(pm, context.packageName, flags)
        val archiveCerts = extractCertDigests(archiveInfo)
        if (installedCerts.isNotEmpty() && archiveCerts.isNotEmpty()) {
            if (installedCerts.intersect(archiveCerts).isEmpty() && !context.packageName.endsWith(".debug")) {
                return ApkVerifyResult.Invalid("Signing certificate does not match the installed app.")
            }
        }

        return ApkVerifyResult.Valid(apkFile)
    }

    private fun getCertDigests(pm: PackageManager, pkg: String, flags: Int): Set<String> {
        return try {
            val info = pm.getPackageInfo(pkg, flags)
            extractCertDigests(info)
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun extractCertDigests(info: android.content.pm.PackageInfo): Set<String> {
        val sigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners
        } else {
            @Suppress("DEPRECATION")
            info.signatures
        } ?: return emptySet()

        return sigs.map { sig ->
            MessageDigest.getInstance("SHA-256").digest(sig.toByteArray())
                .joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    fun launchInstaller(context: Context, apkFile: File): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
