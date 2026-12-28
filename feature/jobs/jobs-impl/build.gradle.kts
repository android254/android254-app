plugins {
    id("android254.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:jobs:jobs-api"))
            implementation(project(":feature:community:community-api"))
            implementation(libs.androidx.paging.common)
            implementation(libs.androidx.paging.compose)
            implementation(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(libs.androidx.paging.testing)
        }
    }
}
