plugins {
    id("android254.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:talks:talks-api"))
            implementation(project(":feature:events:events-api"))
            implementation(project(":feature:ratings:ratings-api"))
            implementation(libs.androidx.paging.common)
            implementation(libs.androidx.paging.compose)
            implementation(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(libs.androidx.paging.testing)
        }
    }
}
