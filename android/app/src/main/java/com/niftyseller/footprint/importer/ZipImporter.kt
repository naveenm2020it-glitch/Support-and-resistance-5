package com.niftyseller.footprint.importer

import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Imports a Stage 1 archive without extracting files to shared storage.
 * Every raw source listed in manifest.json must be present and match its SHA-256.
 */
object ZipImporter {
    fun importZip(zipFile: File): ImportResult = try {
        require(zipFile.isFile && zipFile.length() >= 4) { "Selected file is empty or missing" }
        val entries = mutableListOf<EntryInfo>()
        val hashesByName = mutableMapOf<String, String>()
        var summary: String? = null
        var manifest: String? = null

        ZipInputStream(zipFile.inputStream().buffered()).use { input ->
            var entry = input.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val bytes = input.readBytes()
                    val name = entry.name
                    require(name.isNotBlank() && !name.startsWith("/") && !name.split("/").contains("..")) {
                        "Unsafe ZIP entry path: $name"
                    }
                    val digest = sha256(bytes)
                    val baseName = name.substringAfterLast('/')
                    require(hashesByName.put(baseName, digest) == null) {
                        "Duplicate ZIP entry filename: $baseName"
                    }
                    var rows: Int? = null
                    var header: String? = null

                    if (name.endsWith(".csv", ignoreCase = true)) {
                        val lines = bytes.decodeToString()
                            .lineSequence()
                            .filter { it.isNotBlank() }
                            .toList()
                        if (lines.isNotEmpty()) {
                            header = lines.first().take(200)
                            rows = (lines.size - 1).coerceAtLeast(0)
                        }
                    }

                    when {
                        baseName.equals("validation_summary.json", ignoreCase = true) ->
                            summary = bytes.decodeToString()
                        baseName.equals("manifest.json", ignoreCase = true) ->
                            manifest = bytes.decodeToString()
                    }

                    entries += EntryInfo(
                        name = name,
                        size = bytes.size.toLong(),
                        sha256 = digest,
                        rows = rows,
                        headerPreview = header
                    )
                }
                input.closeEntry()
                entry = input.nextEntry
            }
        }

        require(entries.isNotEmpty()) { "ZIP contains no files or is not a valid ZIP archive" }
        val manifestText = requireNotNull(manifest) { "manifest.json is missing" }
        val summaryText = requireNotNull(summary) { "validation_summary.json is missing" }
        val summaryObject = JSONObject(summaryText)
        require(summaryObject.optBoolean("ok", false)) { "validation_summary.json does not report a successful collection" }
        require(summaryObject.getJSONArray("missing").length() == 0) { "validation_summary.json reports missing sources" }

        val manifestObject = JSONObject(manifestText)
        val tradeDate = manifestObject.optString("trade_date")
        require(tradeDate.isNotBlank() && summaryObject.optString("trade_date") == tradeDate) {
            "Manifest and validation summary trade dates do not match"
        }
        val sources = manifestObject.getJSONArray("sources")
        val expectedKeys = setOf("cm_udiff", "fo_udiff", "participant_oi", "full_bhavcopy", "security_deliverable")
        val seenKeys = mutableSetOf<String>()
        var verifiedSources = 0
        for (index in 0 until sources.length()) {
            val source = sources.getJSONObject(index)
            val key = source.optString("key")
            require(key in expectedKeys && seenKeys.add(key)) { "Unexpected or duplicate source key: $key" }
            require(source.optBoolean("ok", false)) { "Manifest source failed validation: $key" }
            val expectedName = source.optString("file").takeIf { it.isNotBlank() }
                ?: continue
            val expectedHash = source.optString("sha256").takeIf { it.isNotBlank() }
                ?: error("Manifest SHA-256 missing for $expectedName")
            val actualHash = hashesByName[expectedName]
                ?: error("Manifest source file missing from ZIP: $expectedName")
            require(actualHash.equals(expectedHash, ignoreCase = true)) {
                "SHA-256 mismatch for $expectedName"
            }
            require(source.optLong("size", -1L) == entries.first { it.name.substringAfterLast('/') == expectedName }.size) {
                "File size mismatch for $expectedName"
            }
            verifiedSources++
        }
        require(seenKeys == expectedKeys) { "Manifest must contain exactly the five configured NSE sources" }
        require(verifiedSources == expectedKeys.size) { "Manifest does not contain five verifiable source files" }

        ImportResult(
            ok = true,
            message = "Imported ${entries.size} entries; verified ${verifiedSources} source SHA-256 hashes",
            entries = entries,
            validationSummary = summaryText,
            manifest = manifestText
        )
    } catch (exception: Exception) {
        ImportResult(false, "Import failed: ${exception.message ?: "unknown error"}")
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { byte -> "%02x".format(byte) }
}
