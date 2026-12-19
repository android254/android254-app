plugins {
    id("android254.kmp.library")
    id("android254.koin")
    id("android254.kotlin.serialization")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:domain"))
            implementation(project(":core:network"))
            implementation(project(":core:local"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.androidx.paging.common)
            implementation(libs.room.runtime)
            implementation(libs.okio)
        }
        commonTest.dependencies {
            implementation(libs.bundles.test.common)
            implementation(libs.androidx.paging.testing)
            implementation(libs.ktor.client.mock)
            implementation(libs.sqlite.bundled)
        }
        androidHostTest.dependencies {
            implementation(libs.bundles.test.android)
            implementation(libs.sqlite.framework)
        }
    }
}
