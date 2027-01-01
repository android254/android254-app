package ke.kotlinke.android254.core.network.events

import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import ke.kotlinke.android254.core.network.people.TopicDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * An event, from `docs/api/contract.md` → Meetups → Models. Returned by `GET /v1/chapters/{chapterId}/events` and
 * `GET /v1/events/{id}`.
 *
 * @property id the event's ID, for example `evt_2701`.
 * @property chapterId the ID of the chapter that hosts the event.
 * @property title the event's title.
 * @property description the event's description.
 * @property startsAt when the event starts.
 * @property endsAt when the event ends.
 * @property doorsOpenAt when the doors open.
 * @property location where the event happens: a venue or an online join link.
 * @property capacity the seat limit, or null when the event has no limit.
 * @property goingCount the number of members who RSVP'd as going.
 * @property sessionCount the number of sessions in the event.
 * @property status whether the event is scheduled or cancelled.
 * @property sponsors the sponsors of the event, with their roles.
 * @property coverImageUrl the cover image URL, or null when the event has none.
 * @property topics what the event is about.
 * @property organisers the members who run the event.
 */
@Serializable
data class EventDto(
    val id: String,
    val chapterId: String,
    val title: String,
    val description: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val doorsOpenAt: Instant,
    val location: EventLocationDto,
    val capacity: Int?,
    val goingCount: Int,
    val sessionCount: Int,
    val status: EventStatus,
    val sponsors: List<EventSponsorDto>,
    val coverImageUrl: String?,
    val topics: List<TopicDto> = emptyList(),
    val organisers: List<MemberSummaryDto> = emptyList(),
)

/**
 * Where an event happens. The `type` discriminator picks the case: `IN_PERSON` carries a [InPerson.venue], and
 * `ONLINE` carries a [Online.joinUrl] when the viewer may see it.
 */
@Serializable
sealed interface EventLocationDto {
    /**
     * An event at a venue.
     *
     * @property venue the venue.
     */
    @Serializable
    @SerialName("IN_PERSON")
    data class InPerson(
        val venue: VenueDto,
    ) : EventLocationDto

    /**
     * An event held online.
     *
     * @property joinUrl the link members use to join, or null when the viewer may not see it.
     */
    @Serializable
    @SerialName("ONLINE")
    data class Online(
        val joinUrl: String? = null,
    ) : EventLocationDto
}

/** Whether an event is scheduled or cancelled. The names are the contract's values. */
@Serializable
enum class EventStatus {
    SCHEDULED,
    CANCELLED,
}

/**
 * A venue, from `docs/api/contract.md` → Meetups → Models.
 *
 * @property id the venue's ID, for example `ven_01`.
 * @property name the venue's name.
 * @property address the venue's address.
 * @property directions how to find the venue inside the building, or null when unset.
 * @property wifi the Wi-Fi details to share, or null when the venue has none.
 * @property mapUrl the map link, or null when the venue has none.
 */
@Serializable
data class VenueDto(
    val id: String,
    val name: String,
    val address: String,
    val directions: String?,
    val wifi: WifiInfoDto?,
    val mapUrl: String?,
)

/**
 * The Wi-Fi details of a [VenueDto].
 *
 * @property network the network name.
 * @property password the network password.
 */
@Serializable
data class WifiInfoDto(
    val network: String,
    val password: String,
)

/**
 * A sponsor, from `docs/api/contract.md` → Meetups → Models.
 *
 * @property id the sponsor's ID, for example `spn_kasha`.
 * @property name the sponsor's name.
 * @property logoUrl the logo image URL.
 * @property websiteUrl the sponsor's website, or null when unset.
 * @property description a short description of the sponsor, or null when unset.
 */
@Serializable
data class SponsorDto(
    val id: String,
    val name: String,
    val logoUrl: String,
    val websiteUrl: String?,
    val description: String?,
)

/**
 * A sponsor's part in an event.
 *
 * @property sponsor the sponsor.
 * @property role the sponsor's role in the event.
 */
@Serializable
data class EventSponsorDto(
    val sponsor: SponsorDto,
    val role: SponsorRole,
)

/** A sponsor's role in an event. The names are the contract's values. */
@Serializable
enum class SponsorRole {
    HOST,
    SUPPORT,
}

/**
 * A session within an event, from `docs/api/contract.md` → Meetups → Models. Returned by
 * `GET /v1/events/{eventId}/sessions` and `GET /v1/sessions/{id}`.
 *
 * @property id the session's ID, for example `ses_01`.
 * @property eventId the ID of the event the session belongs to.
 * @property title the session's title.
 * @property description the session's description.
 * @property format the kind of session.
 * @property startsAt when the session starts.
 * @property endsAt when the session ends.
 * @property speakers the speakers of the session.
 * @property room the room the session is in, or null when unset.
 * @property poll the live poll of the session, or null when it has none.
 * @property topics the topics the session covers, in server order.
 * @property takeaways what attendees learn, in server order.
 * @property resources the slides, demo repo and recording, in server order.
 */
@Serializable
data class SessionDto(
    val id: String,
    val eventId: String,
    val title: String,
    val description: String,
    val format: SessionFormat,
    val startsAt: Instant,
    val endsAt: Instant,
    val speakers: List<SpeakerDto>,
    val room: String?,
    val poll: LivePollDto?,
    val topics: List<TopicDto> = emptyList(),
    val takeaways: List<SessionTakeawayDto> = emptyList(),
    val resources: List<SessionResourceDto> = emptyList(),
    val stage: SessionStageDto? = null,
)

@Serializable
enum class SessionStageDto {
    UPCOMING,
    LIVE,
    ENDED,
}

/** The kind of a [SessionDto]. The names are the contract's values. */
@Serializable
enum class SessionFormat {
    TALK,
    PANEL,
    WORKSHOP,
    LIGHTNING,
    BREAK,
}

@Serializable
data class SessionTakeawayDto(
    val title: String,
    val description: String? = null,
)

@Serializable
enum class SessionResourceKindDto {
    SLIDES,
    DEMO_REPO,
    RECORDING,
}

@Serializable
data class SessionResourceDto(
    val kind: SessionResourceKindDto,
    val url: String? = null,
    val detail: String? = null,
)

/**
 * A speaker on a session, from `docs/api/contract.md` → Meetups → Models.
 *
 * @property id the speaker's ID, for example `spk_01`.
 * @property name the speaker's name.
 * @property headline a short line under the name, or null when unset.
 * @property company the speaker's company, or null when unset.
 * @property avatarUrl the avatar image URL, or null when the speaker has none.
 * @property bio the longer bio, or null when unset.
 * @property memberId the ID of the speaker's member profile, or null when the speaker has none.
 * @property tag a short badge for the speaker, such as a community programme, or null when unset.
 */
@Serializable
data class SpeakerDto(
    val id: String,
    val name: String,
    val headline: String?,
    val company: String?,
    val avatarUrl: String?,
    val bio: String?,
    val memberId: String?,
    val tag: String? = null,
)

/**
 * A live poll on a session, from `docs/api/contract.md` → Meetups → Models.
 *
 * @property sponsor the sponsor of the poll, or null when the poll is not sponsored.
 * @property isOpen whether members can vote now.
 */
@Serializable
data class LivePollDto(
    val sponsor: SponsorDto?,
    val isOpen: Boolean,
)
