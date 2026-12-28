plugins {
    id("android254.kmp.library")
    id("android254.kmp.compose")
    id("android254.kotlin.serialization")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.navigation3.ui)
            api(libs.androidx.lifecycle.viewmodel.navigation3)
            api(libs.material3.adaptive.navigation3)
            api(libs.kotlinx.serialization.core)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
        }
    }
}
