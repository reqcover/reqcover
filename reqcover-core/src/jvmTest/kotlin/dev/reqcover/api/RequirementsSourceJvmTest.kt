@file:Suppress("DEPRECATION")

package dev.reqcover.api

import dev.reqcover.api.java.lang.reflect.hasAnnotation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RequirementsSourceJvmTest {
    @Test
    fun `the @RequirementsSource annotation has runtime retention`() {
        RequirementsSourceTest::class.java.annotations.forEach {
            println(it)
        }
        assertTrue(RequirementsSourceTest::class.java.hasAnnotation<RequirementsSource>())
    }

    @Test
    fun `the @ForRequirement annotation has runtime retention`() {
        assertTrue(RequirementsSourceTest::class.java.methods.any { it.hasAnnotation<RequirementsSource>() })
    }

    @Test
    fun `the @RequirementsSource annotation is deprecated in favor of reqCover requirementsUris`() {
        val deprecated = RequirementsSource::class.java.getAnnotation(Deprecated::class.java)
        assertEquals(
            "@RequirementsSource has no effect and will be removed. Configure the requirements with reqCover.requirementsUris.",
            deprecated?.message,
        )
    }
}
