package ke.kotlinke.android254.core.data.activity

import ke.kotlinke.android254.core.data.read.cacheThenFetch
import ke.kotlinke.android254.core.domain.activity.MemberActivityRepository
import ke.kotlinke.android254.core.domain.activity.models.MemberActivityDomain
import ke.kotlinke.android254.core.domain.ids.BadgeId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.activity.MemberActivityDao
import ke.kotlinke.android254.core.local.activity.MemberActivityEntity
import ke.kotlinke.android254.core.local.preferences.AppPreferences
import ke.kotlinke.android254.core.network.activity.GetMyActivity
import ke.kotlinke.android254.core.network.activity.models.MemberActivityDto
import ke.kotlinke.android254.core.network.auth.TokenStore
import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

@OptIn(ExperimentalCoroutinesApi::class)
internal class MemberActivityRepositoryImpl(
    private val getMyActivity: GetMyActivity,
    private val memberActivityDao: MemberActivityDao,
    private val appPreferences: AppPreferences,
    private val tokenStore: TokenStore,
) : MemberActivityRepository {
    private val json = Json { ignoreUnknownKeys = true }

    override fun observeActivity(): Flow<DomainResult<MemberActivityDomain>> =
        flow {
            tokenStore.awaitLoaded()
            emitAll(
                tokenStore.tokens
                    .map { it.signedInMemberId() }
                    .distinctUntilChanged()
                    .flatMapLatest { memberId ->
                        if (memberId == null) {
                            flowOf(DomainResult.Failure(DomainError.Unauthorized))
                        } else {
                            activityOf(memberId)
                        }
                    },
            )
        }

    override suspend fun markBadgesSeen(ids: Set<BadgeId>): DomainResult<Boolean> {
        tokenStore.awaitLoaded()
        val memberId = tokenStore.tokens.value.signedInMemberId() ?: return DomainResult.Failure(DomainError.Unauthorized)
        appPreferences.addSeenBadgeIds(memberId, ids.mapTo(HashSet()) { it.value })
        return DomainResult.Success(true)
    }

    private fun activityOf(memberId: String): Flow<DomainResult<MemberActivityDomain>> =
        cacheThenFetch(
            cached =
                combine(memberActivityDao.observe(memberId), appPreferences.seenBadgeIds(memberId)) { row, seen ->
                    row?.let { decode(it.payload) }?.toDomain(seen)
                }.distinctUntilChanged(),
            fetch = { getMyActivity() },
            store = { dto -> memberActivityDao.upsert(MemberActivityEntity(memberId, json.encodeToString(dto))) },
        )

    private fun decode(payload: String): MemberActivityDto? =
        try {
            json.decodeFromString<MemberActivityDto>(payload)
        } catch (_: SerializationException) {
            null
        }

    private fun AuthTokensDto?.signedInMemberId(): String? = this?.takeUnless { it.isAnonymous }?.memberId
}
