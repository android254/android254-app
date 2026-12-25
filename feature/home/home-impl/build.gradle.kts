plugins {
    id("android254.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:home:home-api"))
            implementation(project(":feature:community:community-api"))
            implementation(project(":feature:talks:talks-api"))
            implementation(project(":feature:events:events-api"))
            implementation(project(":feature:quickconnect:quickconnect-api"))
            implementation(libs.kotlinx.datetime)
        }
    }
}
