plugins {
    id("android254.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:events:events-api"))
            implementation(project(":feature:organise:organise-api"))
            implementation(project(":feature:ratings:ratings-api"))
            implementation(project(":feature:people:people-api"))
            implementation(project(":feature:checkin:checkin-api"))
            implementation(project(":feature:home:home-api"))
            implementation(project(":feature:onboarding:onboarding-api"))
            implementation(libs.coil.compose)
            implementation(libs.kotlinx.datetime)
        }
    }
}
