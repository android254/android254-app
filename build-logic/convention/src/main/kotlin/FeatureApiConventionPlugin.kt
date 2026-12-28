import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class FeatureApiConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("android254.kmp.library")
            pluginManager.apply("android254.kotlin.serialization")
            pluginManager.apply(
                versionCatalog
                    .findPlugin("compose-compiler")
                    .get()
                    .get()
                    .pluginId,
            )

            extensions.configure<KotlinMultiplatformExtension> {
                sourceSets.getByName("commonMain").dependencies {
                    implementation(project(":core:navigation"))
                    implementation(project(":core:domain"))
                    implementation(versionCatalog.findLibrary("compose-runtime").get())
                    implementation(versionCatalog.findLibrary("kotlinx-coroutines-core").get())
                }
            }
        }
    }
}
