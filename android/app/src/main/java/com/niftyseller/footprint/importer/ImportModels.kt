package com.niftyseller.footprint.importer

data class EntryInfo(
    val name: String,
    val size: Long,
    val sha256: String,
    val rows: Int?,
    val headerPreview: String?
)

data class ImportResult(
    val ok: Boolean,
    val message: String,
    val entries: List<EntryInfo> = emptyList(),
    val validationSummary: String? = null,
    val manifest: String? = null
)
