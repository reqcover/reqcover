pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    includeBuild("build-logic")
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "reqcover-parent"

include(
    "reqcover-core",
    "reqcover-engine",
    "reqcover-engine:reqcover-engine-test-source1",
    "reqcover-engine-cucumber",
    "reqcover-engine-junit-jupiter",
    "reqcover-engine-testng",
    "reqcover-reporter-html",
    "reqcover-reporter-xml",
    "reqcover-source-csv",
    "reqcover-source-openapi",
)
