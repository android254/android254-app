package ke.kotlinke.android254.core.data.support

import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.people.MembersApi
import ke.kotlinke.android254.core.network.people.ProfileUpdateDto
import ke.kotlinke.android254.core.network.result.NetworkResult

/**
 * A hand-written [MembersApi] for tests. Each function answers from its own queue of replies, in the order they were
 * queued, and a call with an empty queue fails the test. The bodies of `updateMe` calls are kept in order.
 */
class FakeMembersApi : MembersApi {
    val getMeReplies = Replies<MemberDto>("getMe")
    val getMemberReplies = Replies<MemberDto>("getMember")
    val searchReplies = Replies<PageDto<MemberDto>>("searchMembers")
    val updateMeReplies = Replies<MemberDto>("updateMe")
    val completeOnboardingReplies = Replies<MemberDto>("completeOnboarding")

    /** The body of each `updateMe` call, in call order. */
    val updateBodies = mutableListOf<ProfileUpdateDto>()

    override suspend fun getMe(): NetworkResult<MemberDto> = getMeReplies.next()

    override suspend fun getMember(id: String): NetworkResult<MemberDto> = getMemberReplies.next()

    override suspend fun searchMembers(
        query: String,
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<MemberDto>> = searchReplies.next()

    override suspend fun updateMe(body: ProfileUpdateDto): NetworkResult<MemberDto> {
        updateBodies += body
        return updateMeReplies.next()
    }

    override suspend fun completeOnboarding(): NetworkResult<MemberDto> = completeOnboardingReplies.next()
}
