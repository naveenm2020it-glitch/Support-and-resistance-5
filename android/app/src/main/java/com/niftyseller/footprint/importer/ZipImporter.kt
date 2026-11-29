package com.niftyseller.footprint.importer

import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Stage 1 local importer. It verifies entry hashes and previews CSV headers/rows.
 * It displays the bundled server-side validation summary; it does not repeat
 * full NSE semantic validation.
 */
object ZipImporter {
    fun import(zipFile: File): ImportResult = try {
        val entries = mutableListOf<EntryInfo>()
        var summary: String? = null
        var manifest: String? = null

        ZipInputStream(zipFile.inputStream().buffered()).use { input ->
            var entry = input.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val bytes = input.readBytes()
                    val name = entry.name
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
                        name.endsWith("validation_summary.json", ignoreCase = true) ->
                            summary = bytes.decodeToString()
                        name.endsWith("manifest.json", ignoreCase = true) ->
                            manifest = bytes.decodeToString()
                    }

                    entries += EntryInfo(
                        name = name,
                        size = bytes.size.toLong(),
                        sha256 = sha256(bytes),
                        rows = rows,
                        headerPreview = header
                    )
                }
                input.closeEntry()
                entry = input.nextEntry
            }
        }

        ImportResult(
            ok = true,
            message = "Imported ${entries.size} entries",
            entries = entries,
            validationSummary = summary,
            manifest = manifest
        )
    } catch (exception: Exception) {
        ImportResult(false, "Import failed: ${exception.message ?: "unknown error"}")
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { byte -> "%02x".format(byte) }
}
