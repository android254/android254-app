package ke.kotlinke.android254.core.data.organiser

import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.data.people.toDomain
import ke.kotlinke.android254.core.domain.events.Venue
import ke.kotlinke.android254.core.domain.organiser.OrganiserChoicesRepository
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.network.organiser.GetOrganiserChoices

internal class OrganiserChoicesRepositoryImpl(
    private val getOrganiserChoices: GetOrganiserChoices,
) : OrganiserChoicesRepository {
    override suspend fun team(): DomainResult<List<MemberSummary>> = getOrganiserChoices.team().toDomainResult { reply -> reply.items.map { it.toDomain() } }

    override suspend fun venues(): DomainResult<List<Venue>> = getOrganiserChoices.venues().toDomainResult { reply -> reply.items.map { it.toDomain() } }
}
