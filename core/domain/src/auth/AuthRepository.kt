package ke.kotlinke.android254.core.domain.auth

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val auth: Flow<AuthDomain>

    suspend fun githubSignInUrl(): String

    suspend fun completeGithubSignIn(code: String): DomainResult<Unit>

    suspend fun continueAsGuest(): DomainResult<Unit>

    suspend fun signOut(): DomainResult<Unit>
}
