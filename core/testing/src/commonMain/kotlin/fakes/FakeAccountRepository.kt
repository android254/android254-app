package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.account.AccountRepository
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.session.FakeSession

class FakeAccountRepository(
    private val session: FakeSession,
    private val conditions: FakeConditions = FakeConditions(),
) : AccountRepository {
    override suspend fun deleteAccount(): DomainResult<Boolean> =
        conditions.call {
            if (session.signedInMemberId == null) {
                DomainResult.Failure(DomainError.Unauthorized)
            } else {
                session.set(AuthDomain.SignedOut)
                DomainResult.Success(true)
            }
        }
}
