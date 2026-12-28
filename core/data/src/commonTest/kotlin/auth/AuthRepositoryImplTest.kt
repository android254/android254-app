package ke.kotlinke.android254.core.data.auth

import ke.kotlinke.android254.core.data.auth.pkce.Pkce
import ke.kotlinke.android254.core.data.auth.pkce.PkceGenerator
import ke.kotlinke.android254.core.data.support.InMemorySecureStorage
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.notifications.PushTokenRegistrar
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.network.auth.AuthApi
import ke.kotlinke.android254.core.network.auth.ExchangeCode
import ke.kotlinke.android254.core.network.auth.GetGithubLinkUrl
import ke.kotlinke.android254.core.network.auth.GetGithubSignInUrl
import ke.kotlinke.android254.core.network.auth.InMemoryTokenStore
import ke.kotlinke.android254.core.network.auth.SignInAnonymously
import ke.kotlinke.android254.core.network.auth.SignOut
import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

class AuthRepositoryImplTest {
    private val memberTokens = tokens(memberId = "member-1", isAnonymous = false)
    private val guestTokens = tokens(memberId = "guest-1", isAnonymous = true)

    private val api = FakeAuthApi()
    private val tokenStore = InMemoryTokenStore()
    private val cleaner = CountingCleaner()
    private val registrar = RecordingRegistrar()
    private val repository =
        AuthRepositoryImpl(
            authApi = api,
            tokenStore = tokenStore,
            secureStorage = InMemorySecureStorage(),
            pkceGenerator = FixedPkce,
            viewerDataCleaner = cleaner,
            pushTokenRegistrar = registrar,
        )

    @Test
    fun `with no stored session the viewer is signed out`() =
        runTest {
            assertEquals(AuthDomain.SignedOut, repository.auth.first())
        }

    @Test
    fun `the sign-in url carries the app callback and the PKCE challenge`() =
        runTest {
            val url = repository.githubSignInUrl()

            assertEquals(
                DomainResult.Success("https://auth.test/authorize?redirect_to=android254://auth/callback&challenge=challenge-1"),
                url,
            )
        }

    @Test
    fun `completing a started sign-in exchanges the code with its verifier and signs the member in`() =
        runTest {
            api.exchangeResult = NetworkResult.Success(memberTokens)
            repository.githubSignInUrl()

            val result = repository.completeGithubSignIn("code-1")

            assertEquals(DomainResult.Success(true), result)
            assertEquals(listOf("code-1" to "verifier-1"), api.exchanges)
            assertEquals(AuthDomain.SignedIn(MemberId("member-1")), repository.auth.first())
        }

    @Test
    fun `a guest who links GitHub becomes a member with the same id`() =
        runTest {
            tokenStore.save(guestTokens)
            api.exchangeResult = NetworkResult.Success(guestTokens.copy(isAnonymous = false))

            val url = repository.githubLinkUrl()
            val result = repository.completeGithubSignIn("code-1")

            assertEquals(
                DomainResult.Success("https://auth.test/link?redirect_to=android254://auth/callback&challenge=challenge-1"),
                url,
            )
            assertEquals(DomainResult.Success(true), result)
            assertEquals(listOf("code-1" to "verifier-1"), api.exchanges)
            assertEquals(AuthDomain.SignedIn(MemberId("guest-1")), repository.auth.first())
        }

    @Test
    fun `completing without a started sign-in fails on the code and calls nothing`() =
        runTest {
            val result = repository.completeGithubSignIn("code-1")

            assertCodeRejected(result)
            assertTrue(api.exchanges.isEmpty())
        }

    @Test
    fun `a blank code fails on the code`() =
        runTest {
            repository.githubSignInUrl()

            assertCodeRejected(repository.completeGithubSignIn(" "))
            assertTrue(api.exchanges.isEmpty())
        }

    @Test
    fun `a rejected code fails on the code and the verifier can't be reused`() =
        runTest {
            api.exchangeResult = NetworkResult.Failure(NetworkError.NotFound)
            repository.githubSignInUrl()

            assertCodeRejected(repository.completeGithubSignIn("stale"))
            assertCodeRejected(repository.completeGithubSignIn("stale"))
            assertEquals(1, api.exchanges.size)
            assertEquals(AuthDomain.SignedOut, repository.auth.first())
        }

    @Test
    fun `offline the exchange fails with Network and the same code can be retried`() =
        runTest {
            api.exchangeResult = NetworkResult.Failure(NetworkError.Unreachable)
            repository.githubSignInUrl()

            assertEquals(DomainResult.Failure(DomainError.Network), repository.completeGithubSignIn("code-1"))

            api.exchangeResult = NetworkResult.Success(memberTokens)
            assertEquals(DomainResult.Success(true), repository.completeGithubSignIn("code-1"))
            assertEquals(AuthDomain.SignedIn(MemberId("member-1")), repository.auth.first())
        }

    @Test
    fun `continuing as a guest stores an anonymous session`() =
        runTest {
            api.anonymousResult = NetworkResult.Success(guestTokens)

            assertEquals(DomainResult.Success(true), repository.continueAsGuest())
            assertEquals(AuthDomain.Guest, repository.auth.first())
        }

    @Test
    fun `continuing as a guest offline fails with Network and stays signed out`() =
        runTest {
            api.anonymousResult = NetworkResult.Failure(NetworkError.Unreachable)

            assertEquals(DomainResult.Failure(DomainError.Network), repository.continueAsGuest())
            assertEquals(AuthDomain.SignedOut, repository.auth.first())
        }

    @Test
    fun `signing out ends the session on the server and clears local data`() =
        runTest {
            tokenStore.save(memberTokens)

            assertEquals(DomainResult.Success(true), repository.signOut())
            assertEquals(listOf("access-member-1"), api.signedOutTokens)
            assertEquals(AuthDomain.SignedOut, repository.auth.first())
            assertEquals(1, cleaner.clears)
        }

    @Test
    fun `signing out offline still signs out locally and reports Network`() =
        runTest {
            tokenStore.save(memberTokens)
            api.signOutResult = NetworkResult.Failure(NetworkError.Unreachable)

            assertEquals(DomainResult.Failure(DomainError.Network), repository.signOut())
            assertEquals(AuthDomain.SignedOut, repository.auth.first())
            assertEquals(1, cleaner.clears)
        }

    @Test
    fun `signing out an already ended session succeeds`() =
        runTest {
            tokenStore.save(guestTokens)
            api.signOutResult = NetworkResult.Failure(NetworkError.Unauthorized)

            assertEquals(DomainResult.Success(true), repository.signOut())
            assertEquals(AuthDomain.SignedOut, repository.auth.first())
        }

    @Test
    fun `signing out removes the phone while the session still works`() =
        runTest {
            tokenStore.save(memberTokens)

            repository.signOut()

            assertEquals(listOf<String?>("access-member-1"), registrar.sessionsAtRemoval)
        }

    @Test
    fun `signing out succeeds when the phone can't be removed`() =
        runTest {
            tokenStore.save(memberTokens)
            registrar.result = DomainResult.Failure(DomainError.Unknown(null))

            assertEquals(DomainResult.Success(true), repository.signOut())
            assertEquals(AuthDomain.SignedOut, repository.auth.first())
        }

    @Test
    fun `signing out while signed out calls nothing`() =
        runTest {
            assertEquals(DomainResult.Success(true), repository.signOut())
            assertTrue(api.signedOutTokens.isEmpty())
        }

    private fun assertCodeRejected(result: DomainResult<Boolean>) {
        val failure = assertIs<DomainResult.Failure>(result)
        assertEquals(SIGN_IN_CODE_FIELD, assertIs<DomainError.Validation>(failure.error).field)
    }

    private fun tokens(
        memberId: String,
        isAnonymous: Boolean,
    ) = AuthTokensDto(
        accessToken = "access-$memberId",
        refreshToken = "refresh-$memberId",
        expiresAt = Instant.parse("2030-01-01T00:00:00Z"),
        memberId = memberId,
        isAnonymous = isAnonymous,
    )

    private object FixedPkce : PkceGenerator {
        override fun generate() = Pkce(verifier = "verifier-1", challenge = "challenge-1")
    }

    private inner class RecordingRegistrar : PushTokenRegistrar {
        val sessionsAtRemoval = mutableListOf<String?>()
        var result: DomainResult<Boolean> = DomainResult.Success(true)

        override suspend fun register(token: String): DomainResult<Boolean> = result

        override suspend fun unregister(): DomainResult<Boolean> {
            sessionsAtRemoval += tokenStore.tokens.value?.accessToken
            return result
        }
    }

    private class CountingCleaner : ViewerDataCleaner {
        var clears = 0

        override suspend fun clear() {
            clears++
        }

        override suspend fun clearAccount(memberId: String) = clear()
    }

    private class FakeAuthApi : AuthApi {
        var exchangeResult: NetworkResult<AuthTokensDto> = NetworkResult.Failure(NetworkError.Unreachable)
        var anonymousResult: NetworkResult<AuthTokensDto> = NetworkResult.Failure(NetworkError.Unreachable)
        var signOutResult: NetworkResult<Boolean> = NetworkResult.Success(true)
        val exchanges = mutableListOf<Pair<String, String>>()
        val signedOutTokens = mutableListOf<String>()

        override val getGithubSignInUrl =
            GetGithubSignInUrl { redirectTo, codeChallenge ->
                NetworkResult.Success("https://auth.test/authorize?redirect_to=$redirectTo&challenge=$codeChallenge")
            }
        override val getGithubLinkUrl =
            GetGithubLinkUrl { redirectTo, codeChallenge ->
                NetworkResult.Success("https://auth.test/link?redirect_to=$redirectTo&challenge=$codeChallenge")
            }
        override val exchangeCode =
            ExchangeCode { authCode, codeVerifier ->
                exchanges += authCode to codeVerifier
                exchangeResult
            }
        override val signInAnonymously = SignInAnonymously { anonymousResult }
        override val signOut =
            SignOut { accessToken ->
                signedOutTokens += accessToken
                signOutResult
            }
    }
}
