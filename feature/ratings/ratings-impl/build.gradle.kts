plugins {
    id("android254.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:ratings:ratings-api"))
            implementation(libs.kotlinx.datetime)
        }
    }
}
