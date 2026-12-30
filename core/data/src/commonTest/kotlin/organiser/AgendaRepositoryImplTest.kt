package ke.kotlinke.android254.core.data.organiser

import ke.kotlinke.android254.core.data.events.toGraph
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.SpeakerId
import ke.kotlinke.android254.core.domain.organiser.models.BreakFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionPlaceDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionSpeakerDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionTimesDomain
import ke.kotlinke.android254.core.domain.organiser.models.TimesFormDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.domain.rules.Phase
import ke.kotlinke.android254.core.network.events.EventDto
import ke.kotlinke.android254.core.network.events.EventLocationDto
import ke.kotlinke.android254.core.network.events.EventStatus
import ke.kotlinke.android254.core.network.events.SessionDto
import ke.kotlinke.android254.core.network.events.SessionFormat
import ke.kotlinke.android254.core.network.events.SessionStageDto
import ke.kotlinke.android254.core.network.events.SpeakerDto
import ke.kotlinke.android254.core.network.organiser.ChangeAgenda
import ke.kotlinke.android254.core.network.organiser.ChangeBreaks
import ke.kotlinke.android254.core.network.organiser.ChangeSessionTimes
import ke.kotlinke.android254.core.network.organiser.PickOnNow
import ke.kotlinke.android254.core.network.organiser.models.AgendaTimesDto
import ke.kotlinke.android254.core.network.organiser.models.BreakFormDto
import ke.kotlinke.android254.core.network.organiser.models.SessionFormDto
import ke.kotlinke.android254.core.network.organiser.models.SessionPlaceDto
import ke.kotlinke.android254.core.network.organiser.models.SessionSpeakerDto
import ke.kotlinke.android254.core.network.organiser.models.SessionTimesDto
import ke.kotlinke.android254.core.network.organiser.models.TimesFormDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import ke.kotlinke.android254.core.domain.events.SessionFormat as SessionFormatDomain

class AgendaRepositoryImplTest : RobolectricTests() {
    private val database = inMemoryDatabase()
    private val eventId = EventId("evt_1")
    private var reply: NetworkResult<List<SessionDto>> = NetworkResult.Success(listOf(session("ses_1", "Opening talk")))
    private val previewed = AgendaTimesDto(Instant.parse("2099-01-22T19:50:00Z"), listOf(SessionTimesDto("ses_1", Instant.parse("2099-01-22T17:50:00Z"), Instant.parse("2099-01-22T18:20:00Z"))))
    private val repository =
        AgendaRepositoryImpl(
            Replying { reply },
            ReplyingToBreaks { reply },
            ReplyingToPicks { reply },
            ReplyingToTimes({ reply }, previewed),
            database.eventDao(),
            database.sessionDao(),
        )
    private val form =
        SessionFormDomain(
            title = "Opening talk",
            description = "",
            format = SessionFormatDomain.Workshop,
            startsAt = Instant.parse("2099-01-22T17:30:00Z"),
            endsAt = Instant.parse("2099-01-22T18:00:00Z"),
            room = null,
            speakers = listOf(SessionSpeakerDomain.Listed(SpeakerId("spk_1")), SessionSpeakerDomain.FromMember(MemberId("mem_1")), SessionSpeakerDomain.Named("Jane Doe")),
        )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun aChangeShowsOnTheMeetupsPage() =
        runTest {
            database.eventDao().upsertEvent(event().toGraph())

            val saved = repository.add(eventId, form, "key-1")

            assertEquals(listOf("Opening talk"), saved.titles())
            assertEquals(
                listOf("Jane Doe", "Amina Yusuf"),
                saved
                    .getOrNull()
                    ?.single()
                    ?.speakers
                    ?.map { it.name },
            )
            assertEquals(listOf("Opening talk"), cachedTitles())
        }

    @Test
    fun aBreakMovesTheTimesOnTheMeetupsPage() =
        runTest {
            database.eventDao().upsertEvent(event().toGraph())
            repository.agenda(eventId)
            reply = NetworkResult.Success(listOf(session("ses_1", "Opening talk"), session("ses_2", "Tea break")))

            repository.addBreak(eventId, BreakFormDomain("Tea break", minutes = 15), SessionId("ses_1"), "key-1")

            assertEquals(listOf("Opening talk", "Tea break"), cachedTitles())
        }

    @Test
    fun whatIsPickedAsOnNowReachesTheMeetupsPage() =
        runTest {
            database.eventDao().upsertEvent(event().toGraph())
            reply = NetworkResult.Success(listOf(session("ses_1", "Opening talk").copy(stage = SessionStageDto.LIVE)))

            val picked = repository.start(eventId, SessionId("ses_1"), moveTimes = true)

            assertEquals(Phase.Live, picked.getOrNull()?.single()?.pickedPhase)
            assertEquals(
                "Live",
                database
                    .sessionDao()
                    .observeSessions(eventId.value)
                    .first()
                    .single()
                    .session.pickedPhase,
            )
        }

    @Test
    fun aPreviewOfNewTimesLeavesTheMeetupsPageAlone() =
        runTest {
            database.eventDao().upsertEvent(event().toGraph())
            repository.agenda(eventId)
            val planned = Instant.parse("2099-01-22T17:30:00Z")
            val times = TimesFormDomain(planned + 20.minutes, planned + 50.minutes, previousStartsAt = planned, previousEndsAt = planned + 30.minutes, moveLater = true)

            val preview = repository.previewTimes(eventId, SessionId("ses_1"), times).getOrNull()

            assertEquals(listOf(SessionTimesDomain(SessionId("ses_1"), planned + 20.minutes, planned + 50.minutes)), preview?.sessions)
            assertEquals(
                listOf(planned),
                database
                    .sessionDao()
                    .observeSessions(eventId.value)
                    .first()
                    .map { it.session.startsAt },
            )
        }

    @Test
    fun aRemovedSessionLeavesTheMeetupsPage() =
        runTest {
            database.eventDao().upsertEvent(event().toGraph())
            repository.agenda(eventId)
            reply = NetworkResult.Success(emptyList())

            repository.remove(eventId, SessionId("ses_1"))

            assertEquals(emptyList(), cachedTitles())
        }

    @Test
    fun aDraftsAgendaIsReturnedWithoutBeingCached() =
        runTest {
            assertEquals(listOf("Opening talk"), repository.agenda(eventId).titles())
            assertEquals(emptyList(), cachedTitles())
        }

    @Test
    fun aFailedChangeLeavesTheMeetupsPageAlone() =
        runTest {
            database.eventDao().upsertEvent(event().toGraph())
            repository.agenda(eventId)
            reply = NetworkResult.Failure(NetworkError.Unreachable)

            assertEquals(DomainResult.Failure(DomainError.Network), repository.remove(eventId, SessionId("ses_1")))
            assertEquals(listOf("Opening talk"), cachedTitles())
        }

    @Test
    fun eachKindOfSpeakerIsSentItsOwnWay() {
        val sent = form.toDto()

        assertEquals(listOf(SessionSpeakerDto(speakerId = "spk_1"), SessionSpeakerDto(memberId = "mem_1"), SessionSpeakerDto(name = "Jane Doe")), sent.speakers)
        assertEquals(SessionFormat.WORKSHOP, sent.format)
    }

    @Test
    fun aPlaceNamesTheSessionBesideIt() {
        assertEquals(SessionPlaceDto(before = "ses_2"), SessionPlaceDomain.Before(SessionId("ses_2")).toDto())
        assertEquals(SessionPlaceDto(after = "ses_2"), SessionPlaceDomain.After(SessionId("ses_2")).toDto())
    }

    private fun DomainResult<List<Session>>.titles(): List<String>? = getOrNull()?.map { it.title }

    private suspend fun cachedTitles(): List<String> =
        database
            .sessionDao()
            .observeSessions(eventId.value)
            .first()
            .map { it.session.title }

    private fun event() =
        EventDto(
            id = eventId.value,
            chapterId = "nairobi",
            title = "Kotlin Night",
            description = "Talks and pizza",
            startsAt = Instant.parse("2099-01-22T17:00:00Z"),
            endsAt = Instant.parse("2099-01-22T19:30:00Z"),
            doorsOpenAt = Instant.parse("2099-01-22T16:30:00Z"),
            location = EventLocationDto.Online(joinUrl = "https://meet.example.com/1"),
            capacity = null,
            goingCount = 0,
            sessionCount = 0,
            status = EventStatus.SCHEDULED,
            sponsors = emptyList(),
            coverImageUrl = null,
        )

    private fun session(
        id: String,
        title: String,
    ) = SessionDto(
        id = id,
        eventId = eventId.value,
        title = title,
        description = "",
        format = SessionFormat.TALK,
        startsAt = Instant.parse("2099-01-22T17:30:00Z"),
        endsAt = Instant.parse("2099-01-22T18:00:00Z"),
        speakers = listOf(speaker("spk_2", "Jane Doe"), speaker("spk_1", "Amina Yusuf")),
        room = null,
        poll = null,
    )

    private fun speaker(
        id: String,
        name: String,
    ) = SpeakerDto(id = id, name = name, headline = null, company = null, avatarUrl = null, bio = null, memberId = null)

    private class ReplyingToPicks(
        private val reply: () -> NetworkResult<List<SessionDto>>,
    ) : PickOnNow {
        override suspend fun start(
            eventId: String,
            sessionId: String,
            moveTimes: Boolean,
        ) = reply()

        override suspend fun preview(
            eventId: String,
            sessionId: String,
            moveTimes: Boolean,
        ) = NetworkResult.Failure(NetworkError.Unreachable)

        override suspend fun followPlannedTimes(eventId: String) = reply()

        override suspend fun answerAlert(
            eventId: String,
            alertId: String,
            addMinutes: Int?,
        ) = reply()
    }

    private class ReplyingToTimes(
        private val reply: () -> NetworkResult<List<SessionDto>>,
        private val preview: AgendaTimesDto,
    ) : ChangeSessionTimes {
        override suspend fun save(
            eventId: String,
            sessionId: String,
            body: TimesFormDto,
        ) = reply()

        override suspend fun preview(
            eventId: String,
            sessionId: String,
            body: TimesFormDto,
        ) = NetworkResult.Success(preview)
    }

    private class ReplyingToBreaks(
        private val reply: () -> NetworkResult<List<SessionDto>>,
    ) : ChangeBreaks {
        override suspend fun add(
            eventId: String,
            body: BreakFormDto,
            idempotencyKey: String,
        ) = reply()

        override suspend fun update(
            eventId: String,
            breakId: String,
            body: BreakFormDto,
        ) = reply()

        override suspend fun remove(
            eventId: String,
            breakId: String,
        ) = reply()
    }

    private class Replying(
        private val reply: () -> NetworkResult<List<SessionDto>>,
    ) : ChangeAgenda {
        override suspend fun all(eventId: String) = reply()

        override suspend fun add(
            eventId: String,
            body: SessionFormDto,
            idempotencyKey: String,
        ) = reply()

        override suspend fun update(
            eventId: String,
            sessionId: String,
            body: SessionFormDto,
        ) = reply()

        override suspend fun remove(
            eventId: String,
            sessionId: String,
        ) = reply()

        override suspend fun place(
            eventId: String,
            sessionId: String,
            body: SessionPlaceDto,
        ) = reply()
    }
}
