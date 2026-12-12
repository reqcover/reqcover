package dev.reqcover.engine

import dev.reqcover.api.ForRequirement
import kotlin.test.Test
import kotlin.test.assertEquals

class RequirementAnnotationsTest {
    @Test
    fun `the requirement ID is taken from value`() {
        val result = requirementsOf(listOf(ForRequirement("#a")), location = "example.Test.test")

        assertEquals(RequirementAnnotations(setOf("#a"), emptyList()), result)
    }

    @Test
    fun `id is an alias for value`() {
        val result = requirementsOf(listOf(ForRequirement(id = "#a")), location = "example.Test.test")

        assertEquals(RequirementAnnotations(setOf("#a"), emptyList()), result)
    }

    @Test
    fun `value and id may both name the same requirement`() {
        val result = requirementsOf(listOf(ForRequirement(value = "#a", id = "#a")), location = "example.Test.test")

        assertEquals(RequirementAnnotations(setOf("#a"), emptyList()), result)
    }

    @Test
    fun `the requirements of all annotations are combined`() {
        val result = requirementsOf(listOf(ForRequirement("#a"), ForRequirement(id = "#b")), location = "example.Test.test")

        assertEquals(RequirementAnnotations(setOf("#a", "#b"), emptyList()), result)
    }

    @Test
    fun `an annotation without a requirement ID is a problem`() {
        val result = requirementsOf(listOf(ForRequirement(), ForRequirement("#a")), location = "example.Test.test")

        assertEquals(
            RequirementAnnotations(
                setOf("#a"),
                listOf("@ForRequirement on example.Test.test has no requirement ID."),
            ),
            result,
        )
    }

    @Test
    fun `an annotation with two different requirement IDs is a problem`() {
        val result = requirementsOf(listOf(ForRequirement(value = "#a", id = "#b")), location = "example.Test.test")

        assertEquals(
            RequirementAnnotations(
                emptySet(),
                listOf("@ForRequirement on example.Test.test has two different requirement IDs: value = \"#a\", id = \"#b\". Use only one."),
            ),
            result,
        )
    }
}
