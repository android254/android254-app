plugins {
    id("android254.feature.impl")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:community:community-api"))
        }
    }
}
