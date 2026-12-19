plugins {
    id("android254.kmp.library")
    id("android254.koin")
    id("android254.room")
    id("android254.kotlin.serialization")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.room.paging)
            implementation(libs.datastore.preferences.core)
            implementation(libs.okio)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.androidx.paging.common)
        }
        commonTest.dependencies {
            implementation(libs.bundles.test.common)
            implementation(libs.androidx.paging.testing)
        }
        androidHostTest.dependencies {
            implementation(libs.bundles.test.android)
            implementation(libs.sqlite.framework)
        }
    }
}
