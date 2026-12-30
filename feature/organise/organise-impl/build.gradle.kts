plugins {
    id("android254.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:organise:organise-api"))
            implementation(project(":feature:events:events-api"))
            implementation(project(":feature:ratings:ratings-api"))
            implementation(libs.coil.compose)
            implementation(libs.kotlinx.datetime)
            implementation(libs.androidx.paging.common)
            implementation(libs.androidx.paging.compose)
        }
        commonTest.dependencies {
            implementation(libs.androidx.paging.testing)
        }
    }
}
