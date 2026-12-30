package ke.kotlinke.android254.feature.talks.impl.details

import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.components.StatusTimelineStepState
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.talks.impl.mytalks.MyTalkText
import kotlinx.datetime.YearMonth
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class TalkDetailsPresentationTest {
    private fun text(
        resource: StringResource,
        vararg args: Any,
    ) = MyTalkText.Text(resource, args.toList())

    private fun step(
        title: StringResource,
        supporting: MyTalkText?,
        state: StatusTimelineStepState,
    ) = TalkTimelineStep(text(title), supporting, state)

    private fun verbatim(value: String) = MyTalkText.Verbatim(value)

    private fun TalkSubmission.rejected(error: DomainError) = copy(sync = SyncStatus.Failed(error))

    private val submittedBadge = text(Android254Strings.TalksDetailsStatusSubmitted)

    private val editNote =
        TalkNote(
            text(Android254Strings.TalksYourNoteEditTitle),
            text(Android254Strings.TalksYourNoteEditBody),
            InlineNoteTone.Neutral,
            Android254Icons.Edit,
        )

    private fun undecidedTimeline(submitted: MyTalkText = verbatim("Thu, 3 Dec")) =
        listOf(
            step(Android254Strings.TalksYourTimelineSubmitted, submitted, StatusTimelineStepState.Done),
            step(Android254Strings.TalksYourTimelineInReview, text(Android254Strings.TalksYourTimelineReviewCurrent), StatusTimelineStepState.Current),
            step(Android254Strings.TalksYourTimelineDecision, text(Android254Strings.TalksYourTimelineDecisionUpcoming), StatusTimelineStepState.Upcoming),
            step(Android254Strings.TalksYourTimelineProgramme, text(Android254Strings.TalksYourTimelineProgrammeUpcoming), StatusTimelineStepState.Upcoming),
        )

    @Test
    fun metaLineListsFormatMinutesAndLevel() {
        assertEquals(
            listOf(
                text(Android254Strings.TalksFormatFull),
                text(Android254Strings.TalksFormatMinutes, 35),
                text(Android254Strings.TalksLevelIntermediate),
            ),
            Fixtures.submittedTalk.metaLine(),
        )
    }

    @Test
    fun metaLineLeavesOutNullLevel() {
        assertEquals(
            listOf(text(Android254Strings.TalksFormatFull), text(Android254Strings.TalksFormatMinutes, 35)),
            Fixtures.submittedTalk.copy(level = null).metaLine(),
        )
    }

    @Test
    fun metaLineEndsWithTheChosenMonth() {
        val talk = Fixtures.submittedTalk.copy(preferredMonth = YearMonth(2027, 3))

        assertEquals(verbatim("Mar 2027"), talk.metaLine().last())
    }

    @Test
    fun aDraftCanBeEdited() {
        assertEquals(listOf(TalkAction(TalkActionKind.EditTalk, TalkActionStyle.Filled)), Fixtures.draftTalk.actions())
    }

    @Test
    fun submittedCanBeEditedWhileInReview() {
        val talk = Fixtures.submittedTalk

        assertEquals(TalkBadge(submittedBadge, StatusBadgeTone.Primary), talk.badge())
        assertEquals(editNote, talk.note())
        assertEquals(listOf(TalkAction(TalkActionKind.EditTalk, TalkActionStyle.Filled)), talk.actions())
        assertEquals(undecidedTimeline(), talk.timeline())
    }

    @Test
    fun submittedAndQueuedReadsSending() {
        val talk = Fixtures.submittedTalk.copy(sync = SyncStatus.Pending)

        assertEquals(TalkBadge(text(Android254Strings.TalksMineSending), StatusBadgeTone.Primary), talk.badge())
        assertEquals(editNote, talk.note())
        assertEquals(listOf(TalkAction(TalkActionKind.EditTalk, TalkActionStyle.Filled)), talk.actions())
        assertEquals(undecidedTimeline(), talk.timeline())
    }

    @Test
    fun submittedRejectedWithAField() {
        val talk = Fixtures.submittedTalk.rejected(DomainError.Validation(field = "title", reason = "too long"))

        assertEquals(TalkBadge(text(Android254Strings.TalksYourStatusNotSent), StatusBadgeTone.Error), talk.badge())
        assertEquals(
            TalkNote(
                text(Android254Strings.TalksYourNoteFailedTitle),
                text(Android254Strings.TalksYourNoteFailedFieldBody, "Title"),
                InlineNoteTone.Error,
                Android254Icons.Error,
            ),
            talk.note(),
        )
        assertEquals(
            listOf(
                TalkAction(TalkActionKind.DiscardChange, TalkActionStyle.Outlined),
                TalkAction(TalkActionKind.FixAndResend, TalkActionStyle.Filled),
            ),
            talk.actions(),
        )
        assertEquals(undecidedTimeline(), talk.timeline())
    }

    @Test
    fun aRejectedMonthIsNamedInPlainWords() {
        val talk = Fixtures.submittedTalk.rejected(DomainError.Validation(field = "preferredMonth", reason = "not open"))

        assertEquals(text(Android254Strings.TalksYourNoteFailedFieldBody, "Month"), talk.note()?.body)
    }

    @Test
    fun submittedRejectedWithoutAField() {
        val talk = Fixtures.submittedTalk.rejected(DomainError.Network)

        assertEquals(TalkBadge(text(Android254Strings.TalksYourStatusNotSent), StatusBadgeTone.Error), talk.badge())
        assertEquals(
            TalkNote(
                text(Android254Strings.TalksYourNoteFailedTitle),
                text(Android254Strings.TalksYourNoteFailedBody),
                InlineNoteTone.Error,
                Android254Icons.Error,
            ),
            talk.note(),
        )
        assertEquals(
            listOf(
                TalkAction(TalkActionKind.DiscardChange, TalkActionStyle.Outlined),
                TalkAction(TalkActionKind.FixAndResend, TalkActionStyle.Filled),
            ),
            talk.actions(),
        )
        assertEquals(undecidedTimeline(), talk.timeline())
    }

    @Test
    fun submittedEditedAddsTheEditDate() {
        val talk =
            Fixtures.submittedTalk.copy(
                status = TalkSubmissionStatus.Submitted(Instant.parse("2026-12-03T09:00:00Z"), Instant.parse("2026-12-08T09:00:00Z")),
            )

        assertEquals(TalkBadge(submittedBadge, StatusBadgeTone.Primary), talk.badge())
        assertEquals(editNote, talk.note())
        assertEquals(listOf(TalkAction(TalkActionKind.EditTalk, TalkActionStyle.Filled)), talk.actions())
        assertEquals(
            undecidedTimeline(submitted = text(Android254Strings.TalksYourTimelineSubmittedEdited, "Thu, 3 Dec", "Tue, 8 Dec")),
            talk.timeline(),
        )
    }

    @Test
    fun acceptedWithoutASlot() {
        val talk = Fixtures.acceptedTalk

        assertEquals(TalkBadge(text(Android254Strings.TalksDetailsStatusAccepted), StatusBadgeTone.Success), talk.badge())
        assertEquals(
            TalkNote(
                text(Android254Strings.TalksYourNoteAcceptedTitle),
                text(Android254Strings.TalksYourNoteAcceptedBody),
                InlineNoteTone.Success,
                Android254Icons.CheckCircle,
            ),
            talk.note(),
        )
        assertEquals(listOf(TalkAction(TalkActionKind.ShareNews, TalkActionStyle.Filled)), talk.actions())
        assertEquals(
            listOf(
                step(Android254Strings.TalksYourTimelineSubmitted, verbatim("Fri, 20 Nov"), StatusTimelineStepState.Done),
                step(Android254Strings.TalksYourTimelineInReview, null, StatusTimelineStepState.Done),
                step(Android254Strings.TalksYourTimelineDecision, text(Android254Strings.TalksYourTimelineDecisionAccepted), StatusTimelineStepState.Done),
                step(Android254Strings.TalksYourTimelineProgramme, text(Android254Strings.TalksYourTimelineProgrammeFitting), StatusTimelineStepState.Current),
            ),
            talk.timeline(),
        )
    }

    @Test
    fun acceptedWithASlot() {
        val talk = Fixtures.scheduledTalk

        assertEquals(TalkBadge(text(Android254Strings.TalksDetailsStatusAccepted), StatusBadgeTone.Success), talk.badge())
        assertEquals(
            TalkNote(
                null,
                text(Android254Strings.TalksYourNoteScheduledBody),
                InlineNoteTone.Neutral,
                Android254Icons.Lock,
            ),
            talk.note(),
        )
        assertEquals(
            listOf(
                TalkAction(TalkActionKind.ShareNews, TalkActionStyle.Outlined),
                TalkAction(TalkActionKind.ViewSession, TalkActionStyle.Filled),
            ),
            talk.actions(),
        )
        assertEquals(
            listOf(
                TalkAction(TalkActionKind.ViewSession, TalkActionStyle.Outlined),
                TalkAction(TalkActionKind.SeeFeedback, TalkActionStyle.Filled),
            ),
            talk.actions(given = true),
        )
        assertEquals(
            listOf(
                step(Android254Strings.TalksYourTimelineSubmitted, verbatim("Tue, 1 Dec"), StatusTimelineStepState.Done),
                step(Android254Strings.TalksYourTimelineInReview, null, StatusTimelineStepState.Done),
                step(Android254Strings.TalksYourTimelineDecision, text(Android254Strings.TalksYourTimelineDecisionAccepted), StatusTimelineStepState.Done),
                step(Android254Strings.TalksYourTimelineProgramme, verbatim("Sat, 23 Jan 2027"), StatusTimelineStepState.Done),
            ),
            talk.timeline(),
        )
    }

    @Test
    fun declined() {
        val talk = Fixtures.declinedTalk

        assertEquals(TalkBadge(text(Android254Strings.TalksDetailsStatusDeclined), StatusBadgeTone.Neutral), talk.badge())
        assertEquals(
            TalkNote(
                text(Android254Strings.TalksYourNoteDeclinedTitle),
                text(Android254Strings.TalksYourNoteDeclinedBody),
                InlineNoteTone.Info,
                Android254Icons.Info,
            ),
            talk.note(),
        )
        assertEquals(listOf(TalkAction(TalkActionKind.ReuseAsDraft, TalkActionStyle.Filled)), talk.actions())
        assertEquals(
            listOf(
                step(Android254Strings.TalksYourTimelineSubmitted, verbatim("Thu, 5 Nov"), StatusTimelineStepState.Done),
                step(Android254Strings.TalksYourTimelineInReview, null, StatusTimelineStepState.Done),
                step(Android254Strings.TalksYourTimelineDecision, text(Android254Strings.TalksYourTimelineDecisionDeclined), StatusTimelineStepState.Done),
                step(Android254Strings.TalksYourTimelineProgramme, null, StatusTimelineStepState.Closed),
            ),
            talk.timeline(),
        )
    }

    @Test
    fun draftHasNoNoteOrTimeline() {
        val talk = Fixtures.draftTalk

        assertNull(talk.note())
        assertEquals(emptyList(), talk.timeline())
    }
}
