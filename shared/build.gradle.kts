import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    id("android254.kmp.library")
    id("android254.kmp.compose")
    id("android254.koin")
    id("android254.kotlin.serialization")
}

kotlin {
    targets.withType<KotlinNativeTarget>().configureEach {
        binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:ui"))
            implementation(project(":core:navigation"))
            implementation(project(":core:domain"))
            implementation(project(":core:testing"))
            implementation(project(":core:network"))
            implementation(project(":core:local"))
            implementation(project(":core:data"))
            implementation(project(":core:platform"))
            implementation(project(":feature:checkin:checkin-api"))
            implementation(project(":feature:checkin:checkin-impl"))
            implementation(project(":feature:community:community-api"))
            implementation(project(":feature:community:community-impl"))
            implementation(project(":feature:events:events-api"))
            implementation(project(":feature:events:events-impl"))
            implementation(project(":feature:home:home-api"))
            implementation(project(":feature:home:home-impl"))
            implementation(project(":feature:jobs:jobs-api"))
            implementation(project(":feature:jobs:jobs-impl"))
            implementation(project(":feature:notifications:notifications-api"))
            implementation(project(":feature:notifications:notifications-impl"))
            implementation(project(":feature:organise:organise-api"))
            implementation(project(":feature:organise:organise-impl"))
            implementation(project(":feature:people:people-api"))
            implementation(project(":feature:people:people-impl"))
            implementation(project(":feature:profile:profile-api"))
            implementation(project(":feature:profile:profile-impl"))
            implementation(project(":feature:ratings:ratings-api"))
            implementation(project(":feature:ratings:ratings-impl"))
            implementation(project(":feature:talks:talks-api"))
            implementation(project(":feature:talks:talks-impl"))
            implementation(project(":feature:onboarding:onboarding-api"))
            implementation(project(":feature:onboarding:onboarding-impl"))
            implementation(libs.material3.adaptive.navigation.suite)
            implementation(libs.bundles.koin.compose)
            implementation(libs.bundles.lifecycle.compose)
            implementation(libs.compose.hot.reload.runtime.api)
            implementation(libs.coil.compose)
            implementation(libs.sentry.kotlin.multiplatform)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.bundles.test.common)
        }
        androidMain.dependencies {
            implementation(libs.posthog.android)
            implementation(libs.kmpworkmanager)
        }
        androidHostTest.dependencies {
            implementation(libs.kmpworker.testing)
            implementation(libs.koin.test)
            implementation(libs.bundles.test.android)
        }
    }
}
