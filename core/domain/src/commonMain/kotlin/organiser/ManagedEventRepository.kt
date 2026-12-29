package ke.kotlinke.android254.core.domain.organiser

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.organiser.models.AnnouncementDomain
import ke.kotlinke.android254.core.domain.organiser.models.EventFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.ManagedEventDomain
import ke.kotlinke.android254.core.domain.result.DomainResult

interface ManagedEventRepository {
    suspend fun events(): DomainResult<List<ManagedEventDomain>>

    suspend fun event(id: EventId): DomainResult<ManagedEventDomain>

    suspend fun create(
        form: EventFormDomain,
        requestKey: String,
    ): DomainResult<ManagedEventDomain>

    suspend fun update(
        id: EventId,
        form: EventFormDomain,
    ): DomainResult<ManagedEventDomain>

    suspend fun publish(id: EventId): DomainResult<ManagedEventDomain>

    suspend fun cancel(id: EventId): DomainResult<ManagedEventDomain>

    suspend fun remove(id: EventId): DomainResult<Boolean>

    suspend fun announce(id: EventId): DomainResult<AnnouncementDomain>

    suspend fun setPoster(
        id: EventId,
        jpeg: ByteArray,
    ): DomainResult<ManagedEventDomain>

    suspend fun removePoster(id: EventId): DomainResult<ManagedEventDomain>

    fun calendarFeedUrl(): DomainResult<String>
}
