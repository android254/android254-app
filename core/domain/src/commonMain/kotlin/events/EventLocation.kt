package ke.kotlinke.android254.core.domain.events

/** Where an [Event] takes place: at a venue, or online. */
sealed interface EventLocation {
    /**
     * The event is held at a venue, and members attend in person.
     *
     * @property venue the venue the event is held at.
     */
    data class InPerson(
        val venue: Venue,
    ) : EventLocation

    /**
     * The event is held online. Online events have no ticket and no door check-in.
     *
     * @property joinUrl the link members follow to join the event, or null when the viewer may not see it.
     */
    data class Online(
        val joinUrl: String?,
    ) : EventLocation
}
