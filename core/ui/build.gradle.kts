plugins {
    id("android254.kmp.library")
    id("android254.kmp.compose")
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.coil.compose)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.bundles.lifecycle.compose)
        }
        commonTest.dependencies {
            implementation(libs.bundles.test.common)
        }
    }
}

compose.resources {
    packageOfResClass = "ke.kotlinke.android254.core.ui.resources"
    publicResClass = true
}
