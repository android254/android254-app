package ke.kotlinke.android254.analytics

import ke.kotlinke.android254.core.domain.analytics.Analytics

/**
 * The default [Analytics] binding. It records nothing, so the app runs before a platform
 * implementation (PostHog on Android and iOS) is supplied.
 */
object NoOpAnalytics : Analytics {
    override fun track(
        event: String,
        properties: Map<String, Any>,
    ) = Unit

    override fun screen(
        name: String,
        properties: Map<String, Any>,
    ) = Unit
}
