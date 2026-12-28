package ke.kotlinke.android254.core.data.support

import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.people.ChapterDto
import ke.kotlinke.android254.core.network.people.ChaptersApi
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.result.NetworkResult

/**
 * A hand-written [ChaptersApi] for tests. Each function answers from its own queue of replies, in the order they were
 * queued, and a call with an empty queue fails the test.
 */
class FakeChaptersApi : ChaptersApi {
    val getChaptersReplies = Replies<ItemsDto<ChapterDto>>("getChapters")
    val setHomeChapterReplies = Replies<MemberDto>("setHomeChapter")
    val followChapterReplies = Replies<MemberDto>("followChapter")
    val unfollowChapterReplies = Replies<MemberDto>("unfollowChapter")

    override suspend fun getChapters(): NetworkResult<ItemsDto<ChapterDto>> = getChaptersReplies.next()

    override suspend fun setHomeChapter(chapterId: String): NetworkResult<MemberDto> = setHomeChapterReplies.next()

    override suspend fun followChapter(chapterId: String): NetworkResult<MemberDto> = followChapterReplies.next()

    override suspend fun unfollowChapter(chapterId: String): NetworkResult<MemberDto> = unfollowChapterReplies.next()
}
