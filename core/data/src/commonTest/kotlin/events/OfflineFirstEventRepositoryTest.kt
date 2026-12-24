package ke.kotlinke.android254.core.data.events

import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.FakeEventsApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.awaitUntil
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.data.support.quietPeriod
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.preferences.createAppPreferences
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.events.EventDto
import ke.kotlinke.android254.core.network.events.EventLocationDto
import ke.kotlinke.android254.core.network.events.EventSponsorDto
import ke.kotlinke.android254.core.network.events.LivePollDto
import ke.kotlinke.android254.core.network.events.SessionDto
import ke.kotlinke.android254.core.network.events.SessionFormat
import ke.kotlinke.android254.core.network.events.SessionResourceDto
import ke.kotlinke.android254.core.network.events.SessionResourceKindDto
import ke.kotlinke.android254.core.network.events.SessionTakeawayDto
import ke.kotlinke.android254.core.network.events.SpeakerDto
import ke.kotlinke.android254.core.network.events.SponsorDto
import ke.kotlinke.android254.core.network.people.TopicDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import okio.FileSystem
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import ke.kotlinke.android254.core.network.events.EventStatus as NetworkEventStatus
import ke.kotlinke.android254.core.network.events.SponsorRole as SponsorRoleDto

class OfflineFirstEventRepositoryTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val eventDao = database.eventDao()
    private val sessionDao = database.sessionDao()
    private val api = FakeEventsApi()
    private val preferencesPath = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "offline-first-events-${Random.nextLong()}.preferences_pb"
    private val repository =
        OfflineFirstEventRepository(api, eventDao, sessionDao, DirectTransactionRunner, createAppPreferences(preferencesPath))

    @AfterTest
    fun tearDown() {
        database.close()
        FileSystem.SYSTEM.delete(preferencesPath, mustExist = false)
    }

    @Test
    fun observeEventsByDatesEmitsEventsFromTheFirstMinuteOfFromToTheLastMinuteOfTo() =
        runTest {
            val events =
                listOf(
                    eventDto("before", startsAt = Instant.parse("2027-01-19T20:59:00Z")),
                    eventDto("at-from", startsAt = Instant.parse("2027-01-19T21:00:00Z")),
                    eventDto("at-to", startsAt = Instant.parse("2027-01-21T20:59:00Z")),
                    eventDto("after", startsAt = Instant.parse("2027-01-21T21:00:00Z")),
                    eventDto("other-chapter", chapterId = "chp_mombasa", startsAt = Instant.parse("2027-01-20T09:00:00Z")),
                )
            eventDao.upsertEvents(events.map { it.toGraph() })
            val syncedAt = Instant.parse("2027-01-01T00:00:00Z")
            eventDao.replaceChapterList("chp_nairobi", listOf("before", "at-from", "at-to", "after"), null, syncedAt)
            eventDao.replaceChapterList("chp_mombasa", listOf("other-chapter"), null, syncedAt)

            val result =
                repository
                    .observeEvents(ChapterId("chp_nairobi"), LocalDate(2027, 1, 20), LocalDate(2027, 1, 21))
                    .first()

            assertEquals(listOf("at-from", "at-to"), result.map { it.id.value })
        }

    @Test
    fun cachedEventIsEmittedBeforeTheFreshOne() =
        runTest {
            eventDao.upsertEvent(eventDto("evt_1", title = "Cached").toGraph())
            val gate = CompletableDeferred<Unit>()
            api.event.enqueue(NetworkResult.Success(eventDto("evt_1", title = "Fresh")), gate)

            val seen = collect(repository.observeEvent(EventId("evt_1")))
            awaitUntil(describe = { describeEvents(seen) }) { eventLabels(seen) == listOf("Success(Cached)") }
            assertEquals(listOf("Success(Cached)"), eventLabels(seen))

            gate.complete(Unit)
            awaitUntil(describe = { describeEvents(seen) }) { eventLabels(seen) == listOf("Success(Cached)", "Success(Fresh)") }
            assertEquals(listOf("Success(Cached)", "Success(Fresh)"), eventLabels(seen))
        }

    @Test
    fun unreachableWithCacheEmitsOnlyTheCachedEvent() =
        runTest {
            eventDao.upsertEvent(eventDto("evt_1", title = "Cached").toGraph())
            api.event.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val seen = collect(repository.observeEvent(EventId("evt_1")))
            awaitUntil(describe = { describeEvents(seen) }) { eventLabels(seen) == listOf("Success(Cached)") }
            quietPeriod()
            assertEquals(listOf("Success(Cached)"), eventLabels(seen))
        }

    @Test
    fun unreachableWithoutCacheEmitsNetworkFailure() =
        runTest {
            api.event.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val seen = collect(repository.observeEvent(EventId("evt_1")))
            awaitUntil(describe = { describeEvents(seen) }) { eventLabels(seen) == listOf("Failure(Network)") }
            assertEquals(listOf("Failure(Network)"), eventLabels(seen))
        }

    @Test
    fun notFoundWithCacheDeletesTheEventAndEmitsNotFound() =
        runTest {
            eventDao.upsertEvent(eventDto("evt_1", title = "Cached").toGraph())
            api.event.enqueue(NetworkResult.Failure(NetworkError.NotFound))

            val seen = collect(repository.observeEvent(EventId("evt_1")))
            awaitUntil(describe = { describeEvents(seen) }) { eventLabels(seen) == listOf("Success(Cached)", "Failure(NotFound)") }
            assertEquals(listOf("Success(Cached)", "Failure(NotFound)"), eventLabels(seen))
            assertNull(eventDao.observeEvent("evt_1").first())
        }

    @Test
    fun coldSessionReadStoresTheEventThenTheSessionsWithThePollSponsorResolved() =
        runTest {
            api.event.enqueue(NetworkResult.Success(eventDto("evt_1", sponsors = listOf(acmeSponsor))))
            api.sessions.enqueue(
                NetworkResult.Success(ItemsDto(listOf(sessionDto("ses_1", poll = LivePollDto(sponsor = acme, isOpen = true))))),
            )

            val seen = collect(repository.observeSessions(EventId("evt_1")))
            awaitUntil(describe = { describeSessionIds(seen) }) { seen.map { list -> list.map { it.id.value } } == listOf(listOf("ses_1")) }

            assertEquals(listOf(listOf("ses_1")), seen.map { list -> list.map { it.id.value } })
            assertEquals(0, api.event.remaining)
            assertEquals(0, api.sessions.remaining)
            assertNotNull(eventDao.observeEvent("evt_1").first())
            val poll = seen.single().single().poll
            assertEquals("Acme", poll?.sponsor?.name)
            assertEquals(true, poll?.isOpen)
        }

    @Test
    fun cachedEventCausesNoEventFetch() =
        runTest {
            eventDao.upsertEvent(eventDto("evt_1", title = "Cached").toGraph())
            api.event.enqueue(NetworkResult.Success(eventDto("evt_1")))
            api.sessions.enqueue(NetworkResult.Success(ItemsDto(listOf(sessionDto("ses_1")))))

            val seen = collect(repository.observeSessions(EventId("evt_1")))
            awaitUntil(describe = { describeSessionIds(seen) }) { seen.map { list -> list.map { it.id.value } } == listOf(listOf("ses_1")) }

            assertEquals(listOf(listOf("ses_1")), seen.map { list -> list.map { it.id.value } })
            assertEquals(1, api.event.remaining)
        }

    @Test
    fun failedEventFetchStoresNothingAndEmitsEmptySessions() =
        runTest {
            api.event.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            api.sessions.enqueue(NetworkResult.Success(ItemsDto(listOf(sessionDto("ses_1")))))

            val seen = collect(repository.observeSessions(EventId("evt_1")))
            awaitUntil(describe = { describeSessionIds(seen) }) { seen.map { list -> list.map { it.id.value } } == listOf(emptyList<String>()) }

            assertEquals(listOf(emptyList<String>()), seen.map { list -> list.map { it.id.value } })
            assertNull(eventDao.observeEvent("evt_1").first())
            assertEquals(emptyList(), sessionDao.observeSessions("evt_1").first())
            assertEquals(1, api.sessions.remaining)
        }

    @Test
    fun unreachableSessionsWithNoCacheEmitEmptyList() =
        runTest {
            eventDao.upsertEvent(eventDto("evt_1").toGraph())
            api.sessions.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val seen = collect(repository.observeSessions(EventId("evt_1")))
            awaitUntil(describe = { describeSessionIds(seen) }) { seen.map { list -> list.map { it.id.value } } == listOf(emptyList<String>()) }

            assertEquals(listOf(emptyList<String>()), seen.map { list -> list.map { it.id.value } })
        }

    @Test
    fun cachedSessionsAreEmittedBeforeTheFreshOnes() =
        runTest {
            eventDao.upsertEvent(eventDto("evt_1").toGraph())
            sessionDao.upsertSessions("evt_1", listOf(sessionDto("ses_1", title = "Cached").toEntities()))
            val gate = CompletableDeferred<Unit>()
            api.sessions.enqueue(
                NetworkResult.Success(ItemsDto(listOf(sessionDto("ses_1", title = "Fresh"), sessionDto("ses_2")))),
                gate,
            )

            val seen = collect(repository.observeSessions(EventId("evt_1")))
            awaitUntil(describe = { describeSessionIds(seen) }) { seen.map { list -> list.map { it.id.value } } == listOf(listOf("ses_1")) }
            assertEquals(listOf(listOf("ses_1")), seen.map { list -> list.map { it.id.value } })
            assertEquals(listOf("Cached"), seen.single().map { it.title })

            gate.complete(Unit)
            awaitUntil(describe = { describeSessionIds(seen) }) { seen.map { list -> list.map { it.id.value } } == listOf(listOf("ses_1"), listOf("ses_1", "ses_2")) }
            assertEquals(
                listOf(listOf("ses_1"), listOf("ses_1", "ses_2")),
                seen.map { list -> list.map { it.id.value } },
            )
            assertEquals("Fresh", seen.last().first().title)
        }

    @Test
    fun failedSessionsFetchKeepsTheCachedList() =
        runTest {
            eventDao.upsertEvent(eventDto("evt_1").toGraph())
            sessionDao.upsertSessions("evt_1", listOf(sessionDto("ses_1").toEntities()))
            api.sessions.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val seen = collect(repository.observeSessions(EventId("evt_1")))
            awaitUntil(describe = { describeSessionIds(seen) }) { seen.map { list -> list.map { it.id.value } } == listOf(listOf("ses_1")) }
            quietPeriod()

            assertEquals(listOf(listOf("ses_1")), seen.map { list -> list.map { it.id.value } })
        }

    @Test
    fun coldSessionReadCachesTheEventAndTheSession() =
        runTest {
            api.session.enqueue(NetworkResult.Success(sessionDto("ses_1", eventId = "evt_1", title = "Fresh")))
            api.event.enqueue(NetworkResult.Success(eventDto("evt_1")))

            val seen = collect(repository.observeSession(SessionId("ses_1")))
            awaitUntil(describe = { describeSessions(seen) }) { sessionLabels(seen) == listOf("Success(Fresh)") }

            assertEquals(listOf("Success(Fresh)"), sessionLabels(seen))
            assertEquals(0, api.event.remaining)
            assertNotNull(eventDao.observeEvent("evt_1").first())
        }

    @Test
    fun cachedSessionIsEmittedBeforeTheFreshOne() =
        runTest {
            eventDao.upsertEvent(eventDto("evt_1").toGraph())
            val (cached, speakers) = sessionDto("ses_1", title = "Cached").toEntities()
            sessionDao.upsertSession(cached, speakers)
            val gate = CompletableDeferred<Unit>()
            api.session.enqueue(NetworkResult.Success(sessionDto("ses_1", title = "Fresh")), gate)

            val seen = collect(repository.observeSession(SessionId("ses_1")))
            awaitUntil(describe = { describeSessions(seen) }) { sessionLabels(seen) == listOf("Success(Cached)") }
            assertEquals(listOf("Success(Cached)"), sessionLabels(seen))

            gate.complete(Unit)
            awaitUntil(describe = { describeSessions(seen) }) { sessionLabels(seen) == listOf("Success(Cached)", "Success(Fresh)") }
            assertEquals(listOf("Success(Cached)", "Success(Fresh)"), sessionLabels(seen))
        }

    @Test
    fun sessionNotFoundWithCacheRemovesOnlyThatSession() =
        runTest {
            eventDao.upsertEvent(eventDto("evt_1").toGraph())
            sessionDao.upsertSessions(
                "evt_1",
                listOf(sessionDto("ses_1", title = "Cached").toEntities(), sessionDto("ses_2").toEntities()),
            )
            api.session.enqueue(NetworkResult.Failure(NetworkError.NotFound))

            val seen = collect(repository.observeSession(SessionId("ses_1")))
            awaitUntil(describe = { describeSessions(seen) }) { sessionLabels(seen) == listOf("Success(Cached)", "Failure(NotFound)") }

            assertEquals(listOf("Success(Cached)", "Failure(NotFound)"), sessionLabels(seen))
            assertNull(sessionDao.observeSession("ses_1").first())
            assertEquals(listOf("ses_2"), sessionDao.observeSessions("evt_1").first().map { it.session.id })
        }

    @Test
    fun unreachableSessionWithCacheEmitsOnlyTheCachedSession() =
        runTest {
            eventDao.upsertEvent(eventDto("evt_1").toGraph())
            sessionDao.upsertSessions("evt_1", listOf(sessionDto("ses_1", title = "Cached").toEntities()))
            api.session.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val seen = collect(repository.observeSession(SessionId("ses_1")))
            awaitUntil(describe = { describeSessions(seen) }) { sessionLabels(seen) == listOf("Success(Cached)") }
            quietPeriod()

            assertEquals(listOf("Success(Cached)"), sessionLabels(seen))
        }

    @Test
    fun cachedSessionKeepsItsTopicsTakeawaysAndResourcesWhenTheApiFails() =
        runTest {
            eventDao.upsertEvent(eventDto("evt_1").toGraph())
            val content =
                sessionDto("ses_1", title = "Talk").copy(
                    topics = listOf(TopicDto(id = "top_compose", name = "Compose", category = "STACK")),
                    takeaways = listOf(SessionTakeawayDto(title = "Hoist state")),
                    resources = listOf(SessionResourceDto(kind = SessionResourceKindDto.SLIDES, url = "https://example.com/slides.pdf", detail = "PDF · 14 MB")),
                )
            api.session.enqueue(NetworkResult.Success(content))
            val fresh = collect(repository.observeSession(SessionId("ses_1")))
            awaitUntil(describe = { describeSessions(fresh) }) { sessionLabels(fresh) == listOf("Success(Talk)") }

            api.session.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            val offline = collect(repository.observeSession(SessionId("ses_1")))
            awaitUntil(describe = { describeSessions(offline) }) { sessionLabels(offline).isNotEmpty() }
            quietPeriod()

            assertEquals(listOf("Success(Talk)"), sessionLabels(offline))
            val cached = assertIs<DomainResult.Success<Session>>(offline.single()).value
            assertEquals(listOf("Compose"), cached.topics.map { it.name })
            assertEquals(listOf("Hoist state"), cached.takeaways.map { it.title })
            assertEquals(listOf("https://example.com/slides.pdf"), cached.resources.map { it.url })
        }

    @Test
    fun unreachableSessionWithoutCacheEmitsNetworkFailure() =
        runTest {
            api.session.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val seen = collect(repository.observeSession(SessionId("ses_1")))
            awaitUntil(describe = { describeSessions(seen) }) { sessionLabels(seen) == listOf("Failure(Network)") }

            assertEquals(listOf("Failure(Network)"), sessionLabels(seen))
        }

    @Test
    fun failedParentEventFetchStoresNothingAndEmitsTheFailure() =
        runTest {
            api.session.enqueue(NetworkResult.Success(sessionDto("ses_1", eventId = "evt_1")))
            api.event.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val seen = collect(repository.observeSession(SessionId("ses_1")))
            awaitUntil(describe = { describeSessions(seen) }) { sessionLabels(seen) == listOf("Failure(Network)") }

            assertEquals(listOf("Failure(Network)"), sessionLabels(seen))
            assertNull(sessionDao.observeSession("ses_1").first())
            assertNull(eventDao.observeEvent("evt_1").first())
        }

    @Test
    fun refreshStoresThePageAndEachEventsSessions() =
        runTest {
            api.chapterEvents.enqueue(
                NetworkResult.Success(PageDto(items = listOf(eventDto("evt_1"), eventDto("evt_2")), nextCursor = null)),
            )
            api.sessions.enqueue(NetworkResult.Success(ItemsDto(listOf(sessionDto("ses_1", eventId = "evt_1")))))
            api.sessions.enqueue(NetworkResult.Success(ItemsDto(listOf(sessionDto("ses_2", eventId = "evt_2")))))

            val result = repository.refresh(ChapterId("chp_nairobi"))

            assertIs<DomainResult.Success<Unit>>(result)
            assertNotNull(eventDao.observeEvent("evt_1").first())
            assertNotNull(eventDao.observeEvent("evt_2").first())
            assertEquals(listOf("ses_1"), sessionDao.observeSessions("evt_1").first().map { it.session.id })
            assertEquals(listOf("ses_2"), sessionDao.observeSessions("evt_2").first().map { it.session.id })
        }

    @Test
    fun refreshStoresEveryPageAsTheChapterListInStartsAtOrder() =
        runTest {
            val events = (1..45).map { eventDto("evt_${it.toString().padStart(2, '0')}", startsAt = Instant.parse("2027-01-22T17:00:00Z") + it.minutes) }
            val pages = events.chunked(20)
            pages.forEachIndexed { index, chunk ->
                val nextCursor = "c${index + 1}".takeIf { index < pages.lastIndex }
                api.chapterEvents.enqueue(NetworkResult.Success(PageDto(items = chunk, nextCursor = nextCursor)))
            }
            repeat(events.size) { api.sessions.enqueue(NetworkResult.Success(ItemsDto(emptyList()))) }

            val result = repository.refresh(ChapterId("chp_nairobi"))

            assertIs<DomainResult.Success<Unit>>(result)
            assertEquals(events.map { it.id }, eventDao.chapterEventIds("chp_nairobi"))
        }

    @Test
    fun refreshWithAFailedPageKeepsThePreviousChapterList() =
        runTest {
            cacheChapterList(listOf(eventDto("evt_old")))
            api.chapterEvents.enqueue(NetworkResult.Success(PageDto(items = listOf(eventDto("evt_1")), nextCursor = "c1")))
            api.chapterEvents.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.refresh(ChapterId("chp_nairobi"))

            assertEquals(DomainError.Network, assertIs<DomainResult.Failure>(result).error)
            assertEquals(listOf("evt_old"), eventDao.chapterEventIds("chp_nairobi"))
        }

    @Test
    fun refreshWhenUnreachableReturnsNetworkAndLeavesTheCache() =
        runTest {
            cacheChapterList(listOf(eventDto("evt_1", "Cached")))
            api.chapterEvents.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.refresh(ChapterId("chp_nairobi"))

            assertEquals(DomainError.Network, assertIs<DomainResult.Failure>(result).error)
            assertEquals(
                "Cached",
                eventDao
                    .observeEvent("evt_1")
                    .first()
                    ?.event
                    ?.title,
            )
        }

    @Test
    fun refreshEventStoresTheFreshEventAndItsSessions() =
        runTest {
            eventDao.upsertEvent(eventDto("evt_1", "Old title").toGraph())
            api.event.enqueue(NetworkResult.Success(eventDto("evt_1", "New title")))
            api.sessions.enqueue(NetworkResult.Success(ItemsDto(listOf(sessionDto("ses_1", eventId = "evt_1")))))

            val result = repository.refreshEvent(EventId("evt_1"))

            assertEquals(DomainResult.Success(true), result)
            assertEquals(
                "New title",
                eventDao
                    .observeEvent("evt_1")
                    .first()
                    ?.event
                    ?.title,
            )
            assertEquals(listOf("ses_1"), sessionDao.observeSessions("evt_1").first().map { it.session.id })
        }

    @Test
    fun refreshEventWhenTheEventIsGoneDeletesItAndReturnsNotFound() =
        runTest {
            eventDao.upsertEvent(eventDto("evt_1").toGraph())
            api.event.enqueue(NetworkResult.Failure(NetworkError.NotFound))

            val result = repository.refreshEvent(EventId("evt_1"))

            assertEquals(DomainResult.Failure(DomainError.NotFound), result)
            assertNull(eventDao.observeEvent("evt_1").first())
        }

    @Test
    fun refreshEventWhenSessionsFailStoresTheFreshEventAndKeepsTheCachedSessions() =
        runTest {
            eventDao.upsertEvent(eventDto("evt_1", "Old title").toGraph())
            sessionDao.upsertSessions("evt_1", listOf(sessionDto("ses_1", title = "Cached").toEntities()))
            api.event.enqueue(NetworkResult.Success(eventDto("evt_1", "New title")))
            api.sessions.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.refreshEvent(EventId("evt_1"))

            assertEquals(DomainResult.Failure(DomainError.Network), result)
            assertEquals(
                "New title",
                eventDao
                    .observeEvent("evt_1")
                    .first()
                    ?.event
                    ?.title,
            )
            assertEquals(
                listOf("Cached"),
                sessionDao.observeSessions("evt_1").first().map { it.session.title },
            )
        }

    @Test
    fun refreshEventWhenUnreachableReturnsNetworkAndLeavesTheCache() =
        runTest {
            eventDao.upsertEvent(eventDto("evt_1", "Cached").toGraph())
            api.event.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.refreshEvent(EventId("evt_1"))

            assertEquals(DomainResult.Failure(DomainError.Network), result)
            assertEquals(
                "Cached",
                eventDao
                    .observeEvent("evt_1")
                    .first()
                    ?.event
                    ?.title,
            )
        }

    @Test
    fun nextEventIsTheEarliestScheduledOneThatHasNotEnded() =
        runTest {
            api.chapterEvents.enqueue(
                NetworkResult.Success(
                    PageDto(
                        items =
                            listOf(
                                eventDto("evt_past", "Past", startsAt = Instant.parse("2020-01-01T17:00:00Z")),
                                eventDto("evt_later", "Later", startsAt = Instant.parse("2027-03-01T17:00:00Z")),
                                eventDto("evt_cancelled", "Cancelled", status = NetworkEventStatus.CANCELLED),
                                eventDto("evt_next", "Next", startsAt = Instant.parse("2027-02-01T17:00:00Z")),
                            ),
                        nextCursor = null,
                    ),
                ),
            )
            repeat(4) { api.sessions.enqueue(NetworkResult.Success(ItemsDto(emptyList()))) }

            val seen = collect(repository.observeNextEvent(ChapterId("chp_nairobi")))

            awaitUntil(describe = { describeWait(nextLabels(seen)) }) { nextLabels(seen) == listOf("Success(Next)") }
            assertEquals(listOf("Success(Next)"), nextLabels(seen))
        }

    @Test
    fun cachedNextEventIsEmittedBeforeTheRefreshedOne() =
        runTest {
            cacheChapterList(listOf(eventDto("evt_1", "Cached")))
            val gate = CompletableDeferred<Unit>()
            api.chapterEvents.enqueue(NetworkResult.Success(PageDto(items = listOf(eventDto("evt_1", "Fresh")), nextCursor = null)), gate)
            api.sessions.enqueue(NetworkResult.Success(ItemsDto(emptyList())))

            val seen = collect(repository.observeNextEvent(ChapterId("chp_nairobi")))
            awaitUntil(describe = { describeWait(nextLabels(seen)) }) { nextLabels(seen) == listOf("Success(Cached)") }

            gate.complete(Unit)
            awaitUntil(describe = { describeWait(nextLabels(seen)) }) { nextLabels(seen) == listOf("Success(Cached)", "Success(Fresh)") }
            assertEquals(listOf("Success(Cached)", "Success(Fresh)"), nextLabels(seen))
        }

    @Test
    fun nextEventIsNullWhenTheChapterHasNoUpcomingEvent() =
        runTest {
            api.chapterEvents.enqueue(NetworkResult.Success(PageDto(items = emptyList(), nextCursor = null)))

            val seen = collect(repository.observeNextEvent(ChapterId("chp_nairobi")))

            awaitUntil(describe = { describeWait(nextLabels(seen)) }) { nextLabels(seen) == listOf("Success(null)") }
            assertEquals(listOf("Success(null)"), nextLabels(seen))
        }

    @Test
    fun nextEventFailsWhenUnreachableWithNothingCached() =
        runTest {
            api.chapterEvents.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val seen = collect(repository.observeNextEvent(ChapterId("chp_nairobi")))

            awaitUntil(describe = { describeWait(nextLabels(seen)) }) { nextLabels(seen) == listOf("Failure(Network)") }
            assertEquals(listOf("Failure(Network)"), nextLabels(seen))
        }

    @Test
    fun nextEventKeepsTheCacheWhenUnreachable() =
        runTest {
            cacheChapterList(listOf(eventDto("evt_1", "Cached")))
            api.chapterEvents.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val seen = collect(repository.observeNextEvent(ChapterId("chp_nairobi")))

            awaitUntil(describe = { describeWait(nextLabels(seen)) }) { api.chapterEvents.received == 1 && nextLabels(seen).isNotEmpty() }
            quietPeriod()
            assertEquals(listOf("Success(Cached)"), nextLabels(seen))
        }

    private fun nextLabels(results: List<DomainResult<Event?>>): List<String> =
        results.map {
            when (it) {
                is DomainResult.Success -> "Success(${it.value?.title})"
                is DomainResult.Failure -> "Failure(${it.error})"
            }
        }

    /** Stores [events] as the cached list of the chapter the tests use. */
    private suspend fun cacheChapterList(events: List<EventDto>) {
        eventDao.upsertEvents(events.map { it.toGraph() })
        eventDao.replaceChapterList("chp_nairobi", events.map { it.id }, nextCursor = null, syncedAt = Instant.parse("2027-01-01T00:00:00Z"))
    }

    private fun eventDto(
        id: String,
        title: String = "Kotlin Night",
        chapterId: String = "chp_nairobi",
        sponsors: List<EventSponsorDto> = emptyList(),
        startsAt: Instant = Instant.parse("2027-01-22T17:00:00Z"),
        status: NetworkEventStatus = NetworkEventStatus.SCHEDULED,
    ) = EventDto(
        id = id,
        chapterId = chapterId,
        title = title,
        description = "Talks and pizza",
        startsAt = startsAt,
        endsAt = startsAt + 150.minutes,
        doorsOpenAt = startsAt - 30.minutes,
        location = EventLocationDto.Online(joinUrl = "https://meet.example.com/$id"),
        capacity = null,
        goingCount = 0,
        sessionCount = 0,
        status = status,
        sponsors = sponsors,
        coverImageUrl = null,
    )

    private fun sessionDto(
        id: String,
        eventId: String = "evt_1",
        title: String = "Session $id",
        poll: LivePollDto? = null,
    ) = SessionDto(
        id = id,
        eventId = eventId,
        title = title,
        description = "About $id",
        format = SessionFormat.TALK,
        startsAt = Instant.parse("2027-01-22T17:30:00Z"),
        endsAt = Instant.parse("2027-01-22T18:00:00Z"),
        speakers =
            listOf(
                SpeakerDto(
                    id = "spk_ada",
                    name = "Ada Lovelace",
                    headline = null,
                    company = null,
                    avatarUrl = null,
                    bio = null,
                    memberId = null,
                ),
            ),
        room = "Hall A",
        poll = poll,
    )

    private val acme =
        SponsorDto(
            id = "spn_acme",
            name = "Acme",
            logoUrl = "https://img.example.com/acme.png",
            websiteUrl = null,
            description = null,
        )

    private val acmeSponsor = EventSponsorDto(sponsor = acme, role = SponsorRoleDto.HOST)

    /** Collects [flow] on the test scope into the returned list, which stays open until the test ends. */
    private fun <T> TestScope.collect(flow: Flow<T>): MutableList<T> {
        val seen = mutableListOf<T>()
        backgroundScope.launch { flow.collect { seen += it } }
        return seen
    }

    /** The wait's last observed state: the emissions so far, in order, and what the fake API has received. */
    private fun describeWait(emissions: List<Any>): String = "emissions in order: $emissions\n${api.describeReceived()}"

    private fun describeSessionIds(seen: List<List<Session>>): String = describeWait(seen.map { list -> list.map { it.id.value } })

    private fun describeEvents(seen: List<DomainResult<Event>>): String = describeWait(eventLabels(seen))

    private fun describeSessions(seen: List<DomainResult<Session>>): String = describeWait(sessionLabels(seen))

    private fun eventLabels(results: List<DomainResult<Event>>): List<String> =
        results.map {
            when (it) {
                is DomainResult.Success -> "Success(${it.value.title})"
                is DomainResult.Failure -> "Failure(${it.error})"
            }
        }

    private fun sessionLabels(results: List<DomainResult<Session>>): List<String> =
        results.map {
            when (it) {
                is DomainResult.Success -> "Success(${it.value.title})"
                is DomainResult.Failure -> "Failure(${it.error})"
            }
        }
}
