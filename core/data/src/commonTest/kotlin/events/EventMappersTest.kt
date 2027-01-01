package ke.kotlinke.android254.core.data.events

import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventSponsor
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.events.LivePoll
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.events.Speaker
import ke.kotlinke.android254.core.domain.events.Sponsor
import ke.kotlinke.android254.core.domain.events.SponsorRole
import ke.kotlinke.android254.core.domain.events.Venue
import ke.kotlinke.android254.core.domain.events.WifiInfo
import ke.kotlinke.android254.core.domain.events.models.SessionResourceDomain
import ke.kotlinke.android254.core.domain.events.models.SessionResourceKindDomain
import ke.kotlinke.android254.core.domain.events.models.SessionTakeawayDomain
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.SpeakerId
import ke.kotlinke.android254.core.domain.ids.SponsorId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.ids.VenueId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.people.TopicCategoryDomain
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.network.events.EventDto
import ke.kotlinke.android254.core.network.events.EventLocationDto
import ke.kotlinke.android254.core.network.events.EventSponsorDto
import ke.kotlinke.android254.core.network.events.LivePollDto
import ke.kotlinke.android254.core.network.events.SessionDto
import ke.kotlinke.android254.core.network.events.SessionResourceDto
import ke.kotlinke.android254.core.network.events.SessionResourceKindDto
import ke.kotlinke.android254.core.network.events.SessionTakeawayDto
import ke.kotlinke.android254.core.network.events.SpeakerDto
import ke.kotlinke.android254.core.network.events.SponsorDto
import ke.kotlinke.android254.core.network.events.VenueDto
import ke.kotlinke.android254.core.network.events.WifiInfoDto
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import ke.kotlinke.android254.core.network.people.TopicDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import ke.kotlinke.android254.core.network.events.EventStatus as EventStatusDto
import ke.kotlinke.android254.core.network.events.SessionFormat as SessionFormatDto
import ke.kotlinke.android254.core.network.events.SponsorRole as SponsorRoleDto

class EventMappersTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val eventDao = database.eventDao()
    private val sessionDao = database.sessionDao()

    private val startsAt = Instant.parse("2027-01-22T17:00:00Z")
    private val endsAt = Instant.parse("2027-01-22T19:30:00Z")
    private val doorsOpenAt = Instant.parse("2027-01-22T16:30:00Z")

    private val kasha =
        SponsorDto(
            id = "spn_kasha",
            name = "Kasha",
            logoUrl = "https://img.example.com/kasha.png",
            websiteUrl = "https://kasha.example.com",
            description = "Hosts the hub",
        )
    private val acme =
        SponsorDto(
            id = "spn_acme",
            name = "Acme",
            logoUrl = "https://img.example.com/acme.png",
            websiteUrl = null,
            description = null,
        )

    private val kashaHub =
        VenueDto(
            id = "ven_01",
            name = "Kasha Hub",
            address = "Westlands, Nairobi",
            directions = "Third floor, past the lifts",
            wifi = WifiInfoDto(network = "KashaGuest", password = "hello-kasha"),
            mapUrl = "https://maps.example.com/kasha",
        )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun inPersonEventWithWifiAndSponsorsReadsBackAsTheDomainEvent() =
        runTest {
            val dto =
                eventDto(
                    id = "evt_2701",
                    location = EventLocationDto.InPerson(kashaHub),
                    goingCount = 42,
                    sponsors =
                        listOf(
                            EventSponsorDto(sponsor = kasha, role = SponsorRoleDto.HOST),
                            EventSponsorDto(sponsor = acme, role = SponsorRoleDto.SUPPORT),
                        ),
                )

            eventDao.upsertEvent(dto.toGraph())

            val expected =
                event(
                    id = "evt_2701",
                    location =
                        EventLocation.InPerson(
                            Venue(
                                id = VenueId("ven_01"),
                                name = "Kasha Hub",
                                address = "Westlands, Nairobi",
                                directions = "Third floor, past the lifts",
                                wifi = WifiInfo(network = "KashaGuest", password = "hello-kasha"),
                                mapUrl = "https://maps.example.com/kasha",
                            ),
                        ),
                    attendees = CappedList(items = emptyList(), totalCount = 42),
                    sponsors =
                        listOf(
                            EventSponsor(sponsor = sponsorOf(kasha), role = SponsorRole.Host),
                            EventSponsor(sponsor = sponsorOf(acme), role = SponsorRole.Support),
                        ),
                )
            assertEquals(expected, eventDao.observeEvent("evt_2701").first()!!.toDomain())
        }

    @Test
    fun eventsAtTheSameVenueKeepTheirOwnWifi() =
        runTest {
            fun meetup(
                id: String,
                wifi: WifiInfoDto?,
            ) = eventDto(id = id, location = EventLocationDto.InPerson(kashaHub.copy(wifi = wifi)), goingCount = 1, sponsors = emptyList())

            suspend fun wifiOf(id: String): WifiInfo? {
                val event = eventDao.observeEvent(id).first()!!.toDomain()
                return (event.location as EventLocation.InPerson).venue.wifi
            }

            eventDao.upsertEvent(meetup("evt_1", WifiInfoDto("Guest", "today")).toGraph())
            eventDao.upsertEvent(meetup("evt_2", kashaHub.wifi).toGraph())
            eventDao.upsertEvent(meetup("evt_3", wifi = null).toGraph())

            assertEquals(WifiInfo("Guest", "today"), wifiOf("evt_1"))
            assertEquals(WifiInfo("KashaGuest", "hello-kasha"), wifiOf("evt_2"))
            assertEquals(null, wifiOf("evt_3"))
        }

    @Test
    fun onlineCancelledEventReadsBackWithItsJoinLink() =
        runTest {
            val dto =
                eventDto(
                    id = "evt_2702",
                    location = EventLocationDto.Online(joinUrl = "https://meet.example.com/evt-2702"),
                    status = EventStatusDto.CANCELLED,
                    goingCount = 0,
                )

            eventDao.upsertEvent(dto.toGraph())

            val expected =
                event(
                    id = "evt_2702",
                    location = EventLocation.Online(joinUrl = "https://meet.example.com/evt-2702"),
                    status = EventStatus.Cancelled,
                    attendees = CappedList(items = emptyList(), totalCount = 0),
                    sponsors = emptyList(),
                )
            assertEquals(expected, eventDao.observeEvent("evt_2702").first()!!.toDomain())
        }

    @Test
    fun onlineEventWithNoJoinLinkReadsBackAsOnline() =
        runTest {
            eventDao.upsertEvent(eventDto(id = "evt_2702", location = EventLocationDto.Online(), goingCount = 0, sponsors = emptyList()).toGraph())

            assertEquals(
                EventLocation.Online(joinUrl = null),
                eventDao
                    .observeEvent("evt_2702")
                    .first()!!
                    .toDomain()
                    .location,
            )
        }

    @Test
    fun topicsAndOrganisersReadBackWithTheEvent() =
        runTest {
            val dto =
                eventDto(id = "evt_2703", location = EventLocationDto.InPerson(kashaHub)).copy(
                    topics = listOf(TopicDto(id = "top_compose", name = "Compose")),
                    organisers = listOf(MemberSummaryDto("mem_1", "Njeri Mwangi", "njeri", avatarUrl = null)),
                )

            eventDao.upsertEvent(dto.toGraph())

            val event = eventDao.observeEvent("evt_2703").first()!!.toDomain()
            assertEquals(listOf(Topic(TopicId("top_compose"), "Compose")), event.topics)
            assertEquals(listOf(MemberSummary(MemberId("mem_1"), "Njeri Mwangi", "njeri", avatarUrl = null, tags = emptyList())), event.organisers)
        }

    @Test
    fun panelSessionWithTwoSpeakersAndPollReadsBackAsTheDomainSession() =
        runTest {
            // The poll's sponsor row is cached through the event's sponsors, so it must be upserted first.
            eventDao.upsertEvent(
                eventDto(
                    id = "evt_2701",
                    location = EventLocationDto.InPerson(kashaHub),
                    sponsors = listOf(EventSponsorDto(sponsor = acme, role = SponsorRoleDto.SUPPORT)),
                ).toGraph(),
            )
            val dto =
                SessionDto(
                    id = "ses_07",
                    eventId = "evt_2701",
                    title = "Shipping Kotlin to phones",
                    description = "A panel on production Kotlin",
                    format = SessionFormatDto.PANEL,
                    startsAt = startsAt,
                    endsAt = endsAt,
                    speakers =
                        listOf(
                            SpeakerDto(
                                id = "spk_ada",
                                name = "Ada Lovelace",
                                headline = "Android lead",
                                company = "Acme",
                                avatarUrl = null,
                                bio = "Builds Android apps.",
                                memberId = "mem_ada",
                            ),
                            SpeakerDto(
                                id = "spk_grace",
                                name = "Grace Hopper",
                                headline = null,
                                company = null,
                                avatarUrl = null,
                                bio = null,
                                memberId = null,
                            ),
                        ),
                    room = "Hall A",
                    poll = LivePollDto(sponsor = acme, isOpen = true),
                )

            val (session, speakers) = dto.toEntities()
            sessionDao.upsertSessions("evt_2701", listOf(session to speakers))

            val expected =
                Session(
                    id = SessionId("ses_07"),
                    eventId = EventId("evt_2701"),
                    title = "Shipping Kotlin to phones",
                    description = "A panel on production Kotlin",
                    format = SessionFormat.Panel,
                    startsAt = startsAt,
                    endsAt = endsAt,
                    speakers =
                        listOf(
                            Speaker(
                                id = SpeakerId("spk_ada"),
                                name = "Ada Lovelace",
                                headline = "Android lead",
                                company = "Acme",
                                avatarUrl = null,
                                bio = "Builds Android apps.",
                                memberId = MemberId("mem_ada"),
                            ),
                            Speaker(
                                id = SpeakerId("spk_grace"),
                                name = "Grace Hopper",
                                headline = null,
                                company = null,
                                avatarUrl = null,
                                bio = null,
                                memberId = null,
                            ),
                        ),
                    room = "Hall A",
                    poll = LivePoll(sponsor = sponsorOf(acme), isOpen = true),
                )
            assertEquals(expected, sessionDao.observeSession("ses_07").first()!!.toDomain())
        }

    @Test
    fun sessionWithTopicsTakeawaysResourcesAndSpeakerTagReadsBackInOrder() =
        runTest {
            eventDao.upsertEvent(eventDto(id = "evt_2701", location = EventLocationDto.InPerson(kashaHub)).toGraph())
            val dto =
                SessionDto(
                    id = "ses_09",
                    eventId = "evt_2701",
                    title = "Compose in practice",
                    description = "Building screens with Compose",
                    format = SessionFormatDto.TALK,
                    startsAt = startsAt,
                    endsAt = endsAt,
                    speakers =
                        listOf(
                            SpeakerDto(
                                id = "spk_wanjiru",
                                name = "Wanjiru Kamau",
                                headline = null,
                                company = null,
                                avatarUrl = null,
                                bio = null,
                                memberId = null,
                                tag = "Google Developer Expert",
                            ),
                        ),
                    room = null,
                    poll = null,
                    topics =
                        listOf(
                            TopicDto(id = "top_compose", name = "Compose", category = "STACK", description = "UI toolkit"),
                            TopicDto(id = "top_arch", name = "Architecture", category = "ARCHITECTURE"),
                        ),
                    takeaways =
                        listOf(
                            SessionTakeawayDto(title = "State hoisting", description = "Keep state out of composables"),
                            SessionTakeawayDto(title = "Previews matter"),
                        ),
                    resources =
                        listOf(
                            SessionResourceDto(kind = SessionResourceKindDto.SLIDES, url = "https://example.com/slides.pdf", detail = "PDF · 14 MB"),
                            SessionResourceDto(kind = SessionResourceKindDto.RECORDING),
                        ),
                )

            val (session, speakers) = dto.toEntities()
            sessionDao.upsertSessions("evt_2701", listOf(session to speakers))

            val actual = sessionDao.observeSession("ses_09").first()!!.toDomain()

            assertEquals(
                listOf(
                    Topic(id = TopicId("top_compose"), name = "Compose", category = TopicCategoryDomain.Stack, description = "UI toolkit"),
                    Topic(id = TopicId("top_arch"), name = "Architecture", category = TopicCategoryDomain.Architecture, description = null),
                ),
                actual.topics,
            )
            assertEquals(
                listOf(
                    SessionTakeawayDomain(title = "State hoisting", description = "Keep state out of composables"),
                    SessionTakeawayDomain(title = "Previews matter", description = null),
                ),
                actual.takeaways,
            )
            assertEquals(
                listOf(
                    SessionResourceDomain(kind = SessionResourceKindDomain.Slides, url = "https://example.com/slides.pdf", detail = "PDF · 14 MB"),
                    SessionResourceDomain(kind = SessionResourceKindDomain.Recording, url = null, detail = null),
                ),
                actual.resources,
            )
            assertEquals("Google Developer Expert", actual.speakers.single().tag)
        }

    @Test
    fun sessionWithoutNewFieldsReadsBackWithEmptyListsAndNullTag() =
        runTest {
            eventDao.upsertEvent(eventDto(id = "evt_2701", location = EventLocationDto.InPerson(kashaHub)).toGraph())
            val dto =
                SessionDto(
                    id = "ses_10",
                    eventId = "evt_2701",
                    title = "Break",
                    description = "Coffee",
                    format = SessionFormatDto.BREAK,
                    startsAt = startsAt,
                    endsAt = endsAt,
                    speakers = listOf(SpeakerDto(id = "spk_host", name = "Host", headline = null, company = null, avatarUrl = null, bio = null, memberId = null)),
                    room = null,
                    poll = null,
                )

            val (session, speakers) = dto.toEntities()
            sessionDao.upsertSessions("evt_2701", listOf(session to speakers))

            val actual = sessionDao.observeSession("ses_10").first()!!.toDomain()

            assertEquals(emptyList(), actual.topics)
            assertEquals(emptyList(), actual.takeaways)
            assertEquals(emptyList(), actual.resources)
            assertEquals(null, actual.speakers.single().tag)
        }

    private fun sponsorOf(dto: SponsorDto) = Sponsor(SponsorId(dto.id), dto.name, dto.logoUrl, dto.websiteUrl, dto.description)

    private fun eventDto(
        id: String,
        location: EventLocationDto,
        status: EventStatusDto = EventStatusDto.SCHEDULED,
        goingCount: Int = 0,
        sponsors: List<EventSponsorDto> = emptyList(),
    ) = EventDto(
        id = id,
        chapterId = "chp_nairobi",
        title = "Kotlin Night",
        description = "Talks and pizza",
        startsAt = startsAt,
        endsAt = endsAt,
        doorsOpenAt = doorsOpenAt,
        location = location,
        capacity = 80,
        goingCount = goingCount,
        sessionCount = 3,
        status = status,
        sponsors = sponsors,
        coverImageUrl = null,
    )

    private fun event(
        id: String,
        location: EventLocation,
        attendees: CappedList<MemberSummary>,
        sponsors: List<EventSponsor>,
        status: EventStatus = EventStatus.Scheduled,
    ) = Event(
        id = EventId(id),
        chapterId = ChapterId("chp_nairobi"),
        title = "Kotlin Night",
        description = "Talks and pizza",
        startsAt = startsAt,
        endsAt = endsAt,
        doorsOpenAt = doorsOpenAt,
        location = location,
        capacity = 80,
        attendees = attendees,
        sessionCount = 3,
        status = status,
        sponsors = sponsors,
        coverImageUrl = null,
    )
}
