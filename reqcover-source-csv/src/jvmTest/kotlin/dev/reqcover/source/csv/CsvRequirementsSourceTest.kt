package dev.reqcover.source.csv

import dev.reqcover.engine.NotFound
import dev.reqcover.engine.UnsupportedFormat
import dev.reqcover.engine.loadRequirements
import dev.reqcover.engine.spi.RequirementsSource
import java.util.ServiceLoader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CsvRequirementsSourceTest {
    private fun requirementsOf(csv: String): Set<String> =
        CsvRequirementsSource().load(csv.byteInputStream())

    @Test
    fun `ServiceLoader finds CsvRequirementsSource`() {
        val implementations = ServiceLoader.load(RequirementsSource::class.java).toList()
        assertTrue(implementations.any { it::class == CsvRequirementsSource::class })
    }

    @Test
    fun `each row's ID becomes a requirement as a URI fragment`() {
        assertEquals(
            setOf("#REQ-1", "#REQ-2"),
            requirementsOf("ID,Title\nREQ-1,Login\nREQ-2,Logout\n"),
        )
    }

    @Test
    fun `the ID column is found by its header in any position and any case`() {
        assertEquals(
            setOf("#REQ-1"),
            requirementsOf("Title,Id\nLogin,REQ-1\n"),
        )
    }

    @Test
    fun `an empty file has no requirements`() {
        assertEquals(emptySet(), requirementsOf(""))
    }

    @Test
    fun `a file with only a header row has no requirements`() {
        assertEquals(emptySet(), requirementsOf("ID,Title\n"))
    }

    @Test
    fun `rows without an ID are skipped`() {
        assertEquals(
            setOf("#REQ-1"),
            requirementsOf("Title,ID\nLogin,REQ-1\nNo ID,\nBlank ID,   \nShort row\n\n"),
        )
    }

    @Test
    fun `a header row without an ID column is an error that names the column`() {
        val error = assertFailsWith<IllegalArgumentException> { CsvRequirementsSource().load("no-id-column.csv") }
        assertEquals("No ID column in the header row.", error.message)
    }

    @Test
    fun `a quoted field may contain commas`() {
        assertEquals(
            setOf("#REQ-1"),
            requirementsOf("Title,ID\n\"Log in, then out\",REQ-1\n"),
        )
    }

    @Test
    fun `characters not allowed in a URI fragment are percent-encoded as UTF-8`() {
        assertEquals(
            setOf("#REQ%201", "#100%25", "#a%23b", "#%C3%A4%E2%82%AC"),
            requirementsOf("ID\nREQ 1\n100%\na#b\n\u00E4\u20AC\n"),
        )
    }

    @Test
    fun `two double quotes inside a quoted field are one double quote`() {
        assertEquals(
            setOf("#say%20%22hi%22"),
            requirementsOf("ID\n\"say \"\"hi\"\"\"\n"),
        )
    }

    @Test
    fun `a quoted field may contain line breaks`() {
        assertEquals(
            setOf("#REQ-1", "#REQ-2"),
            requirementsOf("Title,ID\n\"Log in\nand out\",REQ-1\n\"Second\r\nline\",REQ-2\n"),
        )
    }

    @Test
    fun `records may end with CRLF`() {
        assertEquals(
            setOf("#REQ-1", "#REQ-2"),
            requirementsOf("Title,ID\r\nLogin,REQ-1\r\nLogout,\"REQ-2\"\r\n"),
        )
    }

    @Test
    fun `a byte order mark at the start of the file is ignored`() {
        assertEquals(setOf("#REQ-1"), requirementsOf("\uFEFFID\nREQ-1\n"))
    }

    @Test
    fun `a CSV file on the classpath is loaded by its URI`() {
        assertEquals(setOf("#REQ-1", "#REQ-2"), CsvRequirementsSource().load("requirements.csv"))
    }

    @Test
    fun `a file that is not CSV is an unsupported format`() {
        assertFailsWith<UnsupportedFormat> { CsvRequirementsSource().load("requirements.txt") }
    }

    @Test
    fun `when the JVM cannot tell the type, a csv suffix in any case selects the CSV source`() {
        val source = CsvRequirementsSource(mediaTypeOf = { null })
        assertEquals(setOf("#REQ-1", "#REQ-2"), source.load("requirements.csv"))
        assertEquals(setOf("#REQ-1"), source.load("upper-case-suffix.CSV"))
        assertFailsWith<UnsupportedFormat> { source.load("requirements.txt") }
    }

    @Test
    fun `a file the JVM detects as text csv is loaded whatever its suffix`() {
        assertEquals(setOf("#REQ-1"), CsvRequirementsSource(mediaTypeOf = { "text/csv" }).load("requirements.txt"))
    }

    @Test
    fun `a missing CSV file is not found`() {
        assertFailsWith<NotFound> { CsvRequirementsSource().load("missing.csv") }
    }

    @Test
    fun `the engine loads a CSV file through the ServiceLoader`() {
        assertEquals(setOf("#REQ-1", "#REQ-2"), loadRequirements("requirements.csv"))
    }

    @Test
    fun `a quoted field stays quoted after two double quotes`() {
        assertEquals(
            setOf("#REQ-1"),
            requirementsOf("Title,ID\n\"say \"\"hi\"\", then go\",REQ-1\n"),
        )
    }

    @Test
    fun `a quoted field may follow another quoted field`() {
        assertEquals(
            setOf("#REQ-1"),
            requirementsOf("Title,ID\n\"Log in, then out\",\"REQ-1\"\n"),
        )
    }

    @Test
    fun `the last record does not need a line break`() {
        assertEquals(setOf("#REQ-1", "#REQ-2"), requirementsOf("ID\nREQ-1\nREQ-2"))
    }

    @Test
    fun `characters allowed in a URI fragment are kept`() {
        assertEquals(
            setOf("#a-._~!\$&'()*+,;=:@/?b"),
            requirementsOf("ID\n\"a-._~!\$&'()*+,;=:@/?b\"\n"),
        )
    }

    @Test
    fun `spaces around an ID are trimmed`() {
        assertEquals(
            setOf("#REQ-1", "#REQ%202"),
            requirementsOf("ID\n  REQ-1 \n\" REQ 2\t\"\n"),
        )
    }

    @Test
    fun `spaces around the ID header are ignored`() {
        assertEquals(setOf("#REQ-1"), requirementsOf("Title, Id \nLogin,REQ-1\n"))
    }

    @Test
    fun `settings in the query of the URI do not change which file is loaded`() {
        assertEquals(setOf("#REQ-1", "#REQ-2"), CsvRequirementsSource().load("requirements.csv?header=present"))
    }

    @Test
    fun `without a header row the ID is taken from the first column`() {
        assertEquals(setOf("#REQ-1", "#REQ-2"), CsvRequirementsSource().load("no-header.csv?header=absent"))
    }

    @Test
    fun `without a header row idColumn is a column number starting at 1`() {
        assertEquals(setOf("#Login", "#Logout"), CsvRequirementsSource().load("no-header.csv?header=absent&idColumn=2"))
    }

    @Test
    fun `with a header row idColumn names the ID column in any case`() {
        assertEquals(setOf("#REQ-1", "#REQ-2"), CsvRequirementsSource().load("key-column.csv?idColumn=key"))
    }

    @Test
    fun `invalid settings are an error that names the problem`() {
        mapOf(
            "requirements.csv?header=maybe" to "Invalid value 'maybe' for header: expected present or absent.",
            "requirements.csv?idColum=ID" to "Unknown setting 'idColum': expected header or idColumn.",
            "no-header.csv?header=absent&idColumn=x" to "Invalid value 'x' for idColumn: expected a column number from 1 when header=absent.",
            "no-header.csv?header=absent&idColumn=0" to "Invalid value '0' for idColumn: expected a column number from 1 when header=absent.",
            "key-column.csv?idColumn=Name" to "No Name column in the header row.",
        ).forEach { (uri, message) ->
            val error = assertFailsWith<IllegalArgumentException>(uri) { CsvRequirementsSource().load(uri) }
            assertEquals(message, error.message, uri)
        }
    }

    @Test
    fun `setting values are percent-decoded`() {
        assertEquals(setOf("#REQ-1"), CsvRequirementsSource().load("spaced-column.csv?idColumn=Requirement%20Key"))
    }

    @Test
    fun `a plus sign in a setting value is a plus sign, not a space`() {
        assertEquals(setOf("#REQ-1"), CsvRequirementsSource().load("plus-column.csv?idColumn=A+B"))
    }
}
