package ke.kotlinke.android254.core.domain.talks

import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.ids.TopicId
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
    fun `a complete panel with no panelists is missing only the panelists`() {
        val panel = submission(format = TalkFormat.Panel, panelists = emptyList())

        assertEquals(setOf(TalkField.Panelists), panel.missingFields())
    }

    private fun submission(
        title: String = "Compose state without tears",
        format: TalkFormat = TalkFormat.Talk,
        abstract: String = "A practical tour of state hoisting.",
        outline: String = "Problem, three patterns, a demo.",
        level: TalkLevel? = TalkLevel.Intermediate,
        topics: List<Topic> = listOf(Topic(TopicId("top_compose"), "Jetpack Compose")),
        panelists: List<PanelInvite> = emptyList(),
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
        status = TalkSubmissionStatus.Draft(lastSavedAt = Instant.parse("2027-01-10T09:00:00Z")),
    )
}
