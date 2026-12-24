package ke.kotlinke.android254.core.data.events

import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.preferences.createAppPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SavedSessionRepositoryImplTest {
    private val preferencesPath = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "saved-sessions-${Random.nextLong()}.preferences_pb"
    private val repository = SavedSessionRepositoryImpl(createAppPreferences(preferencesPath))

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
    fun savingASessionAddsItToTheSavedIds() =
        runTest {
            val result = repository.setSaved(SessionId("session-1"), true)

            assertEquals(DomainResult.Success(true), result)
            assertEquals(setOf(SessionId("session-1")), repository.savedSessionIds.first())
        }

    @Test
    fun removingASessionTakesItOutOfTheSavedIds() =
        runTest {
            repository.setSaved(SessionId("session-1"), true)
            repository.setSaved(SessionId("session-2"), true)

            val result = repository.setSaved(SessionId("session-1"), false)

            assertEquals(DomainResult.Success(true), result)
            assertEquals(setOf(SessionId("session-2")), repository.savedSessionIds.first())
        }
}
