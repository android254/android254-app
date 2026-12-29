package ke.kotlinke.android254.core.data.organiser

import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.organiser.ManagedEventRepository
import ke.kotlinke.android254.core.domain.organiser.models.AnnouncementDomain
import ke.kotlinke.android254.core.domain.organiser.models.EventFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.ManagedEventDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.network.NetworkConfig
import ke.kotlinke.android254.core.network.organiser.ChangeEventPoster
import ke.kotlinke.android254.core.network.organiser.ChangeManagedEventStatus
import ke.kotlinke.android254.core.network.organiser.GetManagedEvents
import ke.kotlinke.android254.core.network.organiser.SaveManagedEvent

internal class ManagedEventRepositoryImpl(
    private val getManagedEvents: GetManagedEvents,
    private val saveManagedEvent: SaveManagedEvent,
    private val changeStatus: ChangeManagedEventStatus,
    private val changePoster: ChangeEventPoster,
    private val config: NetworkConfig,
) : ManagedEventRepository {
    override suspend fun events(): DomainResult<List<ManagedEventDomain>> = getManagedEvents.all().toDomainResult { reply -> reply.items.map { it.toDomain() } }

    override suspend fun event(id: EventId): DomainResult<ManagedEventDomain> = getManagedEvents.one(id.value).toDomainResult { it.toDomain() }

    override suspend fun create(
        form: EventFormDomain,
        requestKey: String,
    ): DomainResult<ManagedEventDomain> = saveManagedEvent.create(form.toDto(), requestKey).toDomainResult { it.toDomain() }

    override suspend fun update(
        id: EventId,
        form: EventFormDomain,
    ): DomainResult<ManagedEventDomain> = saveManagedEvent.update(id.value, form.toDto()).toDomainResult { it.toDomain() }

    override suspend fun publish(id: EventId): DomainResult<ManagedEventDomain> = changeStatus.publish(id.value).toDomainResult { it.toDomain() }

    override suspend fun cancel(id: EventId): DomainResult<ManagedEventDomain> = changeStatus.cancel(id.value).toDomainResult { it.toDomain() }

    override suspend fun remove(id: EventId): DomainResult<Boolean> = changeStatus.remove(id.value).toDomainResult { true }

    override suspend fun announce(id: EventId): DomainResult<AnnouncementDomain> = changeStatus.announce(id.value).toDomainResult { it.toDomain() }

    override suspend fun setPoster(
        id: EventId,
        jpeg: ByteArray,
    ): DomainResult<ManagedEventDomain> = changePoster.set(id.value, jpeg).toDomainResult { it.toDomain() }

    override suspend fun removePoster(id: EventId): DomainResult<ManagedEventDomain> = changePoster.remove(id.value).toDomainResult { it.toDomain() }

    override fun calendarFeedUrl(): DomainResult<String> =
        when {
            config.baseUrl.startsWith(SECURE) -> DomainResult.Success("${config.baseUrl.trimEnd('/')}/v1/calendar/meetups.ics")
            else -> DomainResult.Failure(DomainError.NotFound)
        }

    private companion object {
        const val SECURE = "https://"
    }
}
