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

    private fun requirementsOf(inputStream: InputStream, layout: CsvLayout): Set<String> =
        layout.idsOf(parseCsv(inputStream.bufferedReader().readText().removePrefix("\uFEFF")))
            .map { normalizeRequirementId("#$it") }
            .toSet()
}
