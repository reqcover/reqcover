package dev.reqcover.source.csv

private data class CsvState(
    val records: List<List<String>> = emptyList(),
    val fields: List<String> = emptyList(),
    val field: String = "",
    val quoted: Boolean = false,
    val quoteJustClosed: Boolean = false,
) {
    fun next(char: Char): CsvState =
        when {
            char == '"' && quoteJustClosed -> copy(field = field + char, quoted = true, quoteJustClosed = false)
            char == '"' && quoted -> copy(quoted = false, quoteJustClosed = true)
            char == '"' -> copy(quoted = true)
            quoted -> copy(field = field + char)
            char == ',' -> copy(fields = fields + field, field = "", quoteJustClosed = false)
            char == '\r' -> this
            char == '\n' -> CsvState(records = records + listOf(fields + field))
            else -> copy(field = field + char, quoteJustClosed = false)
        }

    fun end(): List<List<String>> =
        if (fields.isEmpty() && field.isEmpty()) records else records + listOf(fields + field)
}

internal fun parseCsv(text: String): List<List<String>> =
    text.fold(CsvState(), CsvState::next).end()
