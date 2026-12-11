package com.narotech.minmanage

import com.narotech.minmanage.archive.ArchiveEngine
import com.narotech.minmanage.archive.ArchiveFormat
import com.narotech.minmanage.archive.ArchiveResult
import com.narotech.minmanage.archive.CompressionLevel
import com.narotech.minmanage.updater.UpdateManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MinManageUnitTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun versionComparison_usesNumericComponents() {
        assertTrue(UpdateManager.compareVersions("26.11.12.2", "26.11.12.1") > 0)
        assertTrue(UpdateManager.compareVersions("26.11.12.10", "26.11.12.2") > 0)
        assertEquals(0, UpdateManager.compareVersions("v26.11.12.1", "26.11.12.1"))
        assertTrue(UpdateManager.compareVersions("26.11.12.1", "27.0.0.0") < 0)
    }

    @Test
    fun archiveEngine_zipAnd7zAndTarGzRoundTrip() = runBlocking {
        val srcDir = tempFolder.newFolder("src")
        val sampleFile = File(srcDir, "hello.txt").apply {
            writeText("MinManage by Narotech India - Archive Test")
        }

        val formats = listOf(
            ArchiveFormat.ZIP,
            ArchiveFormat.SEVEN_Z,
            ArchiveFormat.TAR_GZ
        )

        for (fmt in formats) {
            val outArchive = File(tempFolder.root, "test_${fmt.id}.${fmt.extension}")
            val createRes = ArchiveEngine.createArchive(
                sources = listOf(sampleFile),
                outputFile = outArchive,
                format = fmt,
                level = CompressionLevel.NORMAL,
                password = null
            ) {}
            assertTrue("Create failed for $fmt: $createRes", createRes is ArchiveResult.Success)
            assertTrue(outArchive.exists() && outArchive.length() > 0)

            val entries = ArchiveEngine.listEntries(outArchive).getOrThrow()
            assertTrue("Missing hello.txt in $fmt", entries.any { it.name == "hello.txt" })

            val extractDir = tempFolder.newFolder("extract_${fmt.id}")
            val extractRes = ArchiveEngine.extract(
                archiveFile = outArchive,
                destinationDir = extractDir
            ) {}
            assertTrue("Extract failed for $fmt: $extractRes", extractRes is ArchiveResult.Success)
            val extracted = File(extractDir, "hello.txt")
            assertTrue(extracted.exists())
            assertEquals("MinManage by Narotech India - Archive Test", extracted.readText())
        }
    }

    @Test
    fun archiveEngine_encryptedZipRequiresPassword() = runBlocking {
        val srcFile = tempFolder.newFile("secret.txt").apply {
            writeText("Confidential Data")
        }
        val zipFile = File(tempFolder.root, "encrypted.zip")
        val createRes = ArchiveEngine.createArchive(
            sources = listOf(srcFile),
            outputFile = zipFile,
            format = ArchiveFormat.ZIP,
            level = CompressionLevel.NORMAL,
            password = "NaroSecret123"
        ) {}
        assertTrue(createRes is ArchiveResult.Success)

        val outDir = tempFolder.newFolder("out_enc")
        val noPwdRes = ArchiveEngine.extract(zipFile, outDir, password = null) {}
        assertTrue(noPwdRes is ArchiveResult.PasswordRequired)

        val okRes = ArchiveEngine.extract(zipFile, outDir, password = "NaroSecret123") {}
        assertTrue(okRes is ArchiveResult.Success)
        assertEquals("Confidential Data", File(outDir, "secret.txt").readText())
    }
}
