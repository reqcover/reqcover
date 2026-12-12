package dev.reqcover.source.csv

import dev.reqcover.engine.spi.JvmRequirementsSource
import java.io.InputStream

class CsvRequirementsSource : JvmRequirementsSource {
    override fun load(inputStream: InputStream): Set<String> = emptySet()
}
