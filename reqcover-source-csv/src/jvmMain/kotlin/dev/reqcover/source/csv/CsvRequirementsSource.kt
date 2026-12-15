package dev.reqcover.source.csv

import dev.reqcover.engine.UnsupportedFormat
import dev.reqcover.engine.normalizeRequirementId
import dev.reqcover.engine.spi.JvmRequirementsSource
import java.io.InputStream
import java.net.URLConnection

class CsvRequirementsSource(
    private val mediaTypeOf: (String) -> String? = URLConnection::guessContentTypeFromName,
) : JvmRequirementsSource {
    private fun isCsv(uri: String): Boolean =
        mediaTypeOf(uri) == "text/csv" || uri.endsWith(".csv", ignoreCase = true)

    override fun load(uri: String): Set<String> {
        val path = uri.substringBefore('?')
        if (!isCsv(path)) throw UnsupportedFormat(uri)
        return try {
            super.load(path)
        } catch (e: IllegalArgumentException) {
            throw UnsupportedFormat(uri, e)
        }
    }

    override fun load(inputStream: InputStream): Set<String> {
        val rows = parseCsv(inputStream.bufferedReader().readText().removePrefix("\uFEFF"))
        val header = rows.firstOrNull() ?: return emptySet()
        val idColumn = header.indexOfFirst { it.trim().equals("ID", ignoreCase = true) }
        require(idColumn >= 0) { "No ID column in the header row." }
        return rows.drop(1).mapNotNull { it.getOrNull(idColumn)?.trim()?.takeUnless(String::isEmpty) }.map { normalizeRequirementId("#$it") }.toSet()
    }
}
