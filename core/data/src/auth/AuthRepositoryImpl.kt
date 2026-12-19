package ke.kotlinke.android254.core.data.auth

import ke.kotlinke.android254.core.data.auth.pkce.PkceGenerator
import ke.kotlinke.android254.core.data.error.toDomainError
import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.notifications.PushTokenRegistrar
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.secure.SecureStorage
import ke.kotlinke.android254.core.network.auth.AuthApi
import ke.kotlinke.android254.core.network.auth.TokenStore
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

internal class AuthRepositoryImpl(
    private val authApi: AuthApi,
    private val tokenStore: TokenStore,
    private val secureStorage: SecureStorage,
    private val pkceGenerator: PkceGenerator,
    private val viewerDataCleaner: ViewerDataCleaner,
    private val pushTokenRegistrar: PushTokenRegistrar,
) : AuthRepository {
    override val auth: Flow<AuthDomain> =
        tokenStore.tokens
            .onStart { tokenStore.awaitLoaded() }
            .map { it.toAuthDomain() }
            .distinctUntilChanged()

    override suspend fun githubSignInUrl(): DomainResult<String> =
        authApi
            .getGithubSignInUrl(redirectTo = REDIRECT_URL, codeChallenge = newCodeChallenge())
            .toDomainResult { it }

    override suspend fun githubLinkUrl(): DomainResult<String> =
        authApi
            .getGithubLinkUrl(redirectTo = REDIRECT_URL, codeChallenge = newCodeChallenge())
            .toDomainResult { it }

    override suspend fun completeGithubSignIn(code: String): DomainResult<Boolean> {
        if (code.isBlank()) {
            return DomainResult.Failure(invalidSignInCode("The sign-in code is blank."))
        }
        val verifier =
            secureStorage.get(VERIFIER_KEY)
                ?: return DomainResult.Failure(invalidSignInCode("No sign-in was started on this device."))

        return when (val result = authApi.exchangeCode(authCode = code, codeVerifier = verifier)) {
            is NetworkResult.Success -> {
                secureStorage.remove(VERIFIER_KEY)
                tokenStore.save(result.value)
                DomainResult.Success(true)
            }

            is NetworkResult.Failure -> {
                if (result.error != NetworkError.Unreachable) {
                    secureStorage.remove(VERIFIER_KEY)
                }
                DomainResult.Failure(result.error.toSignInError())
            }
        }
    }

    override suspend fun continueAsGuest(): DomainResult<Boolean> =
        when (val result = authApi.signInAnonymously()) {
            is NetworkResult.Success -> {
                tokenStore.save(result.value)
                DomainResult.Success(true)
            }

            is NetworkResult.Failure -> {
                DomainResult.Failure(result.error.toDomainError())
            }
        }

    override suspend fun signOut(): DomainResult<Boolean> {
        tokenStore.awaitLoaded()
        if (tokenStore.tokens.value != null) {
            pushTokenRegistrar.unregister()
        }
        val result = tokenStore.tokens.value?.let { authApi.signOut(it.accessToken) }
        tokenStore.clear()
        secureStorage.remove(VERIFIER_KEY)
        viewerDataCleaner.clear()
        return when {
            result is NetworkResult.Failure && result.error != NetworkError.Unauthorized -> {
                DomainResult.Failure(result.error.toDomainError())
            }

            else -> {
                DomainResult.Success(true)
            }
        }
    }

    private suspend fun newCodeChallenge(): String {
        val pkce = pkceGenerator.generate()
        secureStorage.put(VERIFIER_KEY, pkce.verifier)
        return pkce.challenge
    }

    private companion object {
        const val VERIFIER_KEY = "auth.pkce_verifier"
        const val REDIRECT_URL = "android254://auth/callback"
    }
}
