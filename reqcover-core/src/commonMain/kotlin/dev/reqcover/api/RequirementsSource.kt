package dev.reqcover.api

/**
 * Has no effect: the listeners do not read it. Configure the requirements with `reqCover.requirementsUris`.
 * @param uri URI to find the requirements.
 */
@Deprecated(
    "@RequirementsSource has no effect and will be removed. Configure the requirements with reqCover.requirementsUris.",
)
@Repeatable
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
annotation class RequirementsSource(val uri: String)
