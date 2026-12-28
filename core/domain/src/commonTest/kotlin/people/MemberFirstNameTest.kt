package ke.kotlinke.android254.core.domain.people

import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.ids.MemberId
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class MemberFirstNameTest {
    @Test
    fun `a single word name is the first name`() {
        assertEquals("Amina", member("Amina").firstName)
    }

    @Test
    fun `the first word of several words is the first name`() {
        assertEquals("Amina", member("Amina Yusuf Hassan").firstName)
    }

    @Test
    fun `extra spaces and surrounding whitespace are ignored`() {
        assertEquals("Amina", member("   Amina    Yusuf  ").firstName)
    }

    private fun member(displayName: String) =
        Member(
            id = MemberId("member-test"),
            displayName = displayName,
            githubHandle = "test",
            avatarUrl = null,
            headline = null,
            bio = null,
            homeChapter = null,
            followedChapters = CappedList(items = emptyList(), totalCount = 0),
            topics = CappedList(items = emptyList(), totalCount = 0),
            links = emptyList(),
            tags = emptyList(),
            acceptsMentees = false,
            openToWork = false,
            joinedOn = LocalDate(2026, 1, 1),
            isOrganiser = false,
        )
}
