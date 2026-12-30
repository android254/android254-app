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
            implementation(project(":feature:ratings:ratings-api"))
            implementation(project(":feature:checkin:checkin-api"))
            implementation(libs.kotlinx.datetime)
        }
    }
}
