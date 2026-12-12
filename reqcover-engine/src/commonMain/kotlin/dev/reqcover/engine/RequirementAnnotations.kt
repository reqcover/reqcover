package dev.reqcover.engine

import dev.reqcover.api.ForRequirement

data class RequirementAnnotations(val requirementIds: Set<String>, val problems: List<String>)

fun requirementsOf(annotations: List<ForRequirement>, location: String): RequirementAnnotations =
    RequirementAnnotations(
        requirementIds = annotations.mapNotNull(::requirementIdOf).toSet(),
        problems = annotations.mapNotNull { problemOf(it, location) },
    )

private fun requirementIdOf(annotation: ForRequirement): String? =
    listOf(annotation.value, annotation.id).filter { it.isNotEmpty() }.distinct().singleOrNull()

private fun problemOf(annotation: ForRequirement, location: String): String? =
    when (listOf(annotation.value, annotation.id).filter { it.isNotEmpty() }.distinct().size) {
        0 -> "@ForRequirement on $location has no requirement ID."
        1 -> null
        else -> "@ForRequirement on $location has two different requirement IDs: " +
            "value = \"${annotation.value}\", id = \"${annotation.id}\". Use only one."
    }
