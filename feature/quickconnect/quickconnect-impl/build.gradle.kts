plugins {
    id("android254.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:quickconnect:quickconnect-api"))
            implementation(project(":feature:people:people-api"))
            implementation(project(":feature:community:community-api"))
            implementation(libs.kotlinx.datetime)
        }
    }
}
