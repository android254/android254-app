import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class KmpComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(libs.findPlugin("compose-multiplatform").get().get().pluginId)
            pluginManager.apply(libs.findPlugin("compose-compiler").get().get().pluginId)

            extensions.configure<KotlinMultiplatformExtension> {
                sourceSets.getByName("commonMain").dependencies {
                    implementation(libs.findBundle("compose").get())
                }
                sourceSets.getByName("androidMain").dependencies {
                    implementation(libs.findLibrary("compose-ui-tooling").get())
                }
            }
        }
    }
}
