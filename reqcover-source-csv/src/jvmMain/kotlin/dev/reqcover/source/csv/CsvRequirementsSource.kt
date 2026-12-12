package dev.reqcover.source.csv

import dev.reqcover.engine.spi.JvmRequirementsSource
import java.io.InputStream

class CsvRequirementsSource : JvmRequirementsSource {
    override fun load(inputStream: InputStream): Set<String> {
        val rows = inputStream.bufferedReader().readLines().map { it.split(",") }
        val idColumn = rows.first().indexOfFirst { it.equals("ID", ignoreCase = true) }
        return rows.drop(1).mapNotNull { it.getOrNull(idColumn)?.takeUnless(String::isBlank) }.map { "#$it" }.toSet()
    }
}
