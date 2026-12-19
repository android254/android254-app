package ke.kotlinke.android254.core.domain.auth

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val auth: Flow<AuthDomain>

    suspend fun githubSignInUrl(): DomainResult<String>

    suspend fun githubLinkUrl(): DomainResult<String>

    suspend fun completeGithubSignIn(code: String): DomainResult<Boolean>

    suspend fun continueAsGuest(): DomainResult<Boolean>

    suspend fun signOut(): DomainResult<Boolean>
}
