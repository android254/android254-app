plugins {
    id("android254.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:onboarding:onboarding-api"))
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}
