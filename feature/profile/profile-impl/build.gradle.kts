plugins {
    id("android254.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:profile:profile-api"))
            implementation(project(":feature:onboarding:onboarding-api"))
            implementation(project(":feature:organise:organise-api"))
            implementation(project(":feature:people:people-api"))
            implementation(project(":feature:talks:talks-api"))
            implementation(libs.kotlinx.datetime)
            implementation(libs.androidx.paging.common)
            implementation(libs.androidx.paging.compose)
        }
    }
}
