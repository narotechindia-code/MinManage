package com.narotech.minmanage.filesystem

import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.narotech.minmanage.data.db.MinManageDatabase
import com.narotech.minmanage.data.db.RecycleBinEntity
import com.narotech.minmanage.data.settings.ConflictPolicy
import com.narotech.minmanage.data.settings.SortField
import com.narotech.minmanage.data.settings.SortOrder
import com.narotech.minmanage.ui.components.FileCategory
import com.narotech.minmanage.ui.components.classifyFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

data class FileEntry(
    val file: File,
    val name: String = file.name,
    val path: String = file.absolutePath,
    val isDirectory: Boolean = file.isDirectory,
    val sizeBytes: Long = if (file.isDirectory) 0L else file.length(),
    val lastModified: Long = file.lastModified(),
    val childCount: Int = if (file.isDirectory) (file.list()?.size ?: 0) else 0,
    val category: FileCategory = classifyFile(file.name, file.isDirectory),
    val contentUri: Uri? = null
)

object FileOperations {

    fun listDirectory(
        dir: File,
        showHidden: Boolean,
        sortField: SortField,
        sortOrder: SortOrder,
        filterCategory: FileCategory? = null
    ): List<FileEntry> {
        val raw = dir.listFiles() ?: return emptyList()
        val filtered = raw.asSequence()
            .filter { showHidden || !it.name.startsWith(".") }
            .map { FileEntry(it) }
            .filter { filterCategory == null || it.isDirectory || it.category == filterCategory }
            .toList()

        val comparator = Comparator<FileEntry> { a, b ->
            // Folders always before files
            if (a.isDirectory != b.isDirectory) {
                return@Comparator if (a.isDirectory) -1 else 1
            }
            val cmp = when (sortField) {
                SortField.NAME -> a.name.lowercase().compareTo(b.name.lowercase())
                SortField.SIZE -> a.sizeBytes.compareTo(b.sizeBytes)
                SortField.DATE -> a.lastModified.compareTo(b.lastModified)
                SortField.TYPE -> a.name.substringAfterLast('.', "").lowercase()
                    .compareTo(b.name.substringAfterLast('.', "").lowercase())
            }
            if (sortOrder == SortOrder.ASC) cmp else -cmp
        }
        return filtered.sortedWith(comparator)
    }

    suspend fun searchFiles(
        rootDir: File,
        query: String,
        filterCategory: FileCategory? = null,
        showHidden: Boolean = false,
        maxResults: Int = 200
    ): List<FileEntry> = withContext(Dispatchers.IO) {
        val q = query.trim().lowercase()
        if (q.isEmpty() && filterCategory == null) return@withContext emptyList()
        val results = mutableListOf<FileEntry>()
        val queue = ArrayDeque<File>()
        queue.add(rootDir)

        while (queue.isNotEmpty() && results.size < maxResults) {
            val current = queue.removeFirst()
            val children = current.listFiles() ?: continue
            for (child in children) {
                if (!showHidden && child.name.startsWith(".")) continue
                if (child.isDirectory) {
                    if (child.name == "Android" && current.absolutePath == rootDir.absolutePath) {
                        // Avoid scanning restricted Android/data & obb during general search
                        continue
                    }
                    queue.add(child)
                }
                val entry = FileEntry(child)
                val matchesQuery = q.isEmpty() || child.name.lowercase().contains(q)
                val matchesCategory = filterCategory == null || (!child.isDirectory && entry.category == filterCategory)
                if (matchesQuery && matchesCategory) {
                    results.add(entry)
                    if (results.size >= maxResults) break
                }
            }
        }
        results
    }

    fun getMimeType(file: File): String {
        val ext = file.extension.lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
    }

    fun openWithSystem(context: Context, file: File): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, getMimeType(file))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open ${file.name}"))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareFiles(context: Context, files: List<File>): Boolean {
        if (files.isEmpty()) return false
        return try {
            val uris = ArrayList(files.map {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it)
            })
            val intent = if (uris.size == 1) {
                Intent(Intent.ACTION_SEND).apply {
                    type = getMimeType(files.first())
                    putExtra(Intent.EXTRA_STREAM, uris.first())
                }
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "*/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                }
            }.apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share"))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun resolveConflict(target: File, policy: ConflictPolicy): File? {
        if (!target.exists()) return target
        return when (policy) {
            ConflictPolicy.OVERWRITE -> target
            ConflictPolicy.SKIP -> null
            ConflictPolicy.KEEP_BOTH, ConflictPolicy.ASK -> {
                val parent = target.parentFile ?: return target
                val base = if (target.isDirectory) target.name else target.nameWithoutExtension
                val ext = if (target.isDirectory || target.extension.isEmpty()) "" else ".${target.extension}"
                var index = 1
                var candidate = File(parent, "$base ($index)$ext")
                while (candidate.exists()) {
                    index++
                    candidate = File(parent, "$base ($index)$ext")
                }
                candidate
            }
        }
    }

    suspend fun copyRecursively(
        src: File,
        destDir: File,
        policy: ConflictPolicy = ConflictPolicy.KEEP_BOTH
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val target = resolveConflict(File(destDir, src.name), policy) ?: return@withContext true
            if (src.isDirectory) {
                if (target.absolutePath.startsWith(src.absolutePath + File.separator)) return@withContext false
                target.mkdirs()
                src.listFiles()?.forEach { child ->
                    copyRecursively(child, target, policy)
                }
            } else {
                src.inputStream().use { input ->
                    target.outputStream().use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                }
            }
            true
        } catch (_: IOException) {
            false
        }
    }

    suspend fun moveRecursively(
        src: File,
        destDir: File,
        policy: ConflictPolicy = ConflictPolicy.KEEP_BOTH
    ): Boolean = withContext(Dispatchers.IO) {
        val target = resolveConflict(File(destDir, src.name), policy) ?: return@withContext true
        if (target.exists() && policy == ConflictPolicy.OVERWRITE) {
            target.deleteRecursively()
        }
        if (src.renameTo(target)) {
            true
        } else {
            val copied = copyRecursively(src, destDir, policy)
            if (copied) src.deleteRecursively() else false
        }
    }

    suspend fun moveToRecycleBin(
        context: Context,
        file: File
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            if (!file.exists()) return@withContext false
            val trashRoot = File(context.getExternalFilesDir(null) ?: context.filesDir, ".recycle_bin")
            trashRoot.mkdirs()
            val trashedFile = File(trashRoot, "${System.currentTimeMillis()}_${file.name}")
            val size = calculateSize(file)
            val isDir = file.isDirectory

            var moved = file.renameTo(trashedFile)
            if (!moved) {
                moved = copyFileOrDirDirect(file, trashedFile)
                if (moved && trashedFile.exists()) {
                    file.deleteRecursively()
                } else {
                    trashedFile.deleteRecursively()
                    moved = false
                }
            }
            if (moved) {
                val db = MinManageDatabase.getInstance(context)
                db.recycleBinDao().insert(
                    RecycleBinEntity(
                        originalPath = file.absolutePath,
                        trashedPath = trashedFile.absolutePath,
                        name = file.name,
                        isDirectory = isDir,
                        sizeBytes = size
                    )
                )
                MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), null, null)
            }
            moved
        } catch (_: Exception) {
            false
        }
    }

    private fun copyFileOrDirDirect(src: File, dst: File): Boolean {
        return try {
            if (src.isDirectory) {
                dst.mkdirs()
                src.listFiles()?.forEach { child ->
                    if (!copyFileOrDirDirect(child, File(dst, child.name))) return false
                }
                true
            } else {
                dst.parentFile?.mkdirs()
                src.inputStream().use { input ->
                    dst.outputStream().use { out ->
                        input.copyTo(out, bufferSize = 64 * 1024)
                    }
                }
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun restoreFromRecycleBin(context: Context, item: RecycleBinEntity): Boolean =
        withContext(Dispatchers.IO) {
            val trashed = File(item.trashedPath)
            if (!trashed.exists()) {
                MinManageDatabase.getInstance(context).recycleBinDao().deleteById(item.id)
                return@withContext false
            }
            val orig = File(item.originalPath)
            orig.parentFile?.mkdirs()
            val target = resolveConflict(orig, ConflictPolicy.KEEP_BOTH) ?: orig
            val ok = if (trashed.renameTo(target)) true else {
                val copied = copyRecursively(trashed, target.parentFile!!, ConflictPolicy.KEEP_BOTH)
                if (copied) trashed.deleteRecursively() else false
            }
            if (ok) {
                MinManageDatabase.getInstance(context).recycleBinDao().deleteById(item.id)
            }
            ok
        }

    fun calculateSize(file: File): Long {
        if (!file.exists()) return 0L
        if (!file.isDirectory) return file.length()
        var total = 0L
        file.listFiles()?.forEach { child ->
            total += calculateSize(child)
        }
        return total
    }
}
