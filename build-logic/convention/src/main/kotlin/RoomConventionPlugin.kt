import androidx.room.gradle.RoomExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class RoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(
                versionCatalog
                    .findPlugin("ksp")
                    .get()
                    .get()
                    .pluginId,
            )
            pluginManager.apply(
                versionCatalog
                    .findPlugin("room")
                    .get()
                    .get()
                    .pluginId,
            )

            extensions.configure<RoomExtension> {
                schemaDirectory("$projectDir/schemas")
            }

            extensions.configure<KotlinMultiplatformExtension> {
                sourceSets.getByName("commonMain").dependencies {
                    implementation(versionCatalog.findLibrary("room-runtime").get())
                    implementation(versionCatalog.findLibrary("sqlite-bundled").get())
                }
            }

            dependencies {
                val roomCompiler = versionCatalog.findLibrary("room-compiler").get()
                add("kspAndroid", roomCompiler)
                add("kspIosArm64", roomCompiler)
                add("kspIosSimulatorArm64", roomCompiler)
            }
        }
    }
}
