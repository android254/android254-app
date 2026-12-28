package ke.kotlinke.android254.core.data.account

import ke.kotlinke.android254.core.data.auth.ViewerDataCleaner
import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.domain.account.AccountRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.network.auth.TokenStore
import ke.kotlinke.android254.core.network.people.MembersApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

internal class AccountRepositoryImpl(
    private val membersApi: MembersApi,
    private val tokenStore: TokenStore,
    private val viewerDataCleaner: ViewerDataCleaner,
) : AccountRepository {
    // NonCancellable: clearing the tokens closes the screen that called this, and the rest must still be cleared.
    override suspend fun deleteAccount(): DomainResult<Boolean> =
        withContext(NonCancellable) {
            tokenStore.awaitLoaded()
            val tokens = tokenStore.tokens.value
            if (tokens == null || tokens.isAnonymous) {
                DomainResult.Failure(DomainError.Unauthorized)
            } else {
                membersApi.deleteMe().toDomainResult {
                    tokenStore.clear()
                    viewerDataCleaner.clearAccount(tokens.memberId)
                    true
                }
            }
        }
}
