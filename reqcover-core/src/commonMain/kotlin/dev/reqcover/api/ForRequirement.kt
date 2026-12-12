package dev.reqcover.api

/**
 * Annotates a test case to indicate that it is associated with a specific requirement.
 * On a test class, the requirement is covered when at least one test in the class passes.
 * Java and Kotlin can both write `@ForRequirement("#getUsers/200")`.
 * @param value The identifier of the requirement this test case covers.
 * @param id Alias for [value], for code that names the attribute: `@ForRequirement(id = "#getUsers/200")`.
 */
@Repeatable
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS)
annotation class ForRequirement(val value: String = "", val id: String = "")
