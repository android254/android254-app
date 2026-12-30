package ke.kotlinke.android254.core.data.events

import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.preferences.createAppPreferences
import ke.kotlinke.android254.core.network.auth.InMemoryTokenStore
import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import ke.kotlinke.android254.core.network.events.models.SessionSavesDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class SavedSessionRepositoryImplTest {
    private val preferencesPath = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "saved-sessions-${Random.nextLong()}.preferences_pb"
    private val preferences = createAppPreferences(preferencesPath)
    private val tokenStore = InMemoryTokenStore(tokens())
    private val server = mutableSetOf<String>()
    private val removed = mutableSetOf<String>()
    private var offline = false
    private var holdChange: CompletableDeferred<Unit>? = null
    private val repository =
        SavedSessionRepositoryImpl(
            appPreferences = preferences,
            getSavedSessions = {
                if (offline) {
                    NetworkResult.Failure(NetworkError.Unreachable)
                } else {
                    NetworkResult.Success(server.toList())
                }
            },
            changeSavedSession = ::change,
            getSessionSaveCount = { id ->
                if (id == "session-mine") {
                    NetworkResult.Success(SessionSavesDto(count = 12))
                } else {
                    NetworkResult.Failure(NetworkError.Forbidden)
                }
            },
            tokenStore = tokenStore,
        )

    @AfterTest
    fun tearDown() {
        FileSystem.SYSTEM.delete(preferencesPath, mustExist = false)
    }

    @Test
    fun nothingIsSavedAtFirst() =
        runTest {
            assertEquals(emptySet(), repository.savedSessionIds.first())
        }

    @Test
    fun savingAndRemovingReachesThePhoneAndTheServer() =
        runTest {
            assertEquals(DomainResult.Success(true), repository.setSaved(SessionId("session-1"), true))
            repository.setSaved(SessionId("session-2"), true)
            repository.setSaved(SessionId("session-1"), false)

            assertEquals(setOf(SessionId("session-2")), repository.savedSessionIds.first())
            assertEquals(setOf("session-2"), server)
        }

    @Test
    fun aSpeakerReadsHowManyPeopleSavedTheirSession() =
        runTest {
            assertEquals(DomainResult.Success(12), repository.saveCount(SessionId("session-mine")))
            assertEquals(DomainResult.Failure(DomainError.Forbidden), repository.saveCount(SessionId("session-1")))
        }

    @Test
    fun aSessionSavedOnTheWebsiteShowsHere() =
        runTest {
            server += "session-web"

            assertEquals(setOf(SessionId("session-web")), repository.savedSessionIds.first { it.isNotEmpty() })
        }

    @Test
    fun aChangeMadeOfflineIsKeptAndSentLater() =
        runTest {
            server += "session-old"
            repository.savedSessionIds.first { it.isNotEmpty() }
            offline = true

            assertEquals(DomainResult.Success(true), repository.setSaved(SessionId("session-1"), true))
            repository.setSaved(SessionId("session-old"), false)
            assertEquals(setOf(SessionId("session-1")), repository.savedSessionIds.first())
            assertEquals(setOf("session-old"), server)

            offline = false
            repository.setSaved(SessionId("session-2"), true)

            assertEquals(setOf("session-1", "session-2"), server)
        }

    @Test
    fun turningItOffAndOnQuicklyEndsInTheLastState() =
        runTest {
            val hold = CompletableDeferred<Unit>()
            holdChange = hold

            val presses =
                listOf(true, false, true, false).map { saved ->
                    launch { repository.setSaved(SessionId("session-1"), saved) }.also { testScheduler.runCurrent() }
                }
            hold.complete(Unit)
            presses.joinAll()

            assertEquals(emptySet(), preferences.savedSessionIds.first())
            assertEquals(emptySet(), server)
            assertEquals(emptySet(), preferences.unsentSessionIds.first())
        }

    @Test
    fun aGuestsSavesAreSentOnceTheySignIn() =
        runTest {
            tokenStore.save(tokens(isAnonymous = true))
            repository.setSaved(SessionId("session-1"), true)
            assertEquals(emptySet(), server)
            assertEquals(setOf(SessionId("session-1")), repository.savedSessionIds.first())

            tokenStore.save(tokens())
            repository.setSaved(SessionId("session-2"), true)

            assertEquals(setOf("session-1", "session-2"), server)
        }

    @Test
    fun aSessionThatWasRemovedIsDropped() =
        runTest {
            removed += "session-gone"

            repository.setSaved(SessionId("session-gone"), true)

            assertEquals(emptySet(), repository.savedSessionIds.first())
            assertEquals(emptySet(), preferences.unsentSessionIds.first())
        }

    private suspend fun change(
        id: String,
        saved: Boolean,
    ): NetworkResult<Unit> {
        holdChange?.await()
        return when {
            offline -> {
                NetworkResult.Failure(NetworkError.Unreachable)
            }

            id in removed -> {
                NetworkResult.Failure(NetworkError.NotFound)
            }

            else -> {
                if (saved) {
                    server += id
                } else {
                    server -= id
                }
                NetworkResult.Success(Unit)
            }
        }
    }

    private fun tokens(isAnonymous: Boolean = false) =
        AuthTokensDto(
            accessToken = "access",
            refreshToken = "refresh",
            expiresAt = Instant.parse("2027-01-01T00:00:00Z"),
            memberId = "member-1",
            isAnonymous = isAnonymous,
        )
}
