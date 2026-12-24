import org.gradle.api.tasks.options.Option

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
    implementation(project(":core:ui"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.coil.network.ktor3)
    implementation(libs.ktor.client.okhttp)
    debugImplementation(libs.compose.ui.tooling)
}

// The Android CLI's preview renderer only asks for a "debug" variant, which flavours remove.
// This task takes its options and hands them to the staging debug variant's task.
abstract class DebugComposePreviewRunfiles : DefaultTask() {
    @get:Input
    @get:Option(option = "compose-preview-manifest-file", description = "Passed on to the stagingDebug task.")
    abstract val manifestPath: Property<String>
}

val debugComposePreviewRunfiles =
    tasks.register<DebugComposePreviewRunfiles>("generateDebugComposePreviewRunfiles") {
        dependsOn("generateStagingDebugComposePreviewRunfiles")
    }

tasks.matching { it.name == "generateStagingDebugComposePreviewRunfiles" }.configureEach {
    val manifestFile = javaClass.getMethod("getComposePreviewManifestFile").invoke(this) as RegularFileProperty
    manifestFile.fileProvider(debugComposePreviewRunfiles.flatMap { it.manifestPath }.map { File(it) })
}
