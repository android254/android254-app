import org.gradle.api.Plugin
import org.gradle.api.Project

class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(
                versionCatalog
                    .findPlugin("kotlin-multiplatform")
                    .get()
                    .get()
                    .pluginId,
            )
            pluginManager.apply(
                versionCatalog
                    .findPlugin("android-kmp-library")
                    .get()
                    .get()
                    .pluginId,
            )
            pluginManager.apply(
                versionCatalog
                    .findPlugin("kover")
                    .get()
                    .get()
                    .pluginId,
            )
            configureKotlinMultiplatform()
        }
    }
}
