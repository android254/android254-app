package ke.kotlinke.android254.core.local.events

import androidx.room.Embedded
import androidx.room.Relation

/**
 * An event read with its venue, sponsors and attendee previews.
 *
 * @property event the event row.
 * @property venue the event's venue, or null when the event is online.
 * @property sponsorLinks the sponsor links with their sponsors, in storage order; read [sponsors] for display order.
 * @property attendeeLinks the attendee links with their members, in storage order; read [attendees] for display order.
 */
data class EventWithDetails(
    @Embedded val event: EventEntity,
    @Relation(parentColumn = "venueId", entityColumn = "id")
    val venue: VenueEntity?,
    @Relation(parentColumn = "id", entityColumn = "eventId", entity = EventSponsorCrossRef::class)
    val sponsorLinks: List<EventSponsorWithSponsor>,
    @Relation(parentColumn = "id", entityColumn = "eventId", entity = EventAttendeeCrossRef::class)
    val attendeeLinks: List<EventAttendeeWithMember>,
) {
    /** The event's sponsors with their roles, in `position` order. */
    val sponsors: List<SponsoredBy>
        get() = sponsorLinks.sortedBy { it.link.position }.map { SponsoredBy(it.sponsor, it.link.role) }

    /** The event's attendee previews, in `position` order. */
    val attendees: List<MemberSummaryEntity>
        get() = attendeeLinks.sortedBy { it.link.position }.map { it.member }
}

/**
 * A sponsor attached to an event, with the role they play there.
 *
 * @property sponsor the sponsoring company.
 * @property role the sponsor's role name, such as `Host` or `Support`.
 */
data class SponsoredBy(
    val sponsor: SponsorEntity,
    val role: String,
)

/** A sponsor link read with its sponsor. */
data class EventSponsorWithSponsor(
    @Embedded val link: EventSponsorCrossRef,
    @Relation(parentColumn = "sponsorId", entityColumn = "id")
    val sponsor: SponsorEntity,
)

/** An attendee link read with its member preview. */
data class EventAttendeeWithMember(
    @Embedded val link: EventAttendeeCrossRef,
    @Relation(parentColumn = "memberId", entityColumn = "id")
    val member: MemberSummaryEntity,
)
