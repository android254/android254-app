package ke.kotlinke.android254.core.data.auth

import ke.kotlinke.android254.core.data.connectionrequests.ConnectionRequestRepositoryImpl
import ke.kotlinke.android254.core.data.events.toDomain
import ke.kotlinke.android254.core.data.events.toGraph
import ke.kotlinke.android254.core.data.fixtures.IN_PERSON_EVENT_JSON
import ke.kotlinke.android254.core.data.safety.BlockRepositoryImpl
import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.awaitUntil
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestsDomain
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.WifiInfo
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.people.MemberEntity
import ke.kotlinke.android254.core.local.preferences.ThemePreference
import ke.kotlinke.android254.core.local.preferences.createAppPreferences
import ke.kotlinke.android254.core.network.community.ConnectionDto
import ke.kotlinke.android254.core.network.connectionrequests.AnswerConnectionRequest
import ke.kotlinke.android254.core.network.connectionrequests.GetConnectionRequests
import ke.kotlinke.android254.core.network.connectionrequests.SendConnectionRequest
import ke.kotlinke.android254.core.network.connectionrequests.models.ConnectionRequestDto
import ke.kotlinke.android254.core.network.connectionrequests.models.ConnectionRequestsDto
import ke.kotlinke.android254.core.network.events.EventDto
import ke.kotlinke.android254.core.network.events.EventLocationDto
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import okio.FileSystem
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant

class ViewerDataCleanerImplTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val preferencesPath = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "viewer-cleaner-${Random.nextLong()}.preferences_pb"
    private val preferences = createAppPreferences(preferencesPath)
    private var receivedFrom: List<String> = listOf("mem_ada")
    private var holdNextFetch: CompletableDeferred<Unit>? = null
    private var fetchesStarted = 0
    private val requests =
        ConnectionRequestRepositoryImpl(
            getConnectionRequests =
                GetConnectionRequests {
                    val answer = receivedFrom
                    fetchesStarted++
                    val hold = holdNextFetch
                    holdNextFetch = null
                    hold?.await()
                    NetworkResult.Success(ConnectionRequestsDto(received = answer.map { requestDto(it) }, sentCount = 0))
                },
            sendConnectionRequest = SendConnectionRequest { _, _, _ -> NetworkResult.Failure(NetworkError.Unreachable) },
            answerConnectionRequest = NoAnswers,
            connectionDao = database.connectionDao(),
            memberDao = database.memberDao(),
            transactionRunner = DirectTransactionRunner,
        )
    private val blocks =
        BlockRepositoryImpl(
            blockMember = { NetworkResult.Success(Unit) },
            unblockMember = { NetworkResult.Success(Unit) },
            getBlockedMembers = { NetworkResult.Failure(NetworkError.Unreachable) },
            connectionDao = database.connectionDao(),
            connectionRequests = requests,
        )
    private val cleaner =
        ViewerDataCleanerImpl(
            transactionRunner = DirectTransactionRunner,
            memberDao = database.memberDao(),
            chapterTopicDao = database.chapterTopicDao(),
            myAttendanceDao = database.myAttendanceDao(),
            jobDao = database.jobDao(),
            connectionDao = database.connectionDao(),
            notificationDao = database.notificationDao(),
            talkSubmissionDao = database.talkSubmissionDao(),
            memberActivityDao = database.memberActivityDao(),
            eventDao = database.eventDao(),
            venueDao = database.venueDao(),
            eventUpdateDao = database.eventUpdateDao(),
            appPreferences = preferences,
            connectionRequests = requests,
            blocks = blocks,
        )

    @AfterTest
    fun tearDown() {
        database.close()
        FileSystem.SYSTEM.delete(preferencesPath, mustExist = false)
    }

    @Test
    fun clearingForgetsWhoTheViewerBlocked() =
        runTest {
            blocks.block(MemberId("mem_ada"))
            assertEquals(setOf(MemberId("mem_ada")), blocks.knownBlockedIds.value)

            cleaner.clear()

            assertEquals(emptySet(), blocks.knownBlockedIds.value)
        }

    @Test
    fun clearingRemovesTheSignedInViewer() =
        runTest {
            val memberDao = database.memberDao()
            memberDao.upsertMember(
                member =
                    MemberEntity(
                        id = "member-1",
                        displayName = "Zawadi",
                        githubHandle = "zawadi",
                        avatarUrl = null,
                        headline = null,
                        bio = null,
                        homeChapterId = null,
                        openToWork = false,
                        acceptsMentees = false,
                        joinedOn = "2026-01-01",
                        isOrganiser = false,
                    ),
                links = emptyList(),
                tags = emptyList(),
                chapterIds = emptyList(),
                topicIds = emptyList(),
            )
            memberDao.setViewer("member-1")
            assertNotNull(memberDao.observeViewer().first())

            cleaner.clear()

            assertNull(memberDao.observeViewer().first())
        }

    @Test
    fun clearingAnAccountRemovesItsProfileAndSettingsAndKeepsTheTheme() =
        runTest {
            val memberDao = database.memberDao()
            memberDao.upsertMember(
                member =
                    MemberEntity(
                        id = "member-1",
                        displayName = "Zawadi",
                        githubHandle = "zawadi",
                        avatarUrl = null,
                        headline = null,
                        bio = null,
                        homeChapterId = null,
                        openToWork = false,
                        acceptsMentees = false,
                        joinedOn = "2026-01-01",
                        isOrganiser = false,
                    ),
                links = emptyList(),
                tags = emptyList(),
                chapterIds = emptyList(),
                topicIds = emptyList(),
            )
            memberDao.setViewer("member-1")
            preferences.setTheme(ThemePreference.Dark)
            preferences.setOnboardedMemberId("member-1")

            cleaner.clearAccount("member-1")

            assertNull(memberDao.observeViewer().first())
            assertNull(memberDao.observeMember("member-1").first())
            assertNull(preferences.onboardedMemberId.first())
            assertEquals(ThemePreference.Dark, preferences.theme.first())
        }

    @Test
    fun clearingForgetsTheWifiAndKeepsTheEvent() =
        runTest {
            val event = Json { ignoreUnknownKeys = true }.decodeFromString<EventDto>(IN_PERSON_EVENT_JSON)
            database.eventDao().upsertEvent(event.toGraph())
            assertNotNull(savedWifi(event.id))

            cleaner.clear()

            assertNull(savedWifi(event.id))
            val venueId = assertIs<EventLocationDto.InPerson>(event.location).venue.id
            assertNull(assertNotNull(database.venueDao().observe(venueId).first()).wifiPassword)
        }

    @Test
    fun clearingForgetsTheJoinLinkAndKeepsTheEvent() =
        runTest {
            val inPerson = Json { ignoreUnknownKeys = true }.decodeFromString<EventDto>(IN_PERSON_EVENT_JSON)
            val event = inPerson.copy(location = EventLocationDto.Online(joinUrl = "https://meet.example.com/clinic"))
            database.eventDao().upsertEvent(event.toGraph())
            assertEquals(EventLocation.Online("https://meet.example.com/clinic"), savedLocation(event.id))

            cleaner.clear()

            assertEquals(EventLocation.Online(joinUrl = null), savedLocation(event.id))
        }

    private suspend fun savedLocation(eventId: String): EventLocation = assertNotNull(database.eventDao().observeEvent(eventId).first()).toDomain().location

    private suspend fun savedWifi(eventId: String): WifiInfo? {
        val event = assertNotNull(database.eventDao().observeEvent(eventId).first()).toDomain()
        return assertIs<EventLocation.InPerson>(event.location).venue.wifi
    }

    @Test
    fun clearingEmptiesTheSavedSessionsAndKeepsTheTheme() =
        runTest {
            preferences.setTheme(ThemePreference.Dark)
            preferences.setSessionSaved("session-1", true)

            cleaner.clear()

            assertEquals(emptySet(), preferences.savedSessionIds.first())
            assertEquals(ThemePreference.Dark, preferences.theme.first())
        }

    @Test
    fun clearingMakesTheNextRequestsReadRefetchTheListInsteadOfShowingTheOldOne() =
        runTest {
            assertEquals(
                listOf("mem_ada"),
                requests
                    .observeRequests()
                    .first()
                    .requests()
                    .received
                    .map { it.member.id.value },
            )

            receivedFrom = listOf("mem_grace")
            cleaner.clear()

            assertEquals(
                listOf("mem_grace"),
                requests
                    .observeRequests()
                    .first()
                    .requests()
                    .received
                    .map { it.member.id.value },
            )
        }

    @Test
    fun aFetchStartedBeforeClearingIsDroppedSoTheNextReadShowsTheFreshList() =
        runTest {
            val release = CompletableDeferred<Unit>()
            holdNextFetch = release
            val inFlight = async { requests.observeRequests().first() }
            awaitUntil { fetchesStarted == 1 }

            cleaner.clear()
            receivedFrom = listOf("mem_grace")
            release.complete(Unit)
            inFlight.await()

            assertEquals(
                listOf("mem_grace"),
                requests
                    .observeRequests()
                    .first()
                    .requests()
                    .received
                    .map { it.member.id.value },
            )
        }

    private fun DomainResult<ConnectionRequestsDomain>.requests() = (this as DomainResult.Success).value

    private fun requestDto(id: String) =
        ConnectionRequestDto(
            member = memberDto(id),
            note = null,
            sentAt = Instant.parse("2026-03-01T00:00:00Z"),
            sharedTopics = emptyList(),
        )

    private fun memberDto(id: String) =
        MemberDto(
            id = id,
            displayName = id.removePrefix("mem_"),
            githubHandle = id.removePrefix("mem_"),
            avatarUrl = null,
            headline = null,
            bio = null,
            homeChapterId = null,
            followedChapterIds = emptyList(),
            topicIds = emptyList(),
            links = emptyList(),
            openToWork = false,
            joinedOn = LocalDate(2026, 3, 1),
        )

    private object NoAnswers : AnswerConnectionRequest {
        override suspend fun withdraw(memberId: String): NetworkResult<Unit> = NetworkResult.Failure(NetworkError.NotFound)

        override suspend fun accept(memberId: String): NetworkResult<ConnectionDto> = NetworkResult.Failure(NetworkError.NotFound)

        override suspend fun ignore(memberId: String): NetworkResult<Unit> = NetworkResult.Failure(NetworkError.NotFound)

        override suspend fun restore(memberId: String): NetworkResult<Unit> = NetworkResult.Failure(NetworkError.NotFound)
    }
}
