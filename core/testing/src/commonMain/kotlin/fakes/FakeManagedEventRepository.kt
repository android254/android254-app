package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.Venue
import ke.kotlinke.android254.core.domain.events.WifiInfo
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.VenueId
import ke.kotlinke.android254.core.domain.organiser.ManagedEventRepository
import ke.kotlinke.android254.core.domain.organiser.models.AnnouncementDomain
import ke.kotlinke.android254.core.domain.organiser.models.EventFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.EventPlaceDomain
import ke.kotlinke.android254.core.domain.organiser.models.ManagedEventDomain
import ke.kotlinke.android254.core.domain.organiser.models.ManagedEventStatusDomain
import ke.kotlinke.android254.core.domain.organiser.models.canRemove
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.map
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.fixtures.OrganiserFixtures
import kotlin.time.Clock

class FakeManagedEventRepository(
    events: List<ManagedEventDomain> = OrganiserFixtures.managedEvents,
    private val team: List<MemberSummary> = OrganiserFixtures.team,
    private val venues: List<Venue> = OrganiserFixtures.venues,
    private val topics: List<Topic> = Fixtures.topics,
    private val conditions: FakeConditions = FakeConditions(),
    private val clock: Clock = Clock.System,
) : ManagedEventRepository {
    private val saved = events.toMutableList()
    private val createdByKey = mutableMapOf<String, EventId>()

    val current: List<ManagedEventDomain> get() = saved.toList()

    override suspend fun events(): DomainResult<List<ManagedEventDomain>> = conditions.call { DomainResult.Success(current) }

    override suspend fun event(id: EventId): DomainResult<ManagedEventDomain> = conditions.call { find(id) }

    override suspend fun create(
        form: EventFormDomain,
        requestKey: String,
    ): DomainResult<ManagedEventDomain> =
        conditions.call {
            when (val existing = createdByKey[requestKey]) {
                null -> {
                    val created = form.toEvent(EventId("event-created-${createdByKey.size + 1}"))
                    createdByKey[requestKey] = created.id
                    saved += created
                    DomainResult.Success(created)
                }

                else -> {
                    find(existing)
                }
            }
        }

    override suspend fun update(
        id: EventId,
        form: EventFormDomain,
    ): DomainResult<ManagedEventDomain> =
        change(id) { event ->
            form.toEvent(id).copy(
                goingCount = event.goingCount,
                status = event.status,
                posterUrl = event.posterUrl,
                announcedAt = event.announcedAt,
            )
        }

    override suspend fun publish(id: EventId): DomainResult<ManagedEventDomain> = change(id) { it.copy(status = ManagedEventStatusDomain.Published) }

    override suspend fun cancel(id: EventId): DomainResult<ManagedEventDomain> = change(id) { it.copy(status = ManagedEventStatusDomain.Cancelled) }

    override suspend fun remove(id: EventId): DomainResult<Boolean> =
        conditions.call {
            when (val found = find(id)) {
                is DomainResult.Failure -> {
                    found
                }

                is DomainResult.Success -> {
                    if (found.value.canRemove()) {
                        saved.remove(found.value)
                        DomainResult.Success(true)
                    } else {
                        DomainResult.Failure(DomainError.Conflict(reason = "People have RSVP'd"))
                    }
                }
            }
        }

    override suspend fun announce(id: EventId): DomainResult<AnnouncementDomain> = change(id) { it.copy(announcedAt = clock.now()) }.map { AnnouncementDomain(event = it, notifiedCount = Fixtures.members.size - 1) }

    override suspend fun setPoster(
        id: EventId,
        jpeg: ByteArray,
    ): DomainResult<ManagedEventDomain> = change(id) { it.copy(posterUrl = "https://example.com/posters/${id.value}-${jpeg.size}.jpg") }

    override suspend fun removePoster(id: EventId): DomainResult<ManagedEventDomain> = change(id) { it.copy(posterUrl = null) }

    override fun calendarFeedUrl(): DomainResult<String> = DomainResult.Success("https://example.com/calendar.ics")

    private suspend fun change(
        id: EventId,
        update: (ManagedEventDomain) -> ManagedEventDomain,
    ): DomainResult<ManagedEventDomain> =
        conditions.call {
            find(id).map { event ->
                update(event).also { saved[saved.indexOf(event)] = it }
            }
        }

    private fun find(id: EventId): DomainResult<ManagedEventDomain> =
        when (val event = saved.firstOrNull { it.id == id }) {
            null -> DomainResult.Failure(DomainError.NotFound)
            else -> DomainResult.Success(event)
        }

    private fun EventFormDomain.toEvent(id: EventId): ManagedEventDomain =
        ManagedEventDomain(
            id = id,
            chapterId = chapterId,
            title = title,
            description = description,
            startsAt = startsAt,
            endsAt = endsAt,
            doorsOpenAt = doorsOpenAt ?: startsAt,
            location = place.toLocation(wifi),
            capacity = capacity,
            goingCount = 0,
            status = ManagedEventStatusDomain.Draft,
            posterUrl = saved.firstOrNull { it.id == copiedFromEventId }?.posterUrl,
            topics = topics.filter { it.id in topicIds },
            organisers = team.filter { it.id in organiserIds },
            announcedAt = null,
        )

    private fun EventPlaceDomain.toLocation(ownWifi: WifiInfo?): EventLocation =
        when (this) {
            is EventPlaceDomain.Online -> {
                EventLocation.Online(joinUrl)
            }

            is EventPlaceDomain.SavedVenue -> {
                val venue = venues.first { it.id == venueId }
                EventLocation.InPerson(venue.copy(wifi = ownWifi ?: venue.wifi))
            }

            is EventPlaceDomain.NewVenue -> {
                EventLocation.InPerson(
                    Venue(id = VenueId("venue-$name"), name = name, address = address, directions = directions, wifi = ownWifi, mapUrl = mapUrl),
                )
            }
        }
}
