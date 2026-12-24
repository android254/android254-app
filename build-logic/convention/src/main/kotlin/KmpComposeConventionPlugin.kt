import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class KmpComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(
                versionCatalog
                    .findPlugin("compose-multiplatform")
                    .get()
                    .get()
                    .pluginId,
            )
            pluginManager.apply(
                versionCatalog
                    .findPlugin("compose-compiler")
                    .get()
                    .get()
                    .pluginId,
            )

            extensions.configure<KotlinMultiplatformExtension> {
                extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
                    androidResources.enable = true
                }
                sourceSets.getByName("commonMain").dependencies {
                    implementation(versionCatalog.findBundle("compose").get())
                }
                sourceSets.getByName("androidMain").dependencies {
                    implementation(versionCatalog.findLibrary("compose-ui-tooling").get())
                }
            }
        }
    }
}
