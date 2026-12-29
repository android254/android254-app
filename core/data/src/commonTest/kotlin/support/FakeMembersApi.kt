package ke.kotlinke.android254.core.data.support

import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.people.MemberTalkDto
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
    val deleteMeReplies = Replies<Unit>("deleteMe")
    val photoReplies = Replies<MemberDto>("photo")

    val directoryReplies = Replies<PageDto<MemberDto>>("getDirectory")
    val suggestionsReplies = Replies<ItemsDto<MemberDto>>("getSuggestions")
    val talksReplies = Replies<ItemsDto<MemberTalkDto>>("getTalks")
    val mentorshipReplies = Replies<Unit>("requestMentorship")

    /** The filters of each `getDirectory` call as `(q, tag, openToWork)`, in call order. */
    val directoryRequests = mutableListOf<Triple<String, String?, Boolean>>()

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

    override suspend fun getDirectory(
        q: String,
        tag: String?,
        openToWork: Boolean,
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<MemberDto>> {
        directoryRequests += Triple(q, tag, openToWork)
        return directoryReplies.next()
    }

    override suspend fun getSuggestions(): NetworkResult<ItemsDto<MemberDto>> = suggestionsReplies.next()

    override suspend fun getTalks(id: String): NetworkResult<ItemsDto<MemberTalkDto>> = talksReplies.next()

    override suspend fun requestMentorship(id: String): NetworkResult<Unit> = mentorshipReplies.next()

    override suspend fun completeOnboarding(): NetworkResult<MemberDto> = completeOnboardingReplies.next()

    override suspend fun deleteMe(): NetworkResult<Unit> = deleteMeReplies.next()

    override suspend fun setPhoto(jpeg: ByteArray): NetworkResult<MemberDto> = photoReplies.next()

    override suspend fun removePhoto(): NetworkResult<MemberDto> = photoReplies.next()
}
