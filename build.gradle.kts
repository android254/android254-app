plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kmp.library) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.koin.compiler) apply false
    alias(libs.plugins.kover)
}

val koverExcludedProjects = setOf(":core:ui", ":androidApp")

dependencies {
    subprojects
        .map { it.path }
        .filter { path ->
            path !in koverExcludedProjects && !path.endsWith("-api") && subprojects.none { it.path.startsWith("$path:") }
        }
        .forEach { kover(project(it)) }
}

kover {
    reports {
        filters {
            excludes {
                classes(
                    "*_Impl",
                    "*_Impl$*",
                    "*ComposableSingletons*",
                    "*.BuildConfig",
                    "*.Res",
                    "*.Res$*",
                    "koin.plugin.hints.*",
                )
            }
        }
    }
}
