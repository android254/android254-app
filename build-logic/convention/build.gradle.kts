plugins {
    `kotlin-dsl`
}

group = "ke.kotlinke.android254.buildlogic"

kotlin {
    jvmToolchain(21)
}

dependencies {
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.kotlin.compose.compiler.gradle.plugin)
    compileOnly(libs.kotlin.serialization.gradle.plugin)
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.compose.gradle.plugin)
    compileOnly(libs.ksp.gradle.plugin)
    compileOnly(libs.room.gradle.plugin)
    compileOnly(libs.koin.compiler.gradle.plugin)
    compileOnly(libs.kover.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "android254.kmp.library"
            implementationClass = "KmpLibraryConventionPlugin"
        }
        register("kmpCompose") {
            id = "android254.kmp.compose"
            implementationClass = "KmpComposeConventionPlugin"
        }
        register("kotlinSerialization") {
            id = "android254.kotlin.serialization"
            implementationClass = "KotlinSerializationConventionPlugin"
        }
    }
}
