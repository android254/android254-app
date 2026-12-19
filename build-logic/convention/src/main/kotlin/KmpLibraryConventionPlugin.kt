import org.gradle.api.Plugin
import org.gradle.api.Project

class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(libs.findPlugin("kotlin-multiplatform").get().get().pluginId)
            pluginManager.apply(libs.findPlugin("android-kmp-library").get().get().pluginId)
            configureKotlinMultiplatform()
        }
    }
}
