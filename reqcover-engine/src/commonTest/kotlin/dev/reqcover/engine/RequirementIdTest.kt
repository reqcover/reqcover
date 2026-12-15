package dev.reqcover.engine

import kotlin.test.Test
import kotlin.test.assertEquals

class RequirementIdTest {
    @Test
    fun `characters allowed in a URI fragment are kept`() {
        assertEquals("#getUsers/200", normalizeRequirementId("#getUsers/200"))
        assertEquals(
            "#AZaz09-._~!\$&'()*+,;=:@/?",
            normalizeRequirementId("#AZaz09-._~!\$&'()*+,;=:@/?"),
        )
    }

    @Test
    fun `a space is percent-encoded`() {
        assertEquals("#get%20users/200", normalizeRequirementId("#get users/200"))
    }

    @Test
    fun `a control character is encoded with two hex digits`() {
        assertEquals("#a%09b", normalizeRequirementId("#a\tb"))
    }

    @Test
    fun `non-ASCII characters are percent-encoded as UTF-8`() {
        assertEquals("#Gr%C3%B6%C3%9Fe", normalizeRequirementId("#Größe"))
        assertEquals("#%F0%9F%98%80", normalizeRequirementId("#\uD83D\uDE00"))
    }

    @Test
    fun `an ID that is already percent-encoded stays the same`() {
        assertEquals("#get%20users/200", normalizeRequirementId("#get%20users/200"))
        assertEquals("#a%c3%b6", normalizeRequirementId("#a%c3%b6"))
    }

    @Test
    fun `a percent sign that does not start an encoded character is encoded`() {
        assertEquals("#100%25", normalizeRequirementId("#100%"))
        assertEquals("#a%252", normalizeRequirementId("#a%2"))
        assertEquals("#a%252g", normalizeRequirementId("#a%2g"))
        assertEquals("#a%25g2", normalizeRequirementId("#a%g2"))
    }

    @Test
    fun `only a leading number sign is kept`() {
        assertEquals("#a%23b", normalizeRequirementId("#a#b"))
        assertEquals("a%23b", normalizeRequirementId("a#b"))
    }

    @Test
    fun `an ID without a leading number sign gets none added`() {
        assertEquals("req%201", normalizeRequirementId("req 1"))
    }
}
