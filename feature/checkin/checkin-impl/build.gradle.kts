plugins {
    id("android254.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:checkin:checkin-api"))
            implementation(libs.kotlinx.datetime)
        }
    }
}
