package dev.reqcover.source.csv

import dev.reqcover.engine.UnsupportedFormat
import dev.reqcover.engine.spi.JvmRequirementsSource
import java.io.InputStream

class CsvRequirementsSource : JvmRequirementsSource {
    override fun load(uri: String): Set<String> =
        try {
            super.load(uri)
        } catch (e: IllegalArgumentException) {
            throw UnsupportedFormat(uri, e)
        }

    override fun load(inputStream: InputStream): Set<String> {
        val rows = parseCsv(inputStream.bufferedReader().readText().removePrefix("\uFEFF"))
        val header = rows.firstOrNull() ?: return emptySet()
        val idColumn = header.indexOfFirst { it.equals("ID", ignoreCase = true) }
        require(idColumn >= 0) { "No ID column in the header row." }
        return rows.drop(1).mapNotNull { it.getOrNull(idColumn)?.takeUnless(String::isBlank) }.map(::toUriFragment).toSet()
    }
}
