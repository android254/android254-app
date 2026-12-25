plugins {
    id("android254.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:people:people-api"))
            implementation(project(":feature:community:community-api"))
            implementation(project(":feature:events:events-api"))
            implementation(project(":feature:quickconnect:quickconnect-api"))
            implementation(libs.kotlinx.datetime)
            implementation(libs.androidx.paging.common)
            implementation(libs.androidx.paging.compose)
        }
        commonTest.dependencies {
            implementation(libs.androidx.paging.testing)
        }
    }
}
