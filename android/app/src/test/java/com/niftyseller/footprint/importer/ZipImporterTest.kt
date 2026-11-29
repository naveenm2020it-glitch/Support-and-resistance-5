package com.niftyseller.footprint.importer

import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZipImporterTest {
    private val keys = listOf("cm_udiff", "fo_udiff", "participant_oi", "full_bhavcopy", "security_deliverable")

    @Test
    fun verifiesManifestHashForEverySource() {
        val csv = "SYMBOL,SERIES,QTY\\nNIFTY,XX,10\\n"
        val zip = createArchive(csv, sha256(csv.toByteArray()))
        val result = ZipImporter.importZip(zip)
        assertTrue(result.message, result.ok)
        assertTrue(result.message.contains("verified 5 source SHA-256 hashes"))
        zip.delete()
    }

    @Test
    fun rejectsSourceHashMismatch() {
        val zip = createArchive("SYMBOL,SERIES,QTY\\nNIFTY,XX,10\\n", "0".repeat(64))
        val result = ZipImporter.importZip(zip)
        assertFalse(result.ok)
        assertTrue(result.message.contains("SHA-256 mismatch"))
        zip.delete()
    }

    @Test
    fun rejectsArchiveWithoutManifest() {
        val zip = File.createTempFile("stage1-no-manifest", ".zip")
        ZipOutputStream(zip.outputStream()).use { output ->
            output.putNextEntry(ZipEntry("raw/nse.csv"))
            output.write("A,B\\n1,2\\n".toByteArray())
            output.closeEntry()
        }
        val result = ZipImporter.importZip(zip)
        assertFalse(result.ok)
        assertTrue(result.message.contains("manifest.json is missing"))
        zip.delete()
    }

    @Test
    fun rejectsPackageMissingParticipantOi() {
        val csv = "SYMBOL,SERIES,QTY\\nNIFTY,XX,10\\n"
        val zip = createArchive(csv, sha256(csv.toByteArray()), omittedManifestKey = "participant_oi")
        val result = ZipImporter.importZip(zip)
        assertFalse(result.ok)
        assertTrue(result.message.contains("exactly the five", ignoreCase = true) ||
            result.message.contains("participant_oi", ignoreCase = true))
        zip.delete()
    }

    @Test
    fun rejectsPackageWithMismatchedTradeDates() {
        val csv = "SYMBOL,SERIES,QTY\\nNIFTY,XX,10\\n"
        val zip = createArchive(
            csv,
            sha256(csv.toByteArray()),
            manifestTradeDate = "2026-01-01",
            summaryTradeDate = "2026-01-02"
        )
        val result = ZipImporter.importZip(zip)
        assertFalse(result.ok)
        assertTrue(result.message.contains("trade dates do not match", ignoreCase = true))
        zip.delete()
    }

    @Test
    fun rejectsPackageWhereSummaryClaimsOkButFileMissing() {
        val csv = "SYMBOL,SERIES,QTY\\nNIFTY,XX,10\\n"
        val zip = createArchive(csv, sha256(csv.toByteArray()), omittedRawKey = "participant_oi")
        val result = ZipImporter.importZip(zip)
        assertFalse(result.ok)
        assertTrue(result.message.contains("missing", ignoreCase = true) ||
            result.message.contains("participant_oi", ignoreCase = true))
        zip.delete()
    }

    private fun createArchive(
        csv: String,
        expectedHash: String,
        omittedRawKey: String? = null,
        omittedManifestKey: String? = null,
        manifestTradeDate: String = "2026-11-26",
        summaryTradeDate: String = "2026-11-26"
    ): File {
        val hash = sha256(csv.toByteArray())
        val sources = keys.filterNot { it == omittedManifestKey }.joinToString(",") { key ->
            val sourceHash = if (key == "cm_udiff") expectedHash else hash
            """{"key":"$key","ok":true,"file":"$key.csv","size":${csv.toByteArray().size},"sha256":"$sourceHash"}"""
        }
        val summarySources = keys.joinToString(",") { key -> """{"key":"$key","ok":true}""" }
        val manifest = """{"trade_date":"$manifestTradeDate","sources":[$sources]}"""
        val summary = """{"trade_date":"$summaryTradeDate","ok":true,"missing":[],"sources":[$summarySources]}"""
        val zip = File.createTempFile("stage1-import", ".zip")
        ZipOutputStream(zip.outputStream()).use { output ->
            keys.filterNot { it == omittedRawKey }.forEach { key -> writeEntry(output, "raw/$key.csv", csv) }
            writeEntry(output, "manifest.json", manifest)
            writeEntry(output, "validation_summary.json", summary)
        }
        return zip
    }

    private fun writeEntry(output: ZipOutputStream, name: String, value: String) {
        output.putNextEntry(ZipEntry(name))
        output.write(value.toByteArray())
        output.closeEntry()
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
}
