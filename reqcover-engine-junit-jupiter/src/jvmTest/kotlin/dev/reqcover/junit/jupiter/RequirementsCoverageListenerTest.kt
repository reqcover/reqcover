package dev.reqcover.junit.jupiter

import dev.reqcover.api.ForRequirement
import dev.reqcover.engine.RequirementsCoverageTracker
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.RepeatedTest
import org.junit.jupiter.api.RepetitionInfo
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.junit.jupiter.api.Test
import org.junit.platform.engine.discovery.DiscoverySelectors.selectClass
import org.junit.platform.launcher.core.LauncherConfig
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder
import org.junit.platform.launcher.core.LauncherFactory
import java.util.concurrent.atomic.AtomicBoolean
import java.util.logging.Handler
import java.util.logging.Level
import java.util.logging.LogRecord
import java.util.logging.Logger

class RequirementsCoverageListenerTest {
    @Test
    fun `loads requirements from reqCover requirementsUris`() {
        val tracker = RequirementsCoverageTracker()

        executeTests(
            listener = RequirementsCoverageListener(
                tracker = tracker,
                requirementsCoverageReporter = { _, _ -> },
                failBuild = {},
            ),
            testClasses = arrayOf(PassingRequirementCase::class.java),
            configurationParameters = mapOf(
                "reqCover.requirementsUris" to "requirements-a.yaml, requirements-b.yaml",
            ),
        )

        assertEquals(
            setOf("#reqOne", "#reqTwo"),
            tracker.expectedRequirements(),
        )
        assertEquals(setOf("#reqOne"), tracker.coveredRequirements())
    }

    @Test
    fun `combines requirements from an OpenAPI file and a CSV file`() {
        val tracker = RequirementsCoverageTracker()
        val failBuildCalled = AtomicBoolean(false)

        executeTests(
            listener = RequirementsCoverageListener(
                tracker = tracker,
                requirementsCoverageReporter = { _, _ -> },
                failBuild = { failBuildCalled.set(true) },
                systemProperty = { null },
            ),
            testClasses = arrayOf(PassingRequirementCase::class.java),
            configurationParameters = mapOf("reqCover.requirementsUris" to "requirements-a.yaml, requirements-c.csv"),
        )

        assertEquals(setOf("#reqOne", "#reqCsv"), tracker.expectedRequirements())
        assertFalse(failBuildCalled.get())
    }

    @Test
    fun `a system property takes precedence over the JUnit configuration parameter`() {
        val tracker = RequirementsCoverageTracker()
        val failBuildCalled = AtomicBoolean(false)

        executeTests(
            listener = RequirementsCoverageListener(
                tracker = tracker,
                requirementsCoverageReporter = { _, _ -> },
                failBuild = { failBuildCalled.set(true) },
                systemProperty = mapOf(
                    "reqCover.requirementsUris" to "requirements-b.yaml",
                    "reqCover.minimumRequiredCoveragePercent" to "100.0",
                )::get,
            ),
            testClasses = arrayOf(PassingRequirementCase::class.java),
            configurationParameters = mapOf(
                "reqCover.requirementsUris" to "requirements-a.yaml",
                "reqCover.minimumRequiredCoveragePercent" to "0.0",
            ),
        )

        assertEquals(setOf("#reqTwo"), tracker.expectedRequirements())
        assertTrue(failBuildCalled.get())
    }

    @Test
    fun `the JUnit configuration parameter is used when no system property is set`() {
        val tracker = RequirementsCoverageTracker()

        executeTests(
            listener = RequirementsCoverageListener(
                tracker = tracker,
                requirementsCoverageReporter = { _, _ -> },
                failBuild = {},
                systemProperty = { null },
            ),
            testClasses = arrayOf(PassingRequirementCase::class.java),
            configurationParameters = mapOf("reqCover.requirementsUris" to "requirements-a.yaml"),
        )

        assertEquals(setOf("#reqOne"), tracker.expectedRequirements())
    }

    @Test
    fun `passes the configured reports directory to the reporters`() {
        val reportsDirectories = mutableListOf<String>()

        executeTests(
            listener = RequirementsCoverageListener(
                requirementsCoverageReporter = { _, reportsDirectory -> reportsDirectories.add(reportsDirectory) },
                failBuild = {},
                systemProperty = { null },
            ),
            testClasses = arrayOf(PassingRequirementCase::class.java),
            configurationParameters = mapOf(
                "reqCover.requirementsUris" to "requirements-a.yaml",
                "reqCover.reportsDir" to "target/reqcover",
            ),
        )

        assertEquals(listOf("target/reqcover"), reportsDirectories)
    }

    @Test
    fun `marks only successful annotated tests as verified`() {
        val tracker = RequirementsCoverageTracker()

        executeTests(
            listener = RequirementsCoverageListener(
                tracker = tracker,
                requirementsCoverageReporter = { _, _ -> },
                failBuild = {},
            ),
            testClasses = arrayOf(PassingRequirementCase::class.java, FailingRequirementCase::class.java),
            configurationParameters = mapOf(
                "reqCover.requirementsUris" to "requirements-a.yaml, requirements-b.yaml",
            ),
        )

        assertTrue(tracker.isVerified("#reqOne"))
        assertFalse(tracker.isVerified("#reqTwo"))
        assertEquals(setOf("#reqTwo"), tracker.unverifiedRequirements())
    }

    @Test
    fun `does not fail when no requirements are configured but minimum coverage is 100 percent`() {
        val failBuildCalled = AtomicBoolean(false)

        executeTests(
            listener = RequirementsCoverageListener(
                requirementsCoverageReporter = { _, _ -> },
                failBuild = { failBuildCalled.set(true) },
            ),
            testClasses = arrayOf(UnannotatedPassingCase::class.java),
            configurationParameters = mapOf(
                "reqCover.minimumRequiredCoveragePercent" to "100.0",
            ),
        )

        assertFalse(failBuildCalled.get())
    }

    @Test
    fun `fails when coverage is below the minimum required threshold`() {
        val failBuildCalled = AtomicBoolean(false)

        executeTests(
            listener = RequirementsCoverageListener(
                requirementsCoverageReporter = { _, _ -> },
                failBuild = { failBuildCalled.set(true) },
            ),
            testClasses = arrayOf(UnannotatedPassingCase::class.java),
            configurationParameters = mapOf(
                "reqCover.requirementsUris" to "requirements-a.yaml",
                "reqCover.minimumRequiredCoveragePercent" to "100.0",
            ),
        )

        assertTrue(failBuildCalled.get())
    }

    @Test
    fun `writes the coverage report before failing the build`() {
        val events = mutableListOf<String>()

        executeTests(
            listener = RequirementsCoverageListener(
                requirementsCoverageReporter = { _, _ -> events.add("report") },
                failBuild = { events.add("failBuild") },
            ),
            testClasses = arrayOf(UnannotatedPassingCase::class.java),
            configurationParameters = mapOf(
                "reqCover.requirementsUris" to "requirements-a.yaml",
                "reqCover.minimumRequiredCoveragePercent" to "100.0",
            ),
        )

        assertEquals(listOf("report", "failBuild"), events)
    }

    @Test
    fun `a parameterized, repeated or factory test whose runs all fail does not cover its requirement`() {
        val tracker = verifiedBy(FailingParameterizedCase::class.java, FailingRepeatedCase::class.java, FailingFactoryCase::class.java)

        assertEquals(emptySet<String>(), tracker.verifiedRequirements())
    }

    @Test
    fun `a requirement on a test class is covered when at least one of its tests passes`() {
        val tracker = verifiedBy(ClassLevelRequirementCase::class.java)

        assertEquals(setOf("#classReq", "#reqOne"), tracker.verifiedRequirements())
    }

    @Test
    fun `a requirement on a test class is not covered when none of its tests pass`() {
        val tracker = verifiedBy(FailingClassLevelRequirementCase::class.java)

        assertEquals(emptySet<String>(), tracker.verifiedRequirements())
    }

    @Test
    fun `one passing run of a parameterized test covers its requirement`() {
        assertEquals(setOf("#paramReq"), verifiedBy(PartlyPassingParameterizedCase::class.java).verifiedRequirements())
    }

    @Test
    fun `one passing run of a repeated test covers its requirement`() {
        assertEquals(setOf("#repeatedReq"), verifiedBy(PartlyPassingRepeatedCase::class.java).verifiedRequirements())
    }

    @Test
    fun `one passing dynamic test of a test factory covers its requirement`() {
        assertEquals(setOf("#factoryReq"), verifiedBy(PartlyPassingFactoryCase::class.java).verifiedRequirements())
    }

    @Test
    fun `id is an alias for the requirement ID`() {
        assertEquals(setOf("#aliasReq"), verifiedBy(IdAliasCase::class.java).verifiedRequirements())
    }

    @Test
    fun `fails when a ForRequirement annotation has no requirement ID or two different ones`() {
        listOf(NoRequirementIdCase::class.java, TwoRequirementIdsCase::class.java).forEach { testClass ->
            val failBuildCalled = AtomicBoolean(false)

            val errors = capturedMessages(Level.SEVERE) {
                executeTests(
                    listener = RequirementsCoverageListener(
                        requirementsCoverageReporter = { _, _ -> },
                        failBuild = { failBuildCalled.set(true) },
                        systemProperty = { null },
                    ),
                    testClasses = arrayOf(testClass),
                    configurationParameters = mapOf("reqCover.requirementsUris" to "requirements-a.yaml"),
                )
            }

            assertTrue(failBuildCalled.get(), "Expected the build to fail for ${testClass.simpleName}")
            assertTrue(
                errors.any { it.startsWith("@ForRequirement on ${testClass.name}.passes ") },
                "Expected an error naming the annotated test, but got: $errors",
            )
        }
    }

    @Test
    fun `reports a ForRequirement annotation without a requirement ID once for all runs of a test`() {
        val errors = capturedMessages(Level.SEVERE) {
            executeTests(
                listener = RequirementsCoverageListener(requirementsCoverageReporter = { _, _ -> }, failBuild = {}, systemProperty = { null }),
                testClasses = arrayOf(NoRequirementIdParameterizedCase::class.java),
                configurationParameters = mapOf("reqCover.requirementsUris" to "requirements-a.yaml"),
            )
        }

        assertEquals(1, errors.count { it.startsWith("@ForRequirement on ") }, "Expected one error, but got: $errors")
    }

    @Test
    fun `fails when a configured requirements URI cannot be found`() {
        val failBuildCalled = AtomicBoolean(false)

        executeTests(
            listener = RequirementsCoverageListener(
                requirementsCoverageReporter = { _, _ -> },
                failBuild = { failBuildCalled.set(true) },
            ),
            testClasses = arrayOf(UnannotatedPassingCase::class.java),
            configurationParameters = mapOf(
                "reqCover.requirementsUris" to "requirements-a.yaml, does-not-exist.yaml",
            ),
        )

        assertTrue(failBuildCalled.get())
    }

    @Test
    fun `fails when a configured requirements file is not a supported format`() {
        val failBuildCalled = AtomicBoolean(false)

        executeTests(
            listener = RequirementsCoverageListener(
                requirementsCoverageReporter = { _, _ -> },
                failBuild = { failBuildCalled.set(true) },
            ),
            testClasses = arrayOf(UnannotatedPassingCase::class.java),
            configurationParameters = mapOf(
                "reqCover.requirementsUris" to "not-openapi.yaml",
                "reqCover.minimumRequiredCoveragePercent" to "100.0",
            ),
        )

        assertTrue(failBuildCalled.get())
    }

    @Test
    fun `an invalid CSV file fails the build with the reason in the log`() {
        mapOf(
            "requirements-c.csv?idColum=ID" to "Unknown setting 'idColum': expected header or idColumn.",
            "requirements-c.csv?idColumn=Key" to "No Key column in the header row.",
        ).forEach { (uri, reason) ->
            val failBuildCalled = AtomicBoolean(false)

            val errors = capturedMessages(Level.SEVERE) {
                executeTests(
                    listener = RequirementsCoverageListener(
                        requirementsCoverageReporter = { _, _ -> },
                        failBuild = { failBuildCalled.set(true) },
                        systemProperty = { null },
                    ),
                    testClasses = arrayOf(PassingRequirementCase::class.java),
                    configurationParameters = mapOf("reqCover.requirementsUris" to uri),
                )
            }

            assertTrue(failBuildCalled.get(), "Expected the build to fail for $uri")
            assertTrue(errors.any { it.contains(reason) }, "Expected an error containing '$reason' for $uri, but got: $errors")
        }
    }

    @Test
    fun `warns how to configure requirements when the requirements URIs value is empty`() {
        listOf("", " , ").forEach { emptyValue ->
            val warnings = capturedWarnings {
                executeTests(
                    listener = RequirementsCoverageListener(requirementsCoverageReporter = { _, _ -> }, failBuild = {}),
                    testClasses = arrayOf(PassingRequirementCase::class.java),
                    configurationParameters = mapOf("reqCover.requirementsUris" to emptyValue),
                )
            }

            assertTrue(
                warnings.any { it.contains("reqCover.requirementsUris=path/to/your/requirements") },
                "Expected a warning explaining how to configure reqCover.requirementsUris for '$emptyValue', but got: $warnings",
            )
        }
    }

    @Test
    fun `warns when a requirements file contains no requirements`() {
        val failBuildCalled = AtomicBoolean(false)

        val warnings = capturedWarnings {
            executeTests(
                listener = RequirementsCoverageListener(
                    requirementsCoverageReporter = { _, _ -> },
                    failBuild = { failBuildCalled.set(true) },
                ),
                testClasses = arrayOf(PassingRequirementCase::class.java),
                configurationParameters = mapOf("reqCover.requirementsUris" to "requirements-a.yaml, no-requirements.yaml"),
            )
        }

        assertFalse(failBuildCalled.get())
        assertTrue(
            warnings.any { it.contains("no-requirements.yaml") && it.contains("no requirements") },
            "Expected a warning naming the file without requirements, but got: $warnings",
        )
    }

    @Test
    fun `fails when a coverage setting is invalid`() {
        val failBuildCalled = AtomicBoolean(false)

        executeTests(
            listener = RequirementsCoverageListener(
                requirementsCoverageReporter = { _, _ -> },
                failBuild = { failBuildCalled.set(true) },
                systemProperty = { null },
            ),
            testClasses = arrayOf(PassingRequirementCase::class.java),
            configurationParameters = mapOf(
                "reqCover.requirementsUris" to "requirements-a.yaml",
                "reqCover.minimumRequiredCoveragePercent" to "100%",
            ),
        )

        assertTrue(failBuildCalled.get())
    }

    @Test
    fun `fails when removed reqCover requirementsUri property is configured`() {
        val failBuildCalled = AtomicBoolean(false)

        executeTests(
            listener = RequirementsCoverageListener(
                requirementsCoverageReporter = { _, _ -> },
                failBuild = { failBuildCalled.set(true) },
            ),
            testClasses = arrayOf(UnannotatedPassingCase::class.java),
            configurationParameters = mapOf(
                "reqCover.requirementsUri" to "requirements-a.yaml",
            ),
        )

        assertTrue(failBuildCalled.get())
    }

    private fun verifiedBy(vararg testClasses: Class<*>): RequirementsCoverageTracker {
        val tracker = RequirementsCoverageTracker()
        executeTests(
            listener = RequirementsCoverageListener(tracker = tracker, requirementsCoverageReporter = { _, _ -> }, failBuild = {}),
            testClasses = arrayOf(*testClasses),
            configurationParameters = mapOf("reqCover.requirementsUris" to "requirements-a.yaml"),
        )
        return tracker
    }

    private fun capturedWarnings(action: () -> Unit): List<String> = capturedMessages(Level.WARNING, action)

    private fun capturedMessages(level: Level, action: () -> Unit): List<String> {
        val logger = Logger.getLogger(RequirementsCoverageListener::class.java.name)
        val records = mutableListOf<LogRecord>()
        val handler = object : Handler() {
            override fun publish(record: LogRecord) {
                records.add(record)
            }

            override fun flush() {}

            override fun close() {}
        }
        logger.addHandler(handler)
        try {
            action()
        } finally {
            logger.removeHandler(handler)
        }
        return records.filter { it.level == level }.map { it.message }
    }

    private fun executeTests(
        listener: RequirementsCoverageListener,
        testClasses: Array<Class<*>>,
        configurationParameters: Map<String, String>,
    ) {
        val requestBuilder = LauncherDiscoveryRequestBuilder.request()
            .configurationParameter("junit.jupiter.conditions.deactivate", "org.junit.*DisabledCondition")
        configurationParameters.forEach { (key, value) ->
            requestBuilder.configurationParameter(key, value)
        }
        testClasses.forEach { testClass ->
            requestBuilder.selectors(selectClass(testClass))
        }

        LauncherFactory.create(
            LauncherConfig.builder()
                .enableTestExecutionListenerAutoRegistration(false)
                .build(),
        ).execute(requestBuilder.build(), listener)
    }

    @Disabled("Executed via the embedded JUnit launcher in RequirementsCoverageListenerTest")
    class PassingRequirementCase {
        @Test
        @ForRequirement("#reqOne")
        fun passes() {
        }
    }

    @Disabled("Executed via the embedded JUnit launcher in RequirementsCoverageListenerTest")
    class FailingRequirementCase {
        @Test
        @ForRequirement("#reqTwo")
        fun fails() {
            throw AssertionError("boom")
        }
    }

    @Disabled("Executed via the embedded JUnit launcher in RequirementsCoverageListenerTest")
    class UnannotatedPassingCase {
        @Test
        fun passes() {
        }
    }

    @Disabled("Executed via the embedded JUnit launcher in RequirementsCoverageListenerTest")
    class FailingParameterizedCase {
        @ParameterizedTest
        @ValueSource(ints = [1, 2])
        @ForRequirement("#paramReq")
        fun fails(i: Int) {
            throw AssertionError("boom $i")
        }
    }

    @Disabled("Executed via the embedded JUnit launcher in RequirementsCoverageListenerTest")
    class PartlyPassingParameterizedCase {
        @ParameterizedTest
        @ValueSource(ints = [1, 2])
        @ForRequirement("#paramReq")
        fun passesOnlyForTwo(i: Int) {
            if (i != 2) throw AssertionError("boom $i")
        }
    }

    @Disabled("Executed via the embedded JUnit launcher in RequirementsCoverageListenerTest")
    class FailingRepeatedCase {
        @RepeatedTest(2)
        @ForRequirement("#repeatedReq")
        fun fails() {
            throw AssertionError("boom")
        }
    }

    @Disabled("Executed via the embedded JUnit launcher in RequirementsCoverageListenerTest")
    class PartlyPassingRepeatedCase {
        @RepeatedTest(2)
        @ForRequirement("#repeatedReq")
        fun passesOnlyTheSecondTime(repetitionInfo: RepetitionInfo) {
            if (repetitionInfo.currentRepetition != 2) throw AssertionError("boom")
        }
    }

    @Disabled("Executed via the embedded JUnit launcher in RequirementsCoverageListenerTest")
    class FailingFactoryCase {
        @TestFactory
        @ForRequirement("#factoryReq")
        fun fails(): List<DynamicTest> =
            listOf(1, 2).map { i -> dynamicTest("fails $i") { throw AssertionError("boom $i") } }
    }

    @Disabled("Executed via the embedded JUnit launcher in RequirementsCoverageListenerTest")
    class PartlyPassingFactoryCase {
        @TestFactory
        @ForRequirement("#factoryReq")
        fun passesOnlyForTwo(): List<DynamicTest> =
            listOf(1, 2).map { i -> dynamicTest("run $i") { if (i != 2) throw AssertionError("boom $i") } }
    }

    @Disabled("Executed via the embedded JUnit launcher in RequirementsCoverageListenerTest")
    @ForRequirement("#classReq")
    class ClassLevelRequirementCase {
        @Test
        @ForRequirement("#reqOne")
        fun passes() {
        }

        @Test
        fun fails() {
            throw AssertionError("boom")
        }
    }

    @Disabled("Executed via the embedded JUnit launcher in RequirementsCoverageListenerTest")
    class IdAliasCase {
        @Test
        @ForRequirement(id = "#aliasReq")
        fun passes() {
        }
    }

    @Disabled("Executed via the embedded JUnit launcher in RequirementsCoverageListenerTest")
    class NoRequirementIdCase {
        @Test
        @ForRequirement
        fun passes() {
        }
    }

    @Disabled("Executed via the embedded JUnit launcher in RequirementsCoverageListenerTest")
    class NoRequirementIdParameterizedCase {
        @ParameterizedTest
        @ValueSource(ints = [1, 2])
        @ForRequirement
        fun passes(i: Int) {
        }
    }

    @Disabled("Executed via the embedded JUnit launcher in RequirementsCoverageListenerTest")
    class TwoRequirementIdsCase {
        @Test
        @ForRequirement(value = "#reqOne", id = "#reqTwo")
        fun passes() {
        }
    }

    @Disabled("Executed via the embedded JUnit launcher in RequirementsCoverageListenerTest")
    @ForRequirement("#classReq")
    class FailingClassLevelRequirementCase {
        @Test
        fun fails() {
            throw AssertionError("boom")
        }
    }
}
