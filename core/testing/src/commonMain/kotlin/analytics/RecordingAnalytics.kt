package ke.kotlinke.android254.core.testing.analytics

import ke.kotlinke.android254.core.domain.analytics.Analytics

/**
 * A test [Analytics] that keeps every call in the order it was made, so tests can assert on [calls].
 */
class RecordingAnalytics : Analytics {
    /** One recorded call to [Analytics]. */
    sealed interface Call {
        /** A [Analytics.track] call. */
        data class Track(
            val event: String,
            val properties: Map<String, Any>,
        ) : Call

        /** A [Analytics.screen] call. */
        data class Screen(
            val name: String,
            val properties: Map<String, Any>,
        ) : Call
    }

    private val recorded = mutableListOf<Call>()

    /** Every call made so far, oldest first. */
    val calls: List<Call> get() = recorded.toList()

    override fun track(
        event: String,
        properties: Map<String, Any>,
    ) {
        recorded += Call.Track(event, properties)
    }

    override fun screen(
        name: String,
        properties: Map<String, Any>,
    ) {
        recorded += Call.Screen(name, properties)
    }
}
