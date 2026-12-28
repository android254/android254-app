package ke.kotlinke.android254.feature.onboarding.impl.analytics

import ke.kotlinke.android254.core.domain.analytics.Analytics

internal object OnboardingEvents {
    const val ONBOARDING_VIEWED = "onboarding_viewed"
    const val INTEREST_SELECTED = "interest_selected"
    const val ONBOARDING_SKIPPED = "onboarding_skipped"
    const val ONBOARDING_COMPLETED = "onboarding_completed"
    const val SIGN_IN_STARTED = "sign_in_started"
    const val SIGN_IN_SUCCEEDED = "sign_in_succeeded"
    const val SIGN_IN_FAILED = "sign_in_failed"
    const val GUEST_CONTINUED = "guest_continued"

    const val VARIANT = "variant"
    const val STEP = "step"
    const val TOPIC = "topic"
    const val TOPICS = "topics"
    const val SIGNED_IN = "signed_in"
    const val PROVIDER = "provider"

    const val VARIANT_B = "B"
    const val PROVIDER_GITHUB = "github"
}

internal fun Analytics.trackOnboarding(
    event: String,
    vararg properties: Pair<String, Any>,
) {
    track(event, mapOf(OnboardingEvents.VARIANT to OnboardingEvents.VARIANT_B) + properties)
}
