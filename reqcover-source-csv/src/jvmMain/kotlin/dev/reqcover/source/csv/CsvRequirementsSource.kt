package dev.reqcover.source.csv

import dev.reqcover.engine.NotFound
import dev.reqcover.engine.UnsupportedFormat
import dev.reqcover.engine.normalizeRequirementId
import dev.reqcover.engine.spi.JvmRequirementsSource
import java.io.InputStream
import java.net.URL
import java.net.URLConnection

class CsvRequirementsSource(
    private val mediaTypeOf: (String) -> String? = URLConnection::guessContentTypeFromName,
) : JvmRequirementsSource {
    private fun isCsv(uri: String): Boolean =
        mediaTypeOf(uri) == "text/csv" || uri.endsWith(".csv", ignoreCase = true)

    private fun resourcesAt(path: String): List<URL> =
        this::class.java.classLoader.getResources(path).toList().ifEmpty { throw NotFound(path) }

    override fun load(uri: String): Set<String> {
        val path = uri.substringBefore('?')
        if (!isCsv(path)) throw UnsupportedFormat(uri)
        return try {
            val layout = CsvLayout.of(uri.substringAfter('?', ""))
            resourcesAt(path).flatMap { url -> url.openStream().use { requirementsOf(it, layout) } }.toSet()
        } catch (e: IllegalArgumentException) {
            throw UnsupportedFormat(uri, e)
        }
    }

    override fun load(inputStream: InputStream): Set<String> = requirementsOf(inputStream, CsvLayout())

    private fun requirementsOf(inputStream: InputStream, layout: CsvLayout): Set<String> {
        val rows = parseCsv(inputStream.bufferedReader().readText().removePrefix("\uFEFF"))
        val header = rows.firstOrNull() ?: return emptySet()
        val idColumn = if (layout.header) header.indexOfFirst { it.trim().equals(layout.idColumn ?: "ID", ignoreCase = true) } else (layout.idColumn?.toInt() ?: 1) - 1
        require(idColumn >= 0) { "No ${layout.idColumn ?: "ID"} column in the header row." }
        val records = if (layout.header) rows.drop(1) else rows
        return records.mapNotNull { it.getOrNull(idColumn)?.trim()?.takeUnless(String::isEmpty) }.map { normalizeRequirementId("#$it") }.toSet()
    }
}
