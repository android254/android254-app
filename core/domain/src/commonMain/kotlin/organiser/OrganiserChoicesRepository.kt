package ke.kotlinke.android254.core.domain.organiser

import ke.kotlinke.android254.core.domain.events.Venue
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.result.DomainResult

interface OrganiserChoicesRepository {
    suspend fun team(): DomainResult<List<MemberSummary>>

    suspend fun venues(): DomainResult<List<Venue>>
}
