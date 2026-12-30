pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Android254"

include(":androidApp")
include(":core:data")
include(":core:domain")
include(":core:local")
include(":core:navigation")
include(":core:network")
include(":core:platform")
include(":core:testing")
include(":core:ui")
include(":feature:checkin:checkin-api")
include(":feature:checkin:checkin-impl")
include(":feature:community:community-api")
include(":feature:community:community-impl")
include(":feature:events:events-api")
include(":feature:events:events-impl")
include(":feature:home:home-api")
include(":feature:home:home-impl")
include(":feature:jobs:jobs-api")
include(":feature:jobs:jobs-impl")
include(":feature:notifications:notifications-api")
include(":feature:notifications:notifications-impl")
include(":feature:organise:organise-api")
include(":feature:organise:organise-impl")
include(":feature:people:people-api")
include(":feature:people:people-impl")
include(":feature:profile:profile-api")
include(":feature:profile:profile-impl")
include(":feature:ratings:ratings-api")
include(":feature:ratings:ratings-impl")
include(":feature:onboarding:onboarding-api")
include(":feature:onboarding:onboarding-impl")
include(":feature:talks:talks-api")
include(":feature:talks:talks-impl")
include(":shared")
