package dev.reqcover.engine

private val PERCENT_ENCODED = Regex("%[0-9A-Fa-f]{2}")
private val TO_NORMALIZE = Regex("%[0-9A-Fa-f]{2}|[^A-Za-z0-9\\-._~!$&'()*+,;=:@/?%]+|%")

private fun percentEncode(text: String): String =
    text.encodeToByteArray().joinToString("") { byte ->
        "%" + (byte.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0')
    }

private fun normalizeFragment(text: String): String =
    TO_NORMALIZE.replace(text) { match ->
        match.value.takeIf(PERCENT_ENCODED::matches) ?: percentEncode(match.value)
    }

fun normalizeRequirementId(id: String): String =
    if (id.startsWith("#")) "#" + normalizeFragment(id.drop(1)) else normalizeFragment(id)
