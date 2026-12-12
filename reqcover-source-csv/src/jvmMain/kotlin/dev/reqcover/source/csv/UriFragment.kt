package dev.reqcover.source.csv

private const val FRAGMENT_CHARACTERS = "-._~!$&'()*+,;=:@/?"

private fun isAllowedInFragment(byte: Byte): Boolean =
    byte.toInt().toChar().let { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' || it in FRAGMENT_CHARACTERS }

private fun encode(byte: Byte): String =
    if (isAllowedInFragment(byte)) byte.toInt().toChar().toString() else "%%%02X".format(byte.toInt() and 0xFF)

internal fun toUriFragment(id: String): String =
    "#" + id.encodeToByteArray().joinToString("", transform = ::encode)
