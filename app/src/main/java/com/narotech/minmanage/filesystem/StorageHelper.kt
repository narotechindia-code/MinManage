package com.narotech.minmanage.filesystem

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ThumbnailUtils
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import com.narotech.minmanage.ui.components.FileCategory
import com.narotech.minmanage.ui.components.classifyFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class StorageVolumeInfo(
    val id: String,
    val label: String,
    val path: String,
    val isRemovable: Boolean,
    val totalBytes: Long,
    val freeBytes: Long,
    val usedBytes: Long
) {
    val usedFraction: Float
        get() = if (totalBytes > 0) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class CategorySummary(
    val photosBytes: Long = 0L,
    val photosCount: Int = 0,
    val videosBytes: Long = 0L,
    val videosCount: Int = 0,
    val musicBytes: Long = 0L,
    val musicCount: Int = 0,
    val docsBytes: Long = 0L,
    val docsCount: Int = 0,
    val archivesBytes: Long = 0L,
    val archivesCount: Int = 0,
    val apksBytes: Long = 0L,
    val apksCount: Int = 0
)

object StorageHelper {

    private val thumbCache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun getCachedThumbnail(path: String): Bitmap? = thumbCache.get(path)

    suspend fun loadMediaThumbnail(
        context: Context,
        file: File,
        contentUri: Uri?,
        targetPx: Int = 240,
        signal: CancellationSignal = CancellationSignal()
    ): Bitmap? = withContext(Dispatchers.IO) {
        val key = "${file.absolutePath}_$targetPx"
        thumbCache.get(key)?.let { return@withContext it }

        val bmp: Bitmap? = try {
            val cat = classifyFile(file.name, file.isDirectory)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && contentUri != null) {
                try {
                    context.contentResolver.loadThumbnail(contentUri, Size(targetPx, targetPx), signal)
                } catch (_: Exception) {
                    decodeFallbackThumbnail(file, cat, targetPx)
                }
            } else {
                decodeFallbackThumbnail(file, cat, targetPx)
            }
        } catch (_: Exception) {
            null
        }

        if (bmp != null) {
            thumbCache.put(key, bmp)
        }
        bmp
    }

    @Suppress("DEPRECATION")
    private fun decodeFallbackThumbnail(file: File, cat: FileCategory, targetPx: Int): Bitmap? {
        return when (cat) {
            FileCategory.IMAGE -> {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, opts)
                var sample = 1
                while (opts.outWidth / sample > targetPx * 2 || opts.outHeight / sample > targetPx * 2) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
            }
            FileCategory.VIDEO -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ThumbnailUtils.createVideoThumbnail(file, Size(targetPx, targetPx), null)
                } else {
                    ThumbnailUtils.createVideoThumbnail(file.absolutePath, MediaStore.Images.Thumbnails.MINI_KIND)
                }
            }
            else -> null
        }
    }

    fun getStorageVolumes(context: Context): List<StorageVolumeInfo> {
        val result = mutableListOf<StorageVolumeInfo>()
        val seenPaths = mutableSetOf<String>()

        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
        if (storageManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            storageManager.storageVolumes.forEach { vol ->
                val dir = vol.directory ?: return@forEach
                if (!dir.exists() || !seenPaths.add(dir.absolutePath)) return@forEach
                val stats = statPath(dir)
                val label = when {
                    vol.isPrimary -> "Internal Storage"
                    else -> vol.getDescription(context) ?: "External Storage"
                }
                result.add(
                    StorageVolumeInfo(
                        id = dir.absolutePath,
                        label = label,
                        path = dir.absolutePath,
                        isRemovable = vol.isRemovable,
                        totalBytes = stats.first,
                        freeBytes = stats.second,
                        usedBytes = (stats.first - stats.second).coerceAtLeast(0L)
                    )
                )
            }
        }

        if (result.isEmpty()) {
            val primary = Environment.getExternalStorageDirectory()
            val stats = statPath(primary)
            result.add(
                StorageVolumeInfo(
                    id = primary.absolutePath,
                    label = "Internal Storage",
                    path = primary.absolutePath,
                    isRemovable = false,
                    totalBytes = stats.first,
                    freeBytes = stats.second,
                    usedBytes = (stats.first - stats.second).coerceAtLeast(0L)
                )
            )
            context.getExternalFilesDirs(null).forEach { extDir ->
                if (extDir != null) {
                    val root = extDir.absolutePath.substringBefore("/Android/data")
                    if (root.isNotBlank() && seenPaths.add(root) && root != primary.absolutePath) {
                        val f = File(root)
                        if (f.exists()) {
                            val s = statPath(f)
                            result.add(
                                StorageVolumeInfo(
                                    id = root,
                                    label = "SD Card / External",
                                    path = root,
                                    isRemovable = true,
                                    totalBytes = s.first,
                                    freeBytes = s.second,
                                    usedBytes = (s.first - s.second).coerceAtLeast(0L)
                                )
                            )
                        }
                    }
                }
            }
        }
        return result
    }

    fun statPath(dir: File): Pair<Long, Long> {
        return try {
            val stat = StatFs(dir.absolutePath)
            val total = stat.totalBytes
            val free = stat.availableBytes
            total to free
        } catch (_: Exception) {
            0L to 0L
        }
    }

    suspend fun queryMediaCategories(context: Context): CategorySummary = withContext(Dispatchers.IO) {
        var photosBytes = 0L; var photosCount = 0
        var videosBytes = 0L; var videosCount = 0
        var musicBytes = 0L; var musicCount = 0
        var docsBytes = 0L; var docsCount = 0
        var archivesBytes = 0L; var archivesCount = 0
        var apksBytes = 0L; var apksCount = 0

        try {
            val projection = arrayOf(
                MediaStore.Files.FileColumns.DATA,
                MediaStore.Files.FileColumns.SIZE,
                MediaStore.Files.FileColumns.MEDIA_TYPE
            )
            val uri = MediaStore.Files.getContentUri("external")
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATA)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
                val typeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MEDIA_TYPE)
                while (cursor.moveToNext()) {
                    val path = cursor.getString(dataCol) ?: continue
                    val size = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val mediaType = cursor.getInt(typeCol)
                    when (mediaType) {
                        MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE -> {
                            photosBytes += size; photosCount++
                        }
                        MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO -> {
                            videosBytes += size; videosCount++
                        }
                        MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO -> {
                            musicBytes += size; musicCount++
                        }
                        else -> {
                            val ext = path.substringAfterLast('.', "").lowercase()
                            when (ext) {
                                "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "csv", "rtf" -> {
                                    docsBytes += size; docsCount++
                                }
                                "zip", "7z", "tar", "gz", "tgz", "bz2", "xz", "zst", "lz4", "rar" -> {
                                    archivesBytes += size; archivesCount++
                                }
                                "apk", "apks", "xapk" -> {
                                    apksBytes += size; apksCount++
                                }
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }

        CategorySummary(
            photosBytes = photosBytes,
            photosCount = photosCount,
            videosBytes = videosBytes,
            videosCount = videosCount,
            musicBytes = musicBytes,
            musicCount = musicCount,
            docsBytes = docsBytes,
            docsCount = docsCount,
            archivesBytes = archivesBytes,
            archivesCount = archivesCount,
            apksBytes = apksBytes,
            apksCount = apksCount
        )
    }

    /**
     * Queries MediaStore for a specific category (or null for ALL items including folders),
     * attaching the real MediaStore content:// URI so Android 10+ loadThumbnail() works reliably.
     */
    suspend fun queryCategoryFiles(
        context: Context,
        category: FileCategory?
    ): List<FileEntry> = withContext(Dispatchers.IO) {
        val result = mutableListOf<FileEntry>()
        if (category == FileCategory.FOLDER) {
            val root = Environment.getExternalStorageDirectory()
            root.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") }
                ?.sortedBy { it.name.lowercase() }
                ?.forEach { result.add(FileEntry(it)) }
            return@withContext result
        }

        try {
            val baseUri: Uri = when (category) {
                FileCategory.IMAGE -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                FileCategory.VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                FileCategory.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                else -> MediaStore.Files.getContentUri("external")
            }
            val projection = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DATA
            )
            val sortOrder = "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            context.contentResolver.query(baseUri, projection, null, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATA)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val path = cursor.getString(dataCol) ?: continue
                    val file = File(path)
                    if (!file.exists() || file.isDirectory) continue
                    val fileCat = classifyFile(file.name, false)
                    if (category == null || fileCat == category) {
                        val contentUri = when (fileCat) {
                            FileCategory.IMAGE -> ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                            FileCategory.VIDEO -> ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                            FileCategory.AUDIO -> ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                            else -> ContentUris.withAppendedId(baseUri, id)
                        }
                        result.add(FileEntry(file = file, contentUri = contentUri))
                    }
                }
            }
        } catch (_: Exception) {
        }

        if (category == null) {
            val root = Environment.getExternalStorageDirectory()
            val folders = root.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") }
                ?.sortedBy { it.name.lowercase() }
                ?.map { FileEntry(it) } ?: emptyList()
            return@withContext folders + result
        }
        result
    }

    suspend fun findLargeFiles(rootDir: File, minSizeBytes: Long = 20L * 1024 * 1024, limit: Int = 100): List<File> =
        withContext(Dispatchers.IO) {
            val found = mutableListOf<File>()
            fun walk(dir: File, depth: Int) {
                if (depth > 8) return
                val children = dir.listFiles() ?: return
                for (child in children) {
                    if (child.isDirectory) {
                        val name = child.name
                        if (name == "Android" && depth == 0) continue
                        walk(child, depth + 1)
                    } else if (child.length() >= minSizeBytes) {
                        found.add(child)
                    }
                }
            }
            walk(rootDir, 0)
            found.sortedByDescending { it.length() }.take(limit)
        }
}
