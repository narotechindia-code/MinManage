package com.narotech.minmanage.tools

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.content.FileProvider
import com.narotech.minmanage.archive.ArchiveEngine
import com.narotech.minmanage.archive.ArchiveFormat
import com.narotech.minmanage.archive.ArchiveProgress
import com.narotech.minmanage.archive.ArchiveResult
import com.narotech.minmanage.archive.CompressionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

data class ApkFileInfo(
    val file: File,
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val sizeBytes: Long,
    val icon: Drawable?
)

data class DuplicateGroup(
    val sha256: String,
    val sizeBytes: Long,
    val files: List<File>
)

object ToolsEngine {

    suspend fun scanApks(context: Context, rootDir: File): List<ApkFileInfo> = withContext(Dispatchers.IO) {
        val apks = mutableListOf<File>()
        fun walk(dir: File, depth: Int) {
            if (depth > 6) return
            val children = dir.listFiles() ?: return
            for (c in children) {
                if (c.isDirectory) {
                    if (c.name == "Android" && depth == 0) continue
                    walk(c, depth + 1)
                } else if (c.extension.equals("apk", ignoreCase = true)) {
                    apks.add(c)
                }
            }
        }
        walk(rootDir, 0)

        val pm = context.packageManager
        apks.map { file ->
            val info = try {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(file.absolutePath, PackageManager.GET_META_DATA)
            } catch (_: Exception) {
                null
            }
            if (info != null) {
                info.applicationInfo?.let { appInfo ->
                    appInfo.sourceDir = file.absolutePath
                    appInfo.publicSourceDir = file.absolutePath
                }
                val label = info.applicationInfo?.loadLabel(pm)?.toString() ?: file.nameWithoutExtension
                val icon = try {
                    info.applicationInfo?.loadIcon(pm)
                } catch (_: Exception) {
                    null
                }
                val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    info.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    info.versionCode.toLong()
                }
                ApkFileInfo(
                    file = file,
                    appName = label,
                    packageName = info.packageName ?: "unknown",
                    versionName = info.versionName ?: "1.0",
                    versionCode = vCode,
                    sizeBytes = file.length(),
                    icon = icon
                )
            } else {
                ApkFileInfo(
                    file = file,
                    appName = file.nameWithoutExtension,
                    packageName = "Unparsed APK",
                    versionName = "-",
                    versionCode = 0L,
                    sizeBytes = file.length(),
                    icon = null
                )
            }
        }.sortedByDescending { it.file.lastModified() }
    }

    fun installApk(context: Context, apkFile: File): Boolean {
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

    suspend fun findDuplicates(
        rootDir: File,
        minSizeBytes: Long = 1024L,
        onStatus: (String) -> Unit = {}
    ): List<DuplicateGroup> = withContext(Dispatchers.IO) {
        onStatus("Scanning files by size...")
        val bySize = HashMap<Long, MutableList<File>>()
        fun walk(dir: File, depth: Int) {
            if (depth > 7) return
            val children = dir.listFiles() ?: return
            for (c in children) {
                if (c.name.startsWith(".")) continue
                if (c.isDirectory) {
                    if (c.name == "Android" && depth == 0) continue
                    walk(c, depth + 1)
                } else {
                    val len = c.length()
                    if (len >= minSizeBytes) {
                        bySize.getOrPut(len) { mutableListOf() }.add(c)
                    }
                }
            }
        }
        walk(rootDir, 0)

        val candidates = bySize.filterValues { it.size > 1 }
        val groups = mutableListOf<DuplicateGroup>()
        var checked = 0
        for ((size, files) in candidates) {
            checked++
            if (checked % 10 == 0) {
                onStatus("Hashing candidate group $checked / ${candidates.size}...")
            }
            val byHash = HashMap<String, MutableList<File>>()
            for (f in files) {
                val hash = sha256(f) ?: continue
                byHash.getOrPut(hash) { mutableListOf() }.add(f)
            }
            byHash.filterValues { it.size > 1 }.forEach { (hash, dupFiles) ->
                groups.add(DuplicateGroup(sha256 = hash, sizeBytes = size, files = dupFiles))
            }
        }
        groups.sortedByDescending { it.sizeBytes * (it.files.size - 1) }
    }

    fun sha256(file: File): String? {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(64 * 1024)
            FileInputStream(file).use { fis ->
                var read: Int
                while (fis.read(buf).also { read = it } != -1) {
                    digest.update(buf, 0, read)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            null
        }
    }

    data class FileChecksums(
        val md5: String,
        val sha1: String,
        val sha256: String,
        val crc32: String
    )

    suspend fun computeChecksums(file: File): FileChecksums? = withContext(Dispatchers.IO) {
        if (!file.exists() || file.isDirectory) return@withContext null
        try {
            val md5 = MessageDigest.getInstance("MD5")
            val sha1 = MessageDigest.getInstance("SHA-1")
            val sha256 = MessageDigest.getInstance("SHA-256")
            val crc = java.util.zip.CRC32()
            val buf = ByteArray(64 * 1024)
            FileInputStream(file).use { fis ->
                var read: Int
                while (fis.read(buf).also { read = it } != -1) {
                    md5.update(buf, 0, read)
                    sha1.update(buf, 0, read)
                    sha256.update(buf, 0, read)
                    crc.update(buf, 0, read)
                }
            }
            FileChecksums(
                md5 = md5.digest().joinToString("") { "%02x".format(it) },
                sha1 = sha1.digest().joinToString("") { "%02x".format(it) },
                sha256 = sha256.digest().joinToString("") { "%02x".format(it) },
                crc32 = "%08x".format(crc.value)
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun batchRename(
        files: List<File>,
        prefix: String,
        suffix: String,
        findText: String,
        replaceText: String,
        useNumbering: Boolean
    ): Int = withContext(Dispatchers.IO) {
        var count = 0
        files.forEachIndexed { idx, file ->
            if (!file.exists()) return@forEachIndexed
            val base = if (file.isDirectory) file.name else file.nameWithoutExtension
            val ext = if (file.isDirectory || file.extension.isEmpty()) "" else ".${file.extension}"
            var newBase = if (findText.isNotEmpty()) base.replace(findText, replaceText) else base
            newBase = "$prefix$newBase$suffix"
            if (useNumbering) {
                newBase = "${newBase}_${idx + 1}"
            }
            val target = File(file.parentFile, "$newBase$ext")
            if (target.absolutePath != file.absolutePath && !target.exists() && file.renameTo(target)) {
                count++
            }
        }
        count
    }

    suspend fun encryptFilesToAesZip(
        sources: List<File>,
        outputFile: File,
        password: String,
        onProgress: (ArchiveProgress) -> Unit
    ): ArchiveResult {
        require(password.isNotBlank()) { "Password must not be blank" }
        return ArchiveEngine.createArchive(
            sources = sources,
            outputFile = outputFile,
            format = ArchiveFormat.ZIP,
            level = CompressionLevel.NORMAL,
            password = password,
            onProgress = onProgress
        )
    }
}
