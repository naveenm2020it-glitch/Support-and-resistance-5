package com.niftyseller.footprint.importer

import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZipImporterTest {
    @Test
    fun verifiesManifestHashForEverySource() {
        val csv = "SYMBOL,SERIES,QTY\nNIFTY,XX,10\n"
        val hash = sha256(csv.toByteArray())
        val zip = createArchive(csv, hash)
        val result = ZipImporter.importZip(zip)
        assertTrue(result.message, result.ok)
        assertTrue(result.message.contains("verified 1 source SHA-256 hashes"))
        zip.delete()
    }

    @Test
    fun rejectsSourceHashMismatch() {
        val zip = createArchive("SYMBOL,SERIES,QTY\nNIFTY,XX,10\n", "0".repeat(64))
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
            output.write("A,B\n1,2\n".toByteArray())
            output.closeEntry()
        }
        val result = ZipImporter.importZip(zip)
        assertFalse(result.ok)
        assertTrue(result.message.contains("manifest.json is missing"))
        zip.delete()
    }

    private fun createArchive(csv: String, expectedHash: String): File {
        val zip = File.createTempFile("stage1-import", ".zip")
        val manifest = """{"trade_date":"2026-11-26","sources":[{"key":"sample","ok":true,"file":"nse.csv","sha256":"$expectedHash"}]}"""
        val summary = """{"trade_date":"2026-11-26","ok":true,"sources":[{"key":"sample","ok":true}]}"""
        ZipOutputStream(zip.outputStream()).use { output ->
            writeEntry(output, "raw/nse.csv", csv)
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
