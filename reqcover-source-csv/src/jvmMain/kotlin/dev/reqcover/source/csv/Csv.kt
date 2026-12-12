package dev.reqcover.source.csv

private data class RecordState(
    val fields: List<String> = emptyList(),
    val field: String = "",
    val quoted: Boolean = false,
)

internal fun parseRecord(line: String): List<String> =
    line.fold(RecordState()) { state, char ->
        when {
            char == '"' -> state.copy(quoted = !state.quoted)
            char == ',' && !state.quoted -> state.copy(fields = state.fields + state.field, field = "")
            else -> state.copy(field = state.field + char)
        }
    }.let { it.fields + it.field }
