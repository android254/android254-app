plugins {
    id("android254.android.application")
}

val backendDimension = "backend"

android {
    namespace = "ke.kotlinke.android254"

    defaultConfig {
        applicationId = "ke.kotlinke.android254"
        versionName = "0.1.0"
        versionCode = 1
    }

    flavorDimensions += backendDimension
    productFlavors {
        create("staging") {
            dimension = backendDimension
            applicationIdSuffix = ".staging"
        }
        create("prod") {
            dimension = backendDimension
        }
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.coil.network.ktor3)
    implementation(libs.ktor.client.okhttp)
    debugImplementation(libs.compose.ui.tooling)
}
