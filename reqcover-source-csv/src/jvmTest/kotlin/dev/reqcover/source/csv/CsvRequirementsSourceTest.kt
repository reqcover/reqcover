package dev.reqcover.source.csv

import dev.reqcover.engine.spi.RequirementsSource
import java.util.ServiceLoader
import kotlin.test.Test
import kotlin.test.assertTrue

class CsvRequirementsSourceTest {
    @Test
    fun `ServiceLoader finds CsvRequirementsSource`() {
        val implementations = ServiceLoader.load(RequirementsSource::class.java).toList()
        assertTrue(implementations.any { it::class == CsvRequirementsSource::class })
    }
}
