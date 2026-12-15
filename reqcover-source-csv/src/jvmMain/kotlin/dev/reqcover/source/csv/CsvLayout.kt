package dev.reqcover.source.csv

internal data class CsvLayout(val header: Boolean = true, val idColumn: String? = null) {
    companion object {
        fun of(query: String): CsvLayout {
            val settings = query.split('&').filter(String::isNotEmpty)
                .associate { it.substringBefore('=') to it.substringAfter('=', "") }
            return CsvLayout(header = settings["header"] != "absent", idColumn = settings["idColumn"])
        }
    }
}
