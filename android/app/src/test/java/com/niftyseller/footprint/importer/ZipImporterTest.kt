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
        val csv = "SYMBOL,SERIES,QTY\nNIFTY,XX,10\n"
        val zip = createArchive(csv, sha256(csv.toByteArray()))
        val result = ZipImporter.importZip(zip)
        assertTrue(result.message, result.ok)
        assertTrue(result.message.contains("verified 5 source SHA-256 hashes"))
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
        val hash = sha256(csv.toByteArray())
        val sources = keys.joinToString(",") { key ->
            val sourceHash = if (key == "cm_udiff") expectedHash else hash
            """{"key":"$key","ok":true,"file":"$key.csv","size":${csv.toByteArray().size},"sha256":"$sourceHash"}"""
        }
        val summarySources = keys.joinToString(",") { key -> """{"key":"$key","ok":true}""" }
        val manifest = """{"trade_date":"2026-11-26","sources":[$sources]}"""
        val summary = """{"trade_date":"2026-11-26","ok":true,"missing":[],"sources":[$summarySources]}"""
        val zip = File.createTempFile("stage1-import", ".zip")
        ZipOutputStream(zip.outputStream()).use { output ->
            keys.forEach { key -> writeEntry(output, "raw/$key.csv", csv) }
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
