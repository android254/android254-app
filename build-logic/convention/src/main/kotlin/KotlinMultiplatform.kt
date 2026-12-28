import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Project
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

internal fun Project.configureKotlinMultiplatform() {
    extensions.configure<KotlinMultiplatformExtension> {
        jvmToolchain(versionCatalog.version("jdk").toInt())

        extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
            namespace = androidNamespace()
            compileSdk = versionCatalog.version("android-compile-sdk").toInt()
            minSdk = versionCatalog.version("android-min-sdk").toInt()
            lint {
                toolchain {
                    languageVersion.set(JavaLanguageVersion.of(versionCatalog.version("jdk").toInt()))
                }
            }
            withHostTest {
                isIncludeAndroidResources = true
            }
        }

        iosArm64()
        iosSimulatorArm64()

        sourceSets.getByName("commonTest").dependencies {
            implementation(kotlin("test"))
        }
    }
}

internal fun Project.androidNamespace(): String = "ke.kotlinke.android254." + path.trimStart(':').replace(':', '.').replace("-", "")
