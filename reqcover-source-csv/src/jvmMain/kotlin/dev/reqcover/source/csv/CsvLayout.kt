package dev.reqcover.source.csv

private val SETTINGS = setOf("header", "idColumn")

internal data class CsvLayout(val header: Boolean = true, val idColumn: String? = null) {
    companion object {
        fun of(query: String): CsvLayout {
            val settings = query.split('&').filter(String::isNotEmpty)
                .associate { it.substringBefore('=') to it.substringAfter('=', "") }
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

        private fun headerOf(value: String?): Boolean =
            when (value) {
                null, "present" -> true
                "absent" -> false
                else -> throw IllegalArgumentException("Invalid value '$value' for header: expected present or absent.")
            }
    }
}
