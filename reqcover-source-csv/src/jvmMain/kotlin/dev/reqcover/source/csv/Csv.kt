package dev.reqcover.source.csv

private data class RecordState(
    val fields: List<String> = emptyList(),
    val field: String = "",
    val quoted: Boolean = false,
    val quoteJustClosed: Boolean = false,
)

private fun RecordState.next(char: Char): RecordState =
    when {
        char == '"' && quoteJustClosed -> copy(field = field + char, quoted = true, quoteJustClosed = false)
        char == '"' && quoted -> copy(quoted = false, quoteJustClosed = true)
        char == '"' -> copy(quoted = true)
        char == ',' && !quoted -> copy(fields = fields + field, field = "", quoteJustClosed = false)
        else -> copy(field = field + char, quoteJustClosed = false)
    }

internal fun parseRecord(line: String): List<String> =
    line.fold(RecordState(), RecordState::next).let { it.fields + it.field }
