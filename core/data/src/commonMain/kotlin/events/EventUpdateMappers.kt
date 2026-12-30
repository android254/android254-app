package ke.kotlinke.android254.core.data.events

import ke.kotlinke.android254.core.domain.events.models.EventUpdateDomain
import ke.kotlinke.android254.core.domain.events.models.SentUpdateDomain
import ke.kotlinke.android254.core.domain.events.models.SentUpdatesDomain
import ke.kotlinke.android254.core.local.events.EventUpdateEntity
import ke.kotlinke.android254.core.network.events.models.EventUpdateDto
import ke.kotlinke.android254.core.network.events.models.SentUpdateDto
import ke.kotlinke.android254.core.network.events.models.SentUpdatesDto

internal fun EventUpdateDto.toEntity(eventId: String): EventUpdateEntity = EventUpdateEntity(id = id, eventId = eventId, text = text, sentAt = sentAt)

internal fun EventUpdateEntity.toDomain(): EventUpdateDomain = EventUpdateDomain(id = id, text = text, sentAt = sentAt)

internal fun SentUpdatesDto.toDomain(): SentUpdatesDomain = SentUpdatesDomain(updates = items.map { it.toDomain() }, audienceCount = audienceCount)

internal fun SentUpdateDto.toDomain(): SentUpdateDomain = SentUpdateDomain(update = update.toDomain(), notifiedCount = notifiedCount)

private fun EventUpdateDto.toDomain(): EventUpdateDomain = EventUpdateDomain(id = id, text = text, sentAt = sentAt)
