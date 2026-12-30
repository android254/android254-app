package ke.kotlinke.android254.core.data.events

import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.domain.events.EventUpdateRepository
import ke.kotlinke.android254.core.domain.events.models.EventUpdateDomain
import ke.kotlinke.android254.core.domain.events.models.SentUpdateDomain
import ke.kotlinke.android254.core.domain.events.models.SentUpdatesDomain
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.events.EventUpdateDao
import ke.kotlinke.android254.core.network.auth.TokenStore
import ke.kotlinke.android254.core.network.events.GetEventUpdates
import ke.kotlinke.android254.core.network.events.models.NewEventUpdateDto
import ke.kotlinke.android254.core.network.organiser.SentEventUpdates
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

internal class EventUpdateRepositoryImpl(
    private val getEventUpdates: GetEventUpdates,
    private val sentEventUpdates: SentEventUpdates,
    private val eventUpdateDao: EventUpdateDao,
    private val tokenStore: TokenStore,
) : EventUpdateRepository {
    override fun observeUpdates(eventId: EventId): Flow<List<EventUpdateDomain>> =
        channelFlow {
            launch {
                while (true) {
                    refresh(eventId.value)
                    delay(REFRESH_EVERY)
                }
            }
            eventUpdateDao.observe(eventId.value).distinctUntilChanged().collect { rows -> send(rows.map { it.toDomain() }) }
        }

    override suspend fun sentUpdates(eventId: EventId): DomainResult<SentUpdatesDomain> = sentEventUpdates.all(eventId.value).toDomainResult { it.toDomain() }

    override suspend fun send(
        eventId: EventId,
        text: String,
        requestKey: String,
    ): DomainResult<SentUpdateDomain> = sentEventUpdates.send(eventId.value, NewEventUpdateDto(text), requestKey).toDomainResult { it.toDomain() }

    private suspend fun refresh(eventId: String) {
        val memberId = signedInMemberId() ?: return
        val result = getEventUpdates(eventId)
        if (result is NetworkResult.Success && signedInMemberId() == memberId) {
            eventUpdateDao.replace(eventId, result.value.map { it.toEntity(eventId) })
        }
    }

    private suspend fun signedInMemberId(): String? {
        tokenStore.awaitLoaded()
        return tokenStore.tokens.value
            ?.takeUnless { it.isAnonymous }
            ?.memberId
    }

    private companion object {
        val REFRESH_EVERY = 30.seconds
    }
}
