import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.HostTestBuilder
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinBaseExtension

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(
                versionCatalog
                    .findPlugin("android-application")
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
            pluginManager.apply(
                versionCatalog
                    .findPlugin("compose-multiplatform")
                    .get()
                    .get()
                    .pluginId,
            )

            val compileSdkVersion = versionCatalog.version("android-compile-sdk").toInt()

            extensions.configure<ApplicationExtension> {
                compileSdk = compileSdkVersion
                defaultConfig {
                    minSdk = versionCatalog.version("android-min-sdk").toInt()
                    targetSdk = compileSdkVersion
                }
                lint {
                    toolchain {
                        languageVersion.set(JavaLanguageVersion.of(versionCatalog.version("jdk").toInt()))
                    }
                }
                testOptions {
                    unitTests.isIncludeAndroidResources = true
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

            extensions.configure<ApplicationAndroidComponentsExtension> {
                beforeVariants { variantBuilder ->
                    variantBuilder.hostTests[HostTestBuilder.UNIT_TEST_TYPE]?.enable = true
                }
            }

            extensions.configure<KotlinBaseExtension> {
                jvmToolchain(versionCatalog.version("jdk").toInt())
            }
        }
    }
}
