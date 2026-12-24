package ke.kotlinke.android254.core.domain.events

import ke.kotlinke.android254.core.domain.ids.SponsorId

/**
 * A company that supports the community, shown on events, sessions and jobs.
 *
 * @property id the sponsor's identifier.
 * @property name the sponsor's display name.
 * @property logoUrl the URL of the sponsor's logo.
 * @property websiteUrl the sponsor's website, or null when it has none.
 * @property description a short description of the sponsor, or null.
 */
data class Sponsor(
    val id: SponsorId,
    val name: String,
    val logoUrl: String,
    val websiteUrl: String?,
    val description: String?,
)

/**
 * A [Sponsor] attached to an [Event], with the part they play at that event.
 *
 * @property sponsor the sponsoring company.
 * @property role whether the sponsor hosts the event or supports it.
 */
data class EventSponsor(
    val sponsor: Sponsor,
    val role: SponsorRole,
)

/** The part a sponsor plays at an event. */
enum class SponsorRole {
    /** The sponsor hosts the event, usually by providing the venue. */
    Host,

    /** The sponsor supports the event without hosting it. */
    Support,
}
