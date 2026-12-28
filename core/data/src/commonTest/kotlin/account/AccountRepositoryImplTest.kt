package ke.kotlinke.android254.core.data.account

import ke.kotlinke.android254.core.data.auth.ViewerDataCleaner
import ke.kotlinke.android254.core.data.support.FakeMembersApi
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.network.auth.InMemoryTokenStore
import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class AccountRepositoryImplTest {
    private val api = FakeMembersApi()
    private val tokenStore = InMemoryTokenStore(tokens(isAnonymous = false))
    private val cleaner = RecordingCleaner()
    private val repository = AccountRepositoryImpl(api, tokenStore, cleaner)

    @Test
    fun `deleting the account signs out and clears the member from the device`() =
        runTest {
            api.deleteMeReplies.enqueue(NetworkResult.Success(Unit))

            assertEquals(DomainResult.Success(true), repository.deleteAccount())
            assertNull(tokenStore.tokens.value)
            assertEquals(listOf("member-1"), cleaner.clearedAccounts)
        }

    @Test
    fun `a failed deletion keeps the member signed in and clears nothing`() =
        runTest {
            api.deleteMeReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            assertEquals(DomainResult.Failure(DomainError.Network), repository.deleteAccount())
            assertEquals(tokens(isAnonymous = false), tokenStore.tokens.value)
            assertEquals(emptyList(), cleaner.clearedAccounts)
        }

    @Test
    fun `a guest has no account to delete`() =
        runTest {
            tokenStore.save(tokens(isAnonymous = true))

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), repository.deleteAccount())
            assertEquals(0, api.deleteMeReplies.received)
        }

    @Test
    fun `leaving the screen mid-way still clears the device`() =
        runTest {
            val reply = CompletableDeferred<Unit>()
            api.deleteMeReplies.enqueue(NetworkResult.Success(Unit), gate = reply)
            val deletion = launch { repository.deleteAccount() }
            runCurrent()

            deletion.cancel()
            reply.complete(Unit)
            deletion.cancelAndJoin()

            assertNull(tokenStore.tokens.value)
            assertEquals(listOf("member-1"), cleaner.clearedAccounts)
        }

    private fun tokens(isAnonymous: Boolean) =
        AuthTokensDto(
            accessToken = "access",
            refreshToken = "refresh",
            expiresAt = Instant.parse("2030-01-01T00:00:00Z"),
            memberId = "member-1",
            isAnonymous = isAnonymous,
        )

    private class RecordingCleaner : ViewerDataCleaner {
        val clearedAccounts = mutableListOf<String>()

        override suspend fun clear() = Unit

        override suspend fun clearAccount(memberId: String) {
            clearedAccounts += memberId
        }
    }
}
