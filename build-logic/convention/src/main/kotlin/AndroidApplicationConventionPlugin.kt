import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinBaseExtension

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(libs.findPlugin("android-application").get().get().pluginId)
            pluginManager.apply(libs.findPlugin("compose-compiler").get().get().pluginId)
            pluginManager.apply(libs.findPlugin("compose-multiplatform").get().get().pluginId)

            val compileSdkVersion = libs.version("android-compile-sdk").toInt()

            extensions.configure<ApplicationExtension> {
                compileSdk = compileSdkVersion
                defaultConfig {
                    minSdk = libs.version("android-min-sdk").toInt()
                    targetSdk = compileSdkVersion
                }
                buildTypes {
                    release {
                        isMinifyEnabled = true
                        proguardFiles(
                            getDefaultProguardFile("proguard-android-optimize.txt"),
                            "proguard-rules.pro",
                        )
                    }
                }
            }

            extensions.configure<KotlinBaseExtension> {
                jvmToolchain(libs.version("jdk").toInt())
            }
        }
    }
}
