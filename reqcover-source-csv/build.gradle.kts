plugins {
    kotlin("multiplatform")
    id("git-publishing")
}

kotlin {
    jvm()

    sourceSets {
        jvmMain.dependencies {
            api(project(":reqcover-engine"))
        }
        jvmTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}
