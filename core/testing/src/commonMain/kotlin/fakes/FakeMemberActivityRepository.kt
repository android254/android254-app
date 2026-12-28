package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.activity.MemberActivityRepository
import ke.kotlinke.android254.core.domain.activity.models.MemberActivityDomain
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.ids.BadgeId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.read
import ke.kotlinke.android254.core.testing.fixtures.ActivityFixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update

class FakeMemberActivityRepository(
    private val session: FakeSession,
    private val conditions: FakeConditions = FakeConditions(),
    activity: MemberActivityDomain = ActivityFixtures.activity,
    seenBadgeIds: Set<BadgeId> = activity.badges.mapTo(HashSet()) { it.id },
) : MemberActivityRepository {
    private val activityState = MutableStateFlow(activity)
    private val seen = MutableStateFlow(seenBadgeIds)

    override fun observeActivity(): Flow<DomainResult<MemberActivityDomain>> =
        conditions.read(
            whenFailed = { DomainResult.Failure(it) },
            source =
                combine(session.state, activityState, seen) { auth, current, seenIds ->
                    if (auth is AuthDomain.SignedIn) {
                        DomainResult.Success(
                            current.copy(
                                badges = current.badges.map { it.copy(isNew = it.earnedAt != null && it.id !in seenIds) },
                            ),
                        )
                    } else {
                        DomainResult.Failure(DomainError.Unauthorized)
                    }
                },
        )

    override suspend fun markBadgesSeen(ids: Set<BadgeId>): DomainResult<Boolean> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        seen.update { it + ids }
        return DomainResult.Success(true)
    }
}
