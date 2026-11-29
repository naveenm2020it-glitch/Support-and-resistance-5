package com.niftyseller.footprint.filter

import com.niftyseller.footprint.model.SessionFootprint
import com.niftyseller.footprint.model.StrikeSnapshot
import java.io.ByteArrayInputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.zip.ZipInputStream

object FootprintFilter {
    private val formats = listOf(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.US),
        DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.US),
        DateTimeFormatter.ofPattern("ddMMyyyy", Locale.US)
    )

    fun parseDate(value: String): LocalDate? {
        val text = value.trim().trim('"')
        return formats.firstNotNullOfOrNull { formatter ->
            runCatching { LocalDate.parse(text, formatter) }.getOrNull()
        }
    }

    fun extractSession(dailyZip: ByteArray, expiry: LocalDate): SessionFootprint? {
        val innerZip = extractInnerZip(dailyZip, "raw/fo_udiff_") ?: return null
        val csv = extractFirstCsv(innerZip) ?: return null
        return parseAndAggregate(csv, expiry)
    }

    private fun extractInnerZip(outer: ByteArray, prefix: String): ByteArray? =
        ZipInputStream(ByteArrayInputStream(outer)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory && entry.name.startsWith(prefix) && entry.name.endsWith(".zip", true)) {
                    return@use zip.readBytes()
                }
                zip.closeEntry()
            }
            null
        }

    private fun extractFirstCsv(inner: ByteArray): String? =
        ZipInputStream(ByteArrayInputStream(inner)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory && entry.name.endsWith(".csv", true)) {
                    return@use zip.readBytes().toString(Charsets.UTF_8)
                }
                zip.closeEntry()
            }
            null
        }

    private fun parseAndAggregate(csv: String, expiry: LocalDate): SessionFootprint? {
        val lines = csv.lineSequence().filter { it.isNotBlank() }.toList()
        if (lines.isEmpty()) return null
        val header = splitCsv(lines.first()).map { it.trim().trim('"') }
        val indexes = header.withIndex().associate { it.value to it.index }
        fun col(vararg names: String): Int? = names.firstNotNullOfOrNull { indexes[it] }

        val symbolIndex = col("TckrSymb") ?: return null
        val expiryIndex = col("XpryDt") ?: return null
        val optionIndex = col("OptnTp") ?: return null
        val strikeIndex = col("StrkPric") ?: return null
        val oiIndex = col("OpnIntrst") ?: return null
        val changeIndex = col("ChngInOpnIntrst")
        val closeIndex = col("ClsPric")
        val previousCloseIndex = col("PrvsClsgPric")
        val calls = linkedMapOf<Double, StrikeSnapshot>()
        val puts = linkedMapOf<Double, StrikeSnapshot>()

        for (line in lines.drop(1)) {
            val fields = splitCsv(line)
            val requiredMax = maxOf(symbolIndex, expiryIndex, optionIndex, strikeIndex, oiIndex)
            if (fields.size <= requiredMax) continue
            if (field(fields, symbolIndex) != "NIFTY" || parseDate(field(fields, expiryIndex)) != expiry) continue
            val option = field(fields, optionIndex)
            if (option != "CE" && option != "PE") continue
            val strike = field(fields, strikeIndex).toDoubleOrNull() ?: continue
            val oi = field(fields, oiIndex).toLongOrNull() ?: continue
            fun numeric(index: Int?): Double = index?.takeIf { it < fields.size }?.let { field(fields, it).toDoubleOrNull() } ?: 0.0
            val change = changeIndex?.takeIf { it < fields.size }?.let { field(fields, it).toLongOrNull() } ?: 0L
            val snapshot = StrikeSnapshot(strike, oi, change, numeric(closeIndex), numeric(previousCloseIndex))
            if (option == "CE") calls[strike] = snapshot else puts[strike] = snapshot
        }
        if (calls.isEmpty() && puts.isEmpty()) return null
        val totalCalls = calls.values.sumOf { it.oi }
        val totalPuts = puts.values.sumOf { it.oi }
        return SessionFootprint(
            date = LocalDate.MIN,
            calls = calls,
            puts = puts,
            totalCallOi = totalCalls,
            totalPutOi = totalPuts,
            pcr = if (totalCalls == 0L) 0.0 else totalPuts.toDouble() / totalCalls,
            topPutStrikes = puts.values.sortedByDescending { it.oi }.take(3),
            topCallStrikes = calls.values.sortedByDescending { it.oi }.take(3),
            maxPain = computeMaxPain(calls, puts)
        )
    }

    private fun field(fields: List<String>, index: Int): String = fields[index].trim().trim('"')

    private fun computeMaxPain(calls: Map<Double, StrikeSnapshot>, puts: Map<Double, StrikeSnapshot>): Double? {
        val strikes = (calls.keys + puts.keys).toSortedSet()
        if (strikes.isEmpty()) return null
        var bestStrike: Double? = null
        var bestPain = Double.POSITIVE_INFINITY
        for (candidate in strikes) {
            var pain = 0.0
            for ((strike, snap) in calls) if (candidate > strike) pain += (candidate - strike) * snap.oi
            for ((strike, snap) in puts) if (candidate < strike) pain += (strike - candidate) * snap.oi
            if (pain < bestPain) { bestPain = pain; bestStrike = candidate }
        }
        return bestStrike
    }

    private fun splitCsv(line: String): List<String> {
        val values = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var index = 0
        while (index < line.length) {
            val char = line[index]
            when {
                char == '"' && quoted && index + 1 < line.length && line[index + 1] == '"' -> {
                    field.append('"')
                    index++
                }
                char == '"' -> quoted = !quoted
                char == ',' && !quoted -> { values += field.toString(); field.setLength(0) }
                else -> field.append(char)
            }
            index++
        }
        values += field.toString()
        return values
    }
}
