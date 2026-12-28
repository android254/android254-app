package ke.kotlinke.android254.core.domain.analytics

/**
 * Records product analytics: named events and screen views.
 *
 * Implementations live in the platform layers (PostHog on Android and iOS). Features depend on this
 * interface only, so the domain stays free of any analytics SDK.
 *
 * Properties must not hold personal data (names, emails, handles, phone numbers or free-text
 * user input). Use opaque IDs or coarse values such as counts and booleans instead.
 */
interface Analytics {
    /**
     * Records a named event, such as `"rsvp_tapped"`.
     *
     * @param event the event name.
     * @param properties extra details about the event. Must not contain personal data.
     */
    fun track(
        event: String,
        properties: Map<String, Any> = emptyMap(),
    )

    /**
     * Records that a screen became visible.
     *
     * @param name the screen's stable name, such as `"Home"`.
     * @param properties extra details about the screen view. Must not contain personal data.
     */
    fun screen(
        name: String,
        properties: Map<String, Any> = emptyMap(),
    )
}
