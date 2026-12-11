package com.narotech.minmanage.archive

enum class ArchiveFormat(
    val id: String,
    val extension: String,
    val label: String,
    val supportsPasswordCreate: Boolean = false
) {
    ZIP("zip", "zip", "ZIP", supportsPasswordCreate = true),
    SEVEN_Z("7z", "7z", "7Z"),
    TAR("tar", "tar", "TAR"),
    TAR_GZ("tar.gz", "tar.gz", "TAR.GZ"),
    TAR_BZ2("tar.bz2", "tar.bz2", "TAR.BZ2"),
    TAR_XZ("tar.xz", "tar.xz", "TAR.XZ"),
    TAR_ZST("tar.zst", "tar.zst", "TAR.ZST"),
    TAR_LZ4("tar.lz4", "tar.lz4", "TAR.LZ4")
}

enum class CompressionLevel(val label: String, val zip4jCode: Int) {
    STORE("Store (No compression)", 0),
    FAST("Fast", 3),
    NORMAL("Normal", 5),
    MAXIMUM("Maximum", 9)
}

data class ArchiveEntryItem(
    val entryPath: String,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val compressedSizeBytes: Long,
    val lastModified: Long,
    val isEncrypted: Boolean = false
)

data class ArchiveProgress(
    val title: String = "",
    val currentFile: String = "",
    val processedFiles: Int = 0,
    val totalFiles: Int = 0,
    val processedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val etaSeconds: Long = 0L,
    val isPaused: Boolean = false
) {
    val fraction: Float
        get() = when {
            totalBytes > 0L -> (processedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            totalFiles > 0 -> (processedFiles.toFloat() / totalFiles.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
    val percent: Int get() = (fraction * 100).toInt()
}

sealed class ArchiveResult {
    data class Success(val outputPath: String, val fileCount: Int) : ArchiveResult()
    data class Cancelled(val processedFiles: Int) : ArchiveResult()
    data class PasswordRequired(val message: String = "Archive requires a password") : ArchiveResult()
    data class Error(val message: String) : ArchiveResult()
}
