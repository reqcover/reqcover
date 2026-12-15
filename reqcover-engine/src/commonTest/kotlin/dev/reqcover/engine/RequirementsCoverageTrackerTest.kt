package dev.reqcover.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RequirementsCoverageTrackerTest {
    val requirementsCoverageTracker = RequirementsCoverageTracker()

    @Test
    fun `Requirements are not implicitly tracked or verified`() {
        assertFalse(requirementsCoverageTracker.isExpected("req-1"), "Requirement 'req-1' should not be tracked as expected by default")
        assertFalse(requirementsCoverageTracker.isVerified("req-1"), "Requirement 'req-1' should not be tracked as verified by default")
    }

    @Test
    fun `RequirementsCoverageTracker can track expected requirements`() {
        requirementsCoverageTracker.expect("req-1")
        requirementsCoverageTracker.expect("req-2")
        assertTrue(requirementsCoverageTracker.isExpected("req-1"), "Requirement 'req-1' should be tracked as expected")
        assertTrue(requirementsCoverageTracker.isExpected("req-2"), "Requirement 'req-1' should be tracked as expected")
    }

    @Test
    fun `RequirementsCoverageTracker can track multiple expected requirements`() {
        requirementsCoverageTracker.expectAll(listOf("req-1", "req-2", "req-3"))
        assertTrue(requirementsCoverageTracker.isExpected("req-1"), "Requirement 'req-1' should be tracked as expected")
        assertTrue(requirementsCoverageTracker.isExpected("req-2"), "Requirement 'req-2' should be tracked as expected")
        assertTrue(requirementsCoverageTracker.isExpected("req-3"), "Requirement 'req-3' should be tracked as expected")
    }

    @Test
    fun `RequirementsCoverageTracker can track verified requirements`() {
        requirementsCoverageTracker.verified("req-1")
        assertTrue(requirementsCoverageTracker.isVerified("req-1"), "Requirement 'req-1' should be tracked as verified")
    }

    @Test
    fun `RequirementsCoverageTracker can report expected requirements that are not verified`() {
        requirementsCoverageTracker.expect("req-1")
        assertEquals(setOf("req-1"), requirementsCoverageTracker.unverifiedRequirements())
    }

    @Test
    fun `RequirementsCoverageTracker can report verified requirements that are not expected`() {
        requirementsCoverageTracker.verified("req-1") // Cover a requirement without expecting it
        assertEquals(setOf("req-1"), requirementsCoverageTracker.unexpectedRequirements())
    }

    @Test
    fun `requirement sets are snapshots that later changes do not affect`() {
        val tracker = RequirementsCoverageTracker()
        tracker.expect("req-1")
        tracker.verified("req-1")
        val expected = tracker.expectedRequirements()
        val verified = tracker.verifiedRequirements()

        tracker.expect("req-2")
        tracker.verified("req-2")

        assertEquals(setOf("req-1"), expected)
        assertEquals(setOf("req-1"), verified)
    }

    @Test
    fun `a test naming an ID with a space covers the percent-encoded requirement`() {
        val tracker = RequirementsCoverageTracker()
        tracker.expectAll(listOf("#get%20users/200"))
        tracker.verified("#get users/200")

        assertEquals(setOf("#get%20users/200"), tracker.coveredRequirements())
    }

    @Test
    fun `a percent-encoded test ID covers a requirement loaded with a space`() {
        val tracker = RequirementsCoverageTracker()
        tracker.expect("#get users/200")
        tracker.verified("#get%20users/200")

        assertEquals(setOf("#get%20users/200"), tracker.coveredRequirements())
        assertTrue(tracker.isExpected("#get users/200"))
        assertTrue(tracker.isVerified("#get users/200"))
    }
}
