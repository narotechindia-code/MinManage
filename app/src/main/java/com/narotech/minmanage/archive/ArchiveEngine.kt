package com.narotech.minmanage.archive

import com.github.junrar.Archive as RarArchive
import com.github.junrar.exception.UnsupportedRarV5Exception
import com.github.luben.zstd.ZstdInputStream
import com.github.luben.zstd.ZstdOutputStream
import com.narotech.minmanage.data.settings.ConflictPolicy
import com.narotech.minmanage.filesystem.FileOperations
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.exception.ZipException
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.CompressionLevel as Zip4jLevel
import net.lingala.zip4j.model.enums.CompressionMethod
import net.lingala.zip4j.model.enums.EncryptionMethod
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorOutputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream
import org.apache.commons.compress.compressors.lz4.FramedLZ4CompressorInputStream
import org.apache.commons.compress.compressors.lz4.FramedLZ4CompressorOutputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorOutputStream
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

class ArchiveTaskController {
    val cancelled = AtomicBoolean(false)
    val paused = AtomicBoolean(false)

    fun cancel() { cancelled.set(true) }
    fun togglePause() { paused.set(!paused.get()) }
}

object ArchiveEngine {

    fun isSupportedArchive(file: File): Boolean {
        val name = file.name.lowercase(Locale.ROOT)
        return listOf(
            ".zip", ".jar", ".7z", ".tar",
            ".tar.gz", ".tgz", ".gz",
            ".tar.bz2", ".tbz2", ".bz2",
            ".tar.xz", ".txz", ".xz",
            ".tar.zst", ".tzst", ".zst",
            ".tar.lz4", ".lz4", ".rar"
        ).any { name.endsWith(it) }
    }

    suspend fun listEntries(
        archiveFile: File,
        password: String? = null
    ): Result<List<ArchiveEntryItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val lower = archiveFile.name.lowercase(Locale.ROOT)
            when {
                lower.endsWith(".zip") || lower.endsWith(".jar") -> listZip(archiveFile, password)
                lower.endsWith(".7z") -> list7z(archiveFile, password)
                isTarFamily(lower) -> listTar(archiveFile, lower)
                lower.endsWith(".rar") -> listRar(archiveFile)
                isSingleCompressed(lower) -> {
                    val innerName = stripCompressionExt(archiveFile.name)
                    listOf(
                        ArchiveEntryItem(
                            entryPath = innerName,
                            name = innerName,
                            isDirectory = false,
                            sizeBytes = -1L,
                            compressedSizeBytes = archiveFile.length(),
                            lastModified = archiveFile.lastModified()
                        )
                    )
                }
                else -> throw IllegalArgumentException("Unsupported archive format: ${archiveFile.name}")
            }
        }
    }

    suspend fun testArchive(
        archiveFile: File,
        password: String? = null
    ): Result<Int> = withContext(Dispatchers.IO) {
        listEntries(archiveFile, password).map { it.size }
    }

    suspend fun extract(
        archiveFile: File,
        destinationDir: File,
        selectedEntryPaths: Set<String>? = null,
        password: String? = null,
        conflictPolicy: ConflictPolicy = ConflictPolicy.KEEP_BOTH,
        controller: ArchiveTaskController = ArchiveTaskController(),
        onProgress: (ArchiveProgress) -> Unit
    ): ArchiveResult = withContext(Dispatchers.IO) {
        try {
            destinationDir.mkdirs()
            val lower = archiveFile.name.lowercase(Locale.ROOT)
            when {
                lower.endsWith(".zip") || lower.endsWith(".jar") -> extractZip(
                    archiveFile, destinationDir, selectedEntryPaths, password, conflictPolicy, controller, onProgress
                )
                lower.endsWith(".7z") -> extract7z(
                    archiveFile, destinationDir, selectedEntryPaths, password, conflictPolicy, controller, onProgress
                )
                isTarFamily(lower) -> extractTar(
                    archiveFile, lower, destinationDir, selectedEntryPaths, conflictPolicy, controller, onProgress
                )
                lower.endsWith(".rar") -> extractRar(
                    archiveFile, destinationDir, selectedEntryPaths, password, conflictPolicy, controller, onProgress
                )
                isSingleCompressed(lower) -> extractSingleCompressed(
                    archiveFile, destinationDir, conflictPolicy, controller, onProgress
                )
                else -> ArchiveResult.Error("Unsupported archive format: ${archiveFile.name}")
            }
        } catch (e: ZipException) {
            if (e.type == ZipException.Type.WRONG_PASSWORD || e.message?.contains("password", true) == true) {
                ArchiveResult.PasswordRequired("Incorrect or missing password")
            } else {
                ArchiveResult.Error(e.message ?: "ZIP extraction failed")
            }
        } catch (e: UnsupportedRarV5Exception) {
            ArchiveResult.Error("RAR5 format is not supported by pure-Java junrar. Please use ZIP, 7Z, or RAR4.")
        } catch (e: Exception) {
            val msg = e.message ?: "Extraction failed"
            if (msg.contains("password", true) || msg.contains("encrypted", true)) {
                ArchiveResult.PasswordRequired(msg)
            } else {
                ArchiveResult.Error(msg)
            }
        }
    }

    suspend fun extractSingleEntryToCache(
        archiveFile: File,
        entryPath: String,
        cacheDir: File,
        password: String? = null
    ): File? = withContext(Dispatchers.IO) {
        val outDir = File(cacheDir, "archive_preview_${System.currentTimeMillis()}").apply { mkdirs() }
        val result = extract(
            archiveFile = archiveFile,
            destinationDir = outDir,
            selectedEntryPaths = setOf(entryPath),
            password = password,
            conflictPolicy = ConflictPolicy.OVERWRITE,
            onProgress = {}
        )
        if (result is ArchiveResult.Success) {
            val target = File(outDir, entryPath.trimStart('/'))
            if (target.exists() && target.isFile) target else null
        } else null
    }

    suspend fun createArchive(
        sources: List<File>,
        outputFile: File,
        format: ArchiveFormat,
        level: CompressionLevel = CompressionLevel.NORMAL,
        password: String? = null,
        controller: ArchiveTaskController = ArchiveTaskController(),
        onProgress: (ArchiveProgress) -> Unit
    ): ArchiveResult = withContext(Dispatchers.IO) {
        try {
            outputFile.parentFile?.mkdirs()
            val allFiles = collectSourceFiles(sources)
            val totalBytes = allFiles.sumOf { if (it.file.isFile) it.file.length() else 0L }
            val totalFiles = allFiles.size

            when (format) {
                ArchiveFormat.ZIP -> createZip(
                    allFiles, outputFile, level, password, totalBytes, totalFiles, controller, onProgress
                )
                ArchiveFormat.SEVEN_Z -> create7z(
                    allFiles, outputFile, totalBytes, totalFiles, controller, onProgress
                )
                ArchiveFormat.TAR,
                ArchiveFormat.TAR_GZ,
                ArchiveFormat.TAR_BZ2,
                ArchiveFormat.TAR_XZ,
                ArchiveFormat.TAR_ZST,
                ArchiveFormat.TAR_LZ4 -> createTarFamily(
                    allFiles, outputFile, format, totalBytes, totalFiles, controller, onProgress
                )
            }
        } catch (e: Exception) {
            outputFile.delete()
            ArchiveResult.Error(e.message ?: "Archive creation failed")
        }
    }

    // --- Listing helpers ---

    private fun listZip(file: File, password: String?): List<ArchiveEntryItem> {
        val zip = ZipFile(file)
        if (!password.isNullOrEmpty()) zip.setPassword(password.toCharArray())
        return zip.fileHeaders.map { h ->
            ArchiveEntryItem(
                entryPath = h.fileName.trimEnd('/'),
                name = h.fileName.trimEnd('/').substringAfterLast('/'),
                isDirectory = h.isDirectory,
                sizeBytes = h.uncompressedSize,
                compressedSizeBytes = h.compressedSize,
                lastModified = h.lastModifiedTimeEpoch,
                isEncrypted = h.isEncrypted
            )
        }
    }

    private fun list7z(file: File, password: String?): List<ArchiveEntryItem> {
        val builder = SevenZFile.builder().setFile(file)
        if (!password.isNullOrEmpty()) builder.setPassword(password.toCharArray())
        return builder.get().use { sz ->
            val list = mutableListOf<ArchiveEntryItem>()
            var entry: SevenZArchiveEntry? = sz.nextEntry
            while (entry != null) {
                val clean = entry.name.trimEnd('/')
                list.add(
                    ArchiveEntryItem(
                        entryPath = clean,
                        name = clean.substringAfterLast('/'),
                        isDirectory = entry.isDirectory,
                        sizeBytes = entry.size,
                        compressedSizeBytes = entry.size,
                        lastModified = if (entry.hasLastModifiedDate) entry.lastModifiedDate.time else 0L
                    )
                )
                entry = sz.nextEntry
            }
            list
        }
    }

    private fun listTar(file: File, lower: String): List<ArchiveEntryItem> {
        return openTarInputStream(file, lower).use { tar ->
            val list = mutableListOf<ArchiveEntryItem>()
            var entry: TarArchiveEntry? = tar.nextEntry
            while (entry != null) {
                val clean = entry.name.trimEnd('/')
                if (clean.isNotEmpty()) {
                    list.add(
                        ArchiveEntryItem(
                            entryPath = clean,
                            name = clean.substringAfterLast('/'),
                            isDirectory = entry.isDirectory,
                            sizeBytes = entry.size,
                            compressedSizeBytes = entry.size,
                            lastModified = entry.modTime?.time ?: 0L
                        )
                    )
                }
                entry = tar.nextEntry
            }
            list
        }
    }

    private fun listRar(file: File): List<ArchiveEntryItem> {
        return RarArchive(file).use { rar ->
            rar.fileHeaders.map { h ->
                val clean = h.fileName.replace('\\', '/').trimEnd('/')
                ArchiveEntryItem(
                    entryPath = clean,
                    name = clean.substringAfterLast('/'),
                    isDirectory = h.isDirectory,
                    sizeBytes = h.fullUnpackSize,
                    compressedSizeBytes = h.fullPackSize,
                    lastModified = h.mTime?.time ?: 0L,
                    isEncrypted = h.isEncrypted
                )
            }
        }
    }

    // --- Extraction helpers ---

    private suspend fun extractZip(
        archiveFile: File,
        destDir: File,
        selected: Set<String>?,
        password: String?,
        policy: ConflictPolicy,
        controller: ArchiveTaskController,
        onProgress: (ArchiveProgress) -> Unit
    ): ArchiveResult {
        val zip = ZipFile(archiveFile)
        if (zip.isEncrypted) {
            if (password.isNullOrEmpty()) return ArchiveResult.PasswordRequired()
            zip.setPassword(password.toCharArray())
        }
        val headers = zip.fileHeaders.filter { h ->
            selected == null || matchesSelection(h.fileName.trimEnd('/'), selected)
        }
        val totalBytes = headers.sumOf { it.uncompressedSize.coerceAtLeast(0L) }
        val totalFiles = headers.size
        var processedBytes = 0L
        var processedFiles = 0
        val startMs = System.currentTimeMillis()
        val buf = ByteArray(32 * 1024)

        for (h in headers) {
            if (controller.cancelled.get()) return ArchiveResult.Cancelled(processedFiles)
            waitWhilePaused(controller, onProgress, archiveFile.name, h.fileName, processedFiles, totalFiles, processedBytes, totalBytes)
            val target = safeResolve(destDir, h.fileName) ?: continue
            if (h.isDirectory) {
                target.mkdirs()
                processedFiles++
                continue
            }
            val resolved = FileOperations.resolveConflict(target, policy)
            if (resolved == null) {
                processedFiles++
                continue
            }
            resolved.parentFile?.mkdirs()
            zip.getInputStream(h).use { input ->
                FileOutputStream(resolved).use { out ->
                    var read: Int
                    while (input.read(buf).also { read = it } != -1) {
                        if (controller.cancelled.get()) return ArchiveResult.Cancelled(processedFiles)
                        waitWhilePaused(controller, onProgress, archiveFile.name, h.fileName, processedFiles, totalFiles, processedBytes, totalBytes)
                        out.write(buf, 0, read)
                        processedBytes += read
                        emitProgress(
                            "Extracting ${archiveFile.name}", h.fileName.substringAfterLast('/'),
                            processedFiles, totalFiles, processedBytes, totalBytes, startMs, false, onProgress
                        )
                    }
                }
            }
            processedFiles++
        }
        return ArchiveResult.Success(destDir.absolutePath, processedFiles)
    }

    private suspend fun extract7z(
        archiveFile: File,
        destDir: File,
        selected: Set<String>?,
        password: String?,
        policy: ConflictPolicy,
        controller: ArchiveTaskController,
        onProgress: (ArchiveProgress) -> Unit
    ): ArchiveResult {
        val builder = SevenZFile.builder().setFile(archiveFile)
        if (!password.isNullOrEmpty()) builder.setPassword(password.toCharArray())
        builder.get().use { sz ->
            val entries = sz.entries.toList()
            val totalBytes = entries.filter {
                selected == null || matchesSelection(it.name.trimEnd('/'), selected)
            }.sumOf { it.size.coerceAtLeast(0L) }
            val totalFiles = entries.size
            var processedBytes = 0L
            var processedFiles = 0
            val startMs = System.currentTimeMillis()
            val buf = ByteArray(32 * 1024)

            var entry: SevenZArchiveEntry? = sz.nextEntry
            while (entry != null) {
                if (controller.cancelled.get()) return ArchiveResult.Cancelled(processedFiles)
                val clean = entry.name.trimEnd('/')
                if (selected == null || matchesSelection(clean, selected)) {
                    val target = safeResolve(destDir, entry.name)
                    if (target != null) {
                        if (entry.isDirectory) {
                            target.mkdirs()
                        } else {
                            val resolved = FileOperations.resolveConflict(target, policy)
                            if (resolved != null) {
                                resolved.parentFile?.mkdirs()
                                FileOutputStream(resolved).use { out ->
                                    var read: Int
                                    while (sz.read(buf).also { read = it } > 0) {
                                        if (controller.cancelled.get()) return ArchiveResult.Cancelled(processedFiles)
                                        waitWhilePaused(controller, onProgress, archiveFile.name, clean, processedFiles, totalFiles, processedBytes, totalBytes)
                                        out.write(buf, 0, read)
                                        processedBytes += read
                                        emitProgress(
                                            "Extracting ${archiveFile.name}", clean.substringAfterLast('/'),
                                            processedFiles, totalFiles, processedBytes, totalBytes, startMs, false, onProgress
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                processedFiles++
                entry = sz.nextEntry
            }
            return ArchiveResult.Success(destDir.absolutePath, processedFiles)
        }
    }

    private suspend fun extractTar(
        archiveFile: File,
        lower: String,
        destDir: File,
        selected: Set<String>?,
        policy: ConflictPolicy,
        controller: ArchiveTaskController,
        onProgress: (ArchiveProgress) -> Unit
    ): ArchiveResult {
        val totalBytes = archiveFile.length() * 2L
        var processedBytes = 0L
        var processedFiles = 0
        val startMs = System.currentTimeMillis()
        val buf = ByteArray(32 * 1024)

        openTarInputStream(archiveFile, lower).use { tar ->
            var entry: TarArchiveEntry? = tar.nextEntry
            while (entry != null) {
                if (controller.cancelled.get()) return ArchiveResult.Cancelled(processedFiles)
                val clean = entry.name.trimEnd('/')
                if (clean.isNotEmpty() && (selected == null || matchesSelection(clean, selected))) {
                    val target = safeResolve(destDir, entry.name)
                    if (target != null) {
                        if (entry.isDirectory) {
                            target.mkdirs()
                        } else {
                            val resolved = FileOperations.resolveConflict(target, policy)
                            if (resolved != null) {
                                resolved.parentFile?.mkdirs()
                                FileOutputStream(resolved).use { out ->
                                    var read: Int
                                    while (tar.read(buf).also { read = it } != -1) {
                                        if (controller.cancelled.get()) return ArchiveResult.Cancelled(processedFiles)
                                        waitWhilePaused(controller, onProgress, archiveFile.name, clean, processedFiles, 0, processedBytes, totalBytes)
                                        out.write(buf, 0, read)
                                        processedBytes += read
                                        emitProgress(
                                            "Extracting ${archiveFile.name}", clean.substringAfterLast('/'),
                                            processedFiles, 0, processedBytes, totalBytes, startMs, false, onProgress
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                processedFiles++
                entry = tar.nextEntry
            }
        }
        return ArchiveResult.Success(destDir.absolutePath, processedFiles)
    }

    private suspend fun extractRar(
        archiveFile: File,
        destDir: File,
        selected: Set<String>?,
        password: String?,
        policy: ConflictPolicy,
        controller: ArchiveTaskController,
        onProgress: (ArchiveProgress) -> Unit
    ): ArchiveResult {
        RarArchive(archiveFile, password).use { rar ->
            if (rar.isEncrypted && password.isNullOrEmpty()) {
                return ArchiveResult.PasswordRequired()
            }
            val headers = rar.fileHeaders
            val totalFiles = headers.size
            val totalBytes = headers.sumOf { it.fullUnpackSize.coerceAtLeast(0L) }
            var processedBytes = 0L
            var processedFiles = 0
            val startMs = System.currentTimeMillis()

            for (h in headers) {
                if (controller.cancelled.get()) return ArchiveResult.Cancelled(processedFiles)
                val clean = h.fileName.replace('\\', '/').trimEnd('/')
                if (selected == null || matchesSelection(clean, selected)) {
                    val target = safeResolve(destDir, clean)
                    if (target != null) {
                        if (h.isDirectory) {
                            target.mkdirs()
                        } else {
                            val resolved = FileOperations.resolveConflict(target, policy)
                            if (resolved != null) {
                                resolved.parentFile?.mkdirs()
                                FileOutputStream(resolved).use { out ->
                                    rar.extractFile(h, out)
                                }
                                processedBytes += h.fullUnpackSize.coerceAtLeast(0L)
                            }
                        }
                    }
                }
                processedFiles++
                emitProgress(
                    "Extracting ${archiveFile.name}", clean.substringAfterLast('/'),
                    processedFiles, totalFiles, processedBytes, totalBytes, startMs, false, onProgress
                )
            }
            return ArchiveResult.Success(destDir.absolutePath, processedFiles)
        }
    }

    private suspend fun extractSingleCompressed(
        archiveFile: File,
        destDir: File,
        policy: ConflictPolicy,
        controller: ArchiveTaskController,
        onProgress: (ArchiveProgress) -> Unit
    ): ArchiveResult {
        val outName = stripCompressionExt(archiveFile.name)
        val target = FileOperations.resolveConflict(File(destDir, outName), policy)
            ?: return ArchiveResult.Success(destDir.absolutePath, 0)
        val lower = archiveFile.name.lowercase(Locale.ROOT)
        val startMs = System.currentTimeMillis()
        val buf = ByteArray(32 * 1024)
        var processed = 0L
        val estimatedTotal = archiveFile.length() * 2L

        openDecompressorStream(archiveFile, lower).use { input ->
            FileOutputStream(target).use { out ->
                var read: Int
                while (input.read(buf).also { read = it } != -1) {
                    if (controller.cancelled.get()) return ArchiveResult.Cancelled(0)
                    out.write(buf, 0, read)
                    processed += read
                    emitProgress(
                        "Decompressing ${archiveFile.name}", outName,
                        0, 1, processed, estimatedTotal, startMs, false, onProgress
                    )
                }
            }
        }
        return ArchiveResult.Success(destDir.absolutePath, 1)
    }

    // --- Creation helpers ---

    private data class SourceEntry(val file: File, val relativePath: String)

    private fun collectSourceFiles(sources: List<File>): List<SourceEntry> {
        val list = mutableListOf<SourceEntry>()
        for (src in sources) {
            if (!src.exists()) continue
            val baseName = src.name
            if (src.isDirectory) {
                fun walk(dir: File, prefix: String) {
                    list.add(SourceEntry(dir, "$prefix/"))
                    dir.listFiles()?.forEach { child ->
                        val rel = "$prefix/${child.name}"
                        if (child.isDirectory) walk(child, rel)
                        else list.add(SourceEntry(child, rel))
                    }
                }
                walk(src, baseName)
            } else {
                list.add(SourceEntry(src, baseName))
            }
        }
        return list
    }

    private suspend fun createZip(
        entries: List<SourceEntry>,
        outputFile: File,
        level: CompressionLevel,
        password: String?,
        totalBytes: Long,
        totalFiles: Int,
        controller: ArchiveTaskController,
        onProgress: (ArchiveProgress) -> Unit
    ): ArchiveResult {
        if (outputFile.exists()) outputFile.delete()
        val zip = if (!password.isNullOrEmpty()) {
            ZipFile(outputFile, password.toCharArray())
        } else {
            ZipFile(outputFile)
        }
        val baseParams = ZipParameters().apply {
            compressionMethod = if (level == CompressionLevel.STORE) CompressionMethod.STORE else CompressionMethod.DEFLATE
            compressionLevel = when (level) {
                CompressionLevel.STORE -> Zip4jLevel.NO_COMPRESSION
                CompressionLevel.FAST -> Zip4jLevel.FAST
                CompressionLevel.NORMAL -> Zip4jLevel.NORMAL
                CompressionLevel.MAXIMUM -> Zip4jLevel.MAXIMUM
            }
            if (!password.isNullOrEmpty()) {
                isEncryptFiles = true
                encryptionMethod = EncryptionMethod.AES
                aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
            }
        }

        var processedFiles = 0
        var processedBytes = 0L
        val startMs = System.currentTimeMillis()

        for (item in entries) {
            if (controller.cancelled.get()) {
                outputFile.delete()
                return ArchiveResult.Cancelled(processedFiles)
            }
            waitWhilePaused(controller, onProgress, "Creating ${outputFile.name}", item.relativePath, processedFiles, totalFiles, processedBytes, totalBytes)
            val params = ZipParameters(baseParams).apply {
                fileNameInZip = item.relativePath
            }
            if (item.file.isFile) {
                FileInputStream(item.file).use { fis ->
                    zip.addStream(fis, params)
                }
                processedBytes += item.file.length()
            }
            processedFiles++
            emitProgress(
                "Creating ${outputFile.name}", item.file.name,
                processedFiles, totalFiles, processedBytes, totalBytes, startMs, false, onProgress
            )
        }
        return ArchiveResult.Success(outputFile.absolutePath, processedFiles)
    }

    private suspend fun create7z(
        entries: List<SourceEntry>,
        outputFile: File,
        totalBytes: Long,
        totalFiles: Int,
        controller: ArchiveTaskController,
        onProgress: (ArchiveProgress) -> Unit
    ): ArchiveResult {
        if (outputFile.exists()) outputFile.delete()
        var processedFiles = 0
        var processedBytes = 0L
        val startMs = System.currentTimeMillis()
        val buf = ByteArray(32 * 1024)

        SevenZOutputFile(outputFile).use { sz ->
            for (item in entries) {
                if (controller.cancelled.get()) {
                    outputFile.delete()
                    return ArchiveResult.Cancelled(processedFiles)
                }
                val entry = sz.createArchiveEntry(item.file, item.relativePath)
                sz.putArchiveEntry(entry)
                if (item.file.isFile) {
                    FileInputStream(item.file).use { fis ->
                        var read: Int
                        while (fis.read(buf).also { read = it } != -1) {
                            if (controller.cancelled.get()) {
                                outputFile.delete()
                                return ArchiveResult.Cancelled(processedFiles)
                            }
                            sz.write(buf, 0, read)
                            processedBytes += read
                            emitProgress(
                                "Creating ${outputFile.name}", item.file.name,
                                processedFiles, totalFiles, processedBytes, totalBytes, startMs, false, onProgress
                            )
                        }
                    }
                }
                sz.closeArchiveEntry()
                processedFiles++
            }
            sz.finish()
        }
        return ArchiveResult.Success(outputFile.absolutePath, processedFiles)
    }

    private suspend fun createTarFamily(
        entries: List<SourceEntry>,
        outputFile: File,
        format: ArchiveFormat,
        totalBytes: Long,
        totalFiles: Int,
        controller: ArchiveTaskController,
        onProgress: (ArchiveProgress) -> Unit
    ): ArchiveResult {
        if (outputFile.exists()) outputFile.delete()
        var processedFiles = 0
        var processedBytes = 0L
        val startMs = System.currentTimeMillis()
        val buf = ByteArray(32 * 1024)

        openTarOutputStream(outputFile, format).use { tar ->
            tar.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX)
            tar.setBigNumberMode(TarArchiveOutputStream.BIGNUMBER_POSIX)
            for (item in entries) {
                if (controller.cancelled.get()) {
                    outputFile.delete()
                    return ArchiveResult.Cancelled(processedFiles)
                }
                val entry = tar.createArchiveEntry(item.file, item.relativePath)
                tar.putArchiveEntry(entry)
                if (item.file.isFile) {
                    FileInputStream(item.file).use { fis ->
                        var read: Int
                        while (fis.read(buf).also { read = it } != -1) {
                            if (controller.cancelled.get()) {
                                outputFile.delete()
                                return ArchiveResult.Cancelled(processedFiles)
                            }
                            tar.write(buf, 0, read)
                            processedBytes += read
                            emitProgress(
                                "Creating ${outputFile.name}", item.file.name,
                                processedFiles, totalFiles, processedBytes, totalBytes, startMs, false, onProgress
                            )
                        }
                    }
                }
                tar.closeArchiveEntry()
                processedFiles++
            }
            tar.finish()
        }
        return ArchiveResult.Success(outputFile.absolutePath, processedFiles)
    }

    // --- Stream & Path Utilities ---

    private fun isTarFamily(lower: String): Boolean =
        lower.endsWith(".tar") || lower.endsWith(".tar.gz") || lower.endsWith(".tgz") ||
            lower.endsWith(".tar.bz2") || lower.endsWith(".tbz2") ||
            lower.endsWith(".tar.xz") || lower.endsWith(".txz") ||
            lower.endsWith(".tar.zst") || lower.endsWith(".tzst") ||
            lower.endsWith(".tar.lz4")

    private fun isSingleCompressed(lower: String): Boolean =
        !isTarFamily(lower) && (lower.endsWith(".gz") || lower.endsWith(".bz2") ||
            lower.endsWith(".xz") || lower.endsWith(".zst") || lower.endsWith(".lz4"))

    private fun stripCompressionExt(name: String): String {
        val idx = name.lastIndexOf('.')
        return if (idx > 0) name.substring(0, idx) else "${name}_out"
    }

    private fun openDecompressorStream(file: File, lower: String): InputStream {
        val bis = BufferedInputStream(FileInputStream(file), 64 * 1024)
        return when {
            lower.endsWith(".gz") || lower.endsWith(".tgz") -> GzipCompressorInputStream(bis)
            lower.endsWith(".bz2") || lower.endsWith(".tbz2") -> BZip2CompressorInputStream(bis)
            lower.endsWith(".xz") || lower.endsWith(".txz") -> XZCompressorInputStream(bis)
            lower.endsWith(".zst") || lower.endsWith(".tzst") -> ZstdInputStream(bis)
            lower.endsWith(".lz4") -> FramedLZ4CompressorInputStream(bis)
            else -> bis
        }
    }

    private fun openTarInputStream(file: File, lower: String): TarArchiveInputStream {
        return TarArchiveInputStream(openDecompressorStream(file, lower))
    }

    private fun openTarOutputStream(file: File, format: ArchiveFormat): TarArchiveOutputStream {
        val bos = BufferedOutputStream(FileOutputStream(file), 64 * 1024)
        val compressed: OutputStream = when (format) {
            ArchiveFormat.TAR -> bos
            ArchiveFormat.TAR_GZ -> GzipCompressorOutputStream(bos)
            ArchiveFormat.TAR_BZ2 -> BZip2CompressorOutputStream(bos)
            ArchiveFormat.TAR_XZ -> XZCompressorOutputStream(bos)
            ArchiveFormat.TAR_ZST -> ZstdOutputStream(bos)
            ArchiveFormat.TAR_LZ4 -> FramedLZ4CompressorOutputStream(bos)
            else -> bos
        }
        return TarArchiveOutputStream(compressed)
    }

    private fun safeResolve(destDir: File, entryName: String): File? {
        val cleaned = entryName.replace('\\', '/').trimStart('/')
        if (cleaned.isEmpty()) return null
        val target = File(destDir, cleaned)
        val destCanonical = destDir.canonicalPath
        val targetCanonical = target.canonicalPath
        if (targetCanonical != destCanonical && !targetCanonical.startsWith(destCanonical + File.separator)) {
            return null // Zip Slip protection
        }
        return target
    }

    private fun matchesSelection(entryPath: String, selected: Set<String>): Boolean {
        return selected.any { sel -> entryPath == sel || entryPath.startsWith("$sel/") }
    }

    private suspend fun waitWhilePaused(
        controller: ArchiveTaskController,
        onProgress: (ArchiveProgress) -> Unit,
        title: String,
        currentFile: String,
        processedFiles: Int,
        totalFiles: Int,
        processedBytes: Long,
        totalBytes: Long
    ) {
        while (controller.paused.get() && !controller.cancelled.get()) {
            onProgress(
                ArchiveProgress(
                    title = title,
                    currentFile = currentFile,
                    processedFiles = processedFiles,
                    totalFiles = totalFiles,
                    processedBytes = processedBytes,
                    totalBytes = totalBytes,
                    isPaused = true
                )
            )
            delay(150L)
        }
    }

    private fun emitProgress(
        title: String,
        currentFile: String,
        processedFiles: Int,
        totalFiles: Int,
        processedBytes: Long,
        totalBytes: Long,
        startMs: Long,
        isPaused: Boolean,
        onProgress: (ArchiveProgress) -> Unit
    ) {
        val elapsedSec = ((System.currentTimeMillis() - startMs) / 1000.0).coerceAtLeast(0.1)
        val speed = (processedBytes / elapsedSec).toLong()
        val remainingBytes = (totalBytes - processedBytes).coerceAtLeast(0L)
        val eta = if (speed > 0) remainingBytes / speed else 0L
        onProgress(
            ArchiveProgress(
                title = title,
                currentFile = currentFile,
                processedFiles = processedFiles,
                totalFiles = totalFiles,
                processedBytes = processedBytes,
                totalBytes = totalBytes,
                speedBytesPerSec = speed,
                etaSeconds = eta,
                isPaused = isPaused
            )
        )
    }
}
