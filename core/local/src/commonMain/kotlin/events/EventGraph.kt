package ke.kotlinke.android254.core.local.events

/**
 * Everything written for one event in a single [EventDao.upsertEvent] call.
 *
 * @property event the event row.
 * @property venue the event's venue, or null when the event is online or has no venue to cache.
 * @property sponsors the event's sponsors in display order, each with its role name.
 * @property attendees the attendee previews in display order.
 */
data class EventGraph(
    val event: EventEntity,
    val venue: VenueEntity?,
    val sponsors: List<Pair<SponsorEntity, String>>,
    val attendees: List<MemberSummaryEntity>,
)
