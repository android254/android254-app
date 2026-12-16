package ke.kotlinke.android254.core.domain.account

import ke.kotlinke.android254.core.domain.result.DomainResult

interface AccountRepository {
    suspend fun deleteAccount(): DomainResult<Boolean>
}
