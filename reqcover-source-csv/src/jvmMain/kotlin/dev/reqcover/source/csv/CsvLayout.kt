package dev.reqcover.source.csv

import java.net.URLDecoder

private val SETTINGS = setOf("header", "idColumn")

internal data class CsvLayout(val header: Boolean = true, val idColumn: String? = null) {
    fun idsOf(rows: List<List<String>>): List<String> {
        val first = rows.firstOrNull() ?: return emptyList()
        val column = if (header) namedColumnIn(first) else (idColumn?.toInt() ?: 1) - 1
        val records = if (header) rows.drop(1) else rows
        return records.mapNotNull { it.getOrNull(column)?.trim()?.takeUnless(String::isEmpty) }
    }

    private fun namedColumnIn(headerRow: List<String>): Int {
        val name = idColumn ?: "ID"
        return headerRow.indexOfFirst { it.trim().equals(name, ignoreCase = true) }
            .also { require(it >= 0) { "No $name column in the header row." } }
    }

    companion object {
        fun of(query: String): CsvLayout {
            val settings = query.split('&').filter(String::isNotEmpty)
                .associate { percentDecode(it.substringBefore('=')) to percentDecode(it.substringAfter('=', "")) }
            settings.keys.firstOrNull { it !in SETTINGS }?.let { unknown ->
                throw IllegalArgumentException("Unknown setting '$unknown': expected header or idColumn.")
            }
            val header = headerOf(settings["header"])
            val idColumn = settings["idColumn"]
            require(header || idColumn == null || (idColumn.toIntOrNull() ?: 0) >= 1) {
                "Invalid value '$idColumn' for idColumn: expected a column number from 1 when header=absent."
            }
            return CsvLayout(header = header, idColumn = idColumn)
        }

        private fun percentDecode(text: String): String =
            URLDecoder.decode(text.replace("+", "%2B"), Charsets.UTF_8)

        private fun headerOf(value: String?): Boolean =
            when (value) {
                null, "present" -> true
                "absent" -> false
                else -> throw IllegalArgumentException("Invalid value '$value' for header: expected present or absent.")
            }
    }
}
