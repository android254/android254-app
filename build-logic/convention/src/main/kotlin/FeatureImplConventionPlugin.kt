import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class FeatureImplConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("android254.kmp.library")
            pluginManager.apply("android254.kmp.compose")
            pluginManager.apply("android254.koin")

            extensions.configure<KotlinMultiplatformExtension> {
                sourceSets.getByName("commonMain").dependencies {
                    implementation(project(":core:ui"))
                    implementation(project(":core:domain"))
                    implementation(project(":core:navigation"))
                    implementation(project(":core:platform"))
                    implementation(versionCatalog.findBundle("koin-compose").get())
                    implementation(versionCatalog.findBundle("lifecycle-compose").get())
                }
                sourceSets.getByName("commonTest").dependencies {
                    implementation(project(":core:testing"))
                    implementation(versionCatalog.findBundle("test-common").get())
                }
            }
        }
    }
}
