package dev.reqcover.junit.jupiter

import dev.reqcover.api.ForRequirement
import dev.reqcover.engine.ReqCoverConfiguration
import dev.reqcover.engine.RequirementsCoverageTracker
import dev.reqcover.engine.CoverageRunLog
import dev.reqcover.engine.finishCoverageRun
import dev.reqcover.engine.loadAllRequirements
import dev.reqcover.engine.report
import dev.reqcover.engine.requirementsOf
import org.junit.platform.commons.logging.LoggerFactory
import org.junit.platform.engine.TestExecutionResult
import org.junit.platform.engine.support.descriptor.MethodSource
import org.junit.platform.launcher.TestExecutionListener
import org.junit.platform.launcher.TestIdentifier
import org.junit.platform.launcher.TestPlan
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.system.exitProcess

class RequirementsCoverageListener @JvmOverloads constructor(
    private val tracker: RequirementsCoverageTracker = RequirementsCoverageTracker(),
    private val requirementsCoverageReporter: (RequirementsCoverageTracker, String) -> Unit = ::report,
    private val failBuild: () -> Unit = { exitProcess(1) },
    private val systemProperty: (String) -> String? = System::getProperty,
) : TestExecutionListener {
    private val logger = LoggerFactory.getLogger(RequirementsCoverageListener::class.java)
    private val annotationProblems = ConcurrentLinkedQueue<String>()

    private fun configuration(testPlan: TestPlan): ReqCoverConfiguration =
        ReqCoverConfiguration(listOf(systemProperty, { key -> testPlan.configurationParameters.get(key).orElse(null) }))

    override fun testPlanExecutionStarted(testPlan: TestPlan) {
        val config = configuration(testPlan)
        val removedRequirementsUri = config.value("reqCover.requirementsUri")
        if (removedRequirementsUri != null) {
            logger.error {
                "The reqCover.requirementsUri configuration parameter has been removed. " +
                    "Use reqCover.requirementsUris instead."
            }
            failBuild()
            return
        }
        val requirementsUris = config.requirementsUris()
        if (requirementsUris.isEmpty()) {
            logger.warn {
                """ReqCover is on the classpath, but no requirements specification has been provided.
The recommended solution is to add the following line to your junit-platform.properties file:
reqCover.requirementsUris=path/to/your/requirements
This will enable ReqCover to check the requirements coverage against your requirements specification.
"""
            }
            return
        }
        val loaded = loadAllRequirements(requirementsUris)
        tracker.expectAll(loaded.requirements)
        loaded.failures.forEach { failure ->
            logger.error(failure.cause) { "${failure.message}. Check the reqCover.requirementsUris configuration parameter." }
        }
        loaded.urisWithoutRequirements.forEach { uri ->
            logger.warn { "Requirements file at URI: $uri contains no requirements. Check the reqCover.requirementsUris configuration parameter." }
        }
        if (loaded.failures.isNotEmpty()) failBuild()
    }

    override fun executionFinished(testIdentifier: TestIdentifier, testExecutionResult: TestExecutionResult) {
        if (testIdentifier.isTest && testExecutionResult.status == TestExecutionResult.Status.SUCCESSFUL) {
            val source = testIdentifier.source.orElse(null)
            if (source is MethodSource) {
                val requirements = requirementsOf(
                    annotations = (source.javaMethod.getAnnotationsByType(ForRequirement::class.java) +
                        source.javaClass.getAnnotationsByType(ForRequirement::class.java)).toList(),
                    location = "${source.className}.${source.methodName}",
                )
                requirements.requirementIds.forEach(tracker::verified)
                annotationProblems.addAll(requirements.problems)
            }
        }
    }

    override fun testPlanExecutionFinished(testPlan: TestPlan) {
        val configuration = configuration(testPlan)
        finishCoverageRun(
            tracker = tracker,
            policy = configuration.coveragePolicy(),
            configurationProblems = configuration.problems() + annotationProblems.distinct(),
            report = { requirementsCoverageReporter(it, configuration.reportsDirectory()) },
            failBuild = failBuild,
            log = object : CoverageRunLog {
                override fun info(message: String) = logger.info { message }
                override fun warning(message: String) = logger.warn { message }
                override fun error(message: String) = logger.error { message }
            },
        )
    }
}
