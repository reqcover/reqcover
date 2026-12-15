package dev.reqcover.source.csv

internal data class CsvLayout(val header: Boolean = true) {
    companion object {
        fun of(query: String): CsvLayout =
            CsvLayout(header = query != "header=absent")
    }
}
