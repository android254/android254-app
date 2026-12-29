package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.events.Venue
import ke.kotlinke.android254.core.domain.organiser.OrganiserChoicesRepository
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.fixtures.OrganiserFixtures

class FakeOrganiserChoicesRepository(
    private val team: List<MemberSummary> = OrganiserFixtures.team,
    private val venues: List<Venue> = OrganiserFixtures.venues,
    private val conditions: FakeConditions = FakeConditions(),
) : OrganiserChoicesRepository {
    override suspend fun team(): DomainResult<List<MemberSummary>> = conditions.call { DomainResult.Success(team) }

    override suspend fun venues(): DomainResult<List<Venue>> = conditions.call { DomainResult.Success(venues) }
}
