package ke.kotlinke.android254.core.domain.talks

import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.Topic
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class TalkSubmissionTest {
    @Test
    fun `an empty draft is missing the title abstract outline level and topics`() {
        val draft =
            submission(
                title = "",
                abstract = "",
                outline = "",
                level = null,
                topics = emptyList(),
            )

        assertEquals(
            setOf(TalkField.Title, TalkField.Abstract, TalkField.Outline, TalkField.Level, TalkField.Topics),
            draft.missingFields(),
        )
    }

    @Test
    fun `a blank title counts as missing`() {
        val draft = submission(title = "   ")

        assertEquals(setOf(TalkField.Title), draft.missingFields())
    }

    @Test
    fun `a complete talk is missing nothing`() {
        assertEquals(emptySet(), submission().missingFields())
    }

    @Test
    fun `a submission built without a sync status is synced`() {
        assertEquals(SyncStatus.Synced, submission().sync)
    }

    @Test
    fun `a submission built without an own role is a panelist`() {
        assertEquals(PanelRole.Panelist, submission().ownRole)
    }

    @Test
    fun `a complete panel with two active panelists and a moderator is missing nothing`() {
        val panel =
            submission(
                format = TalkFormat.Panel,
                ownRole = PanelRole.Moderator,
                panelists = listOf(invite(PanelInviteStatus.Pending), invite(PanelInviteStatus.Accepted)),
            )

        assertEquals(emptySet(), panel.missingFields())
    }

    @Test
    fun `a panel with no invites and no moderator is missing panelists and a moderator`() {
        val panel = submission(format = TalkFormat.Panel, panelists = emptyList())

        assertEquals(setOf(TalkField.Panelists, TalkField.Moderator), panel.missingFields())
    }

    @Test
    fun `a panel with one active invite is missing panelists`() {
        assertEquals(setOf(TalkField.Panelists), panelWith(listOf(invite(PanelInviteStatus.Pending))).missingFields())
    }

    @Test
    fun `a panel with two active invites has enough panelists`() {
        assertEquals(emptySet(), panelWith(activeInvites(2)).missingFields())
    }

    @Test
    fun `a panel with four active invites has enough panelists`() {
        assertEquals(emptySet(), panelWith(activeInvites(4)).missingFields())
    }

    @Test
    fun `a panel with five active invites is missing panelists`() {
        assertEquals(setOf(TalkField.Panelists), panelWith(activeInvites(5)).missingFields())
    }

    @Test
    fun `declined and expired invites do not count towards the panelists`() {
        val panel =
            panelWith(
                listOf(
                    invite(PanelInviteStatus.Pending),
                    invite(PanelInviteStatus.Declined),
                    invite(PanelInviteStatus.Expired),
                    invite(PanelInviteStatus.Expired),
                ),
            )

        assertEquals(setOf(TalkField.Panelists), panel.missingFields())
    }

    @Test
    fun `two active invites are enough even with declined and expired ones beside them`() {
        val panel =
            panelWith(
                listOf(
                    invite(PanelInviteStatus.Accepted),
                    invite(PanelInviteStatus.Pending),
                    invite(PanelInviteStatus.Declined),
                    invite(PanelInviteStatus.Expired),
                ),
            )

        assertEquals(emptySet(), panel.missingFields())
    }

    @Test
    fun `a panel with no moderator is missing the moderator`() {
        val panel = panelWith(activeInvites(2), ownRole = PanelRole.Panelist)

        assertEquals(setOf(TalkField.Moderator), panel.missingFields())
    }

    @Test
    fun `the author as moderator satisfies the moderator rule`() {
        val panel = panelWith(activeInvites(2), ownRole = PanelRole.Moderator)

        assertEquals(emptySet(), panel.missingFields())
    }

    @Test
    fun `an invitee as moderator satisfies the moderator rule`() {
        val panel =
            panelWith(
                listOf(
                    invite(PanelInviteStatus.Pending, role = PanelRole.Moderator),
                    invite(PanelInviteStatus.Accepted),
                ),
                ownRole = PanelRole.Panelist,
            )

        assertEquals(emptySet(), panel.missingFields())
    }

    @Test
    fun `an author and an invitee as moderators is two moderators`() {
        val panel =
            panelWith(
                listOf(
                    invite(PanelInviteStatus.Pending, role = PanelRole.Moderator),
                    invite(PanelInviteStatus.Accepted),
                ),
                ownRole = PanelRole.Moderator,
            )

        assertEquals(setOf(TalkField.Moderator), panel.missingFields())
    }

    @Test
    fun `a declined moderator does not satisfy the moderator rule`() {
        val panel =
            panelWith(
                listOf(
                    invite(PanelInviteStatus.Declined, role = PanelRole.Moderator),
                    invite(PanelInviteStatus.Accepted),
                    invite(PanelInviteStatus.Pending),
                ),
                ownRole = PanelRole.Panelist,
            )

        assertEquals(setOf(TalkField.Moderator), panel.missingFields())
    }

    @Test
    fun `a full session never reports panelists or a moderator`() {
        val talk = submission(format = TalkFormat.FullSession, ownRole = PanelRole.Panelist, panelists = emptyList())

        assertEquals(emptySet(), talk.missingFields())
    }

    @Test
    fun `each format has its length in minutes`() {
        assertEquals(15, TalkFormat.Lightning.minutes)
        assertEquals(35, TalkFormat.FullSession.minutes)
        assertEquals(60, TalkFormat.Workshop.minutes)
        assertEquals(45, TalkFormat.Panel.minutes)
    }

    private fun panelWith(
        panelists: List<PanelInvite>,
        ownRole: PanelRole = PanelRole.Moderator,
    ) = submission(format = TalkFormat.Panel, ownRole = ownRole, panelists = panelists)

    private fun activeInvites(count: Int): List<PanelInvite> =
        List(count) { index ->
            val status =
                if (index % 2 == 0) {
                    PanelInviteStatus.Pending
                } else {
                    PanelInviteStatus.Accepted
                }
            invite(status, id = "mem_active_$index")
        }

    private fun invite(
        status: PanelInviteStatus,
        role: PanelRole = PanelRole.Panelist,
        id: String = "mem_invitee",
    ) = PanelInvite(
        member = MemberSummary(id = MemberId(id), displayName = "Invitee", githubHandle = "invitee", avatarUrl = null, tags = emptyList()),
        status = status,
        role = role,
        expiresAt = Instant.parse("2027-01-17T09:00:00Z"),
    )

    private fun submission(
        title: String = "Compose state without tears",
        format: TalkFormat = TalkFormat.FullSession,
        abstract: String = "A practical tour of state hoisting.",
        outline: String = "Problem, three patterns, a demo.",
        level: TalkLevel? = TalkLevel.Intermediate,
        topics: List<Topic> = listOf(Topic(TopicId("top_compose"), "Jetpack Compose")),
        panelists: List<PanelInvite> = emptyList(),
        ownRole: PanelRole = PanelRole.Panelist,
    ) = TalkSubmission(
        id = TalkSubmissionId("tsb_01"),
        title = title,
        format = format,
        abstract = abstract,
        outline = outline,
        level = level,
        topics = topics,
        priorSpeaking = "",
        isFirstTimeSpeaker = true,
        materialLinks = emptyList(),
        panelists = panelists,
        ownRole = ownRole,
        status = TalkSubmissionStatus.Draft(lastSavedAt = Instant.parse("2027-01-10T09:00:00Z")),
    )
}
