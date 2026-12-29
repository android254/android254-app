plugins {
    id("android254.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:organise:organise-api"))
            implementation(project(":feature:events:events-api"))
            implementation(libs.coil.compose)
            implementation(libs.kotlinx.datetime)
        }
    }
}
