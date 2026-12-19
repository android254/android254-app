package ke.kotlinke.android254.feature.talks.impl.mytalks

import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class MyTalksPresentationTest {
    private val now = Instant.parse("2026-12-10T09:00:00Z")
    private val closesAt = Instant.parse("2027-02-10T09:00:00Z")

    private fun row(
        talk: TalkSubmission,
        callClosed: Boolean = false,
    ) = talk.toMyTalkRow(now, callClosed, closesAt)

    private fun text(
        resource: org.jetbrains.compose.resources.StringResource,
        vararg args: Any,
    ) = MyTalkText.Text(resource, args.toList())

    private fun draftSavedAgo(
        ago: kotlin.time.Duration,
        talk: TalkSubmission = Fixtures.draftTalk,
    ) = talk.copy(status = TalkSubmissionStatus.Draft(lastSavedAt = now - ago))

    private fun savedText(ago: kotlin.time.Duration) = row(draftSavedAgo(ago)).overline[1]

    @Test
    fun draftRowShowsPencilSavedTimeAndFieldsLeft() {
        val row = row(draftSavedAgo(5.minutes))

        assertEquals(Android254Icons.Edit, row.icon)
        assertEquals(MyTalkTone.Normal, row.tone)
        assertTrue(row.opensForm)
        assertEquals(
            listOf(
                text(Android254Strings.TalksMineDraft),
                text(Android254Strings.TalksMineSaved, text(Android254Strings.TalksMineMinutesAgo, 5)),
            ),
            row.overline,
        )
        assertEquals(
            listOf(
                text(Android254Strings.TalksFormatFull),
                text(Android254Strings.TalksFormatMinutes, 35),
                MyTalkText.Plural(Android254Strings.TalksMineFieldsLeft, 2),
            ),
            row.supporting,
        )
    }

    @Test
    fun completeDraftIsReadyToSubmit() {
        val talk =
            Fixtures.submittedTalk.copy(status = TalkSubmissionStatus.Draft(lastSavedAt = now - 5.minutes))

        assertEquals(text(Android254Strings.TalksMineReady), row(talk).supporting.last())
    }

    @Test
    fun draftMissingOneFieldCountsOne() {
        val talk =
            Fixtures.submittedTalk.copy(
                outline = "",
                status = TalkSubmissionStatus.Draft(lastSavedAt = now - 5.minutes),
            )

        assertEquals(MyTalkText.Plural(Android254Strings.TalksMineFieldsLeft, 1), row(talk).supporting.last())
    }

    @Test
    fun panelDraftWithPendingInviteWaits() {
        val panel = Fixtures.submittedPanel
        val pending = panel.panelists.map { it.copy(status = PanelInviteStatus.Pending) }
        val oneWaiting = draftSavedAgo(1.hours, panel.copy(panelists = pending.take(1)))
        val twoWaiting = draftSavedAgo(1.hours, panel.copy(panelists = pending.take(2)))

        assertEquals(MyTalkText.Plural(Android254Strings.TalksMineWaiting, 1), row(oneWaiting).supporting.last())
        assertEquals(MyTalkText.Plural(Android254Strings.TalksMineWaiting, 2), row(twoWaiting).supporting.last())
        assertEquals(Android254Icons.Groups, row(oneWaiting).icon)
    }

    @Test
    fun relativeSavedTimes() {
        assertEquals(text(Android254Strings.TalksMineJustNow), relativeSavedTime(now - 20.seconds, now))
        assertEquals(text(Android254Strings.TalksMineMinutesAgo, 5), savedArg(5.minutes))
        assertEquals(text(Android254Strings.TalksMineHoursAgo, 2), savedArg(2.hours))
        assertEquals(text(Android254Strings.TalksMineYesterday), savedArg(30.hours))
        assertEquals(text(Android254Strings.TalksMineDaysAgo, 9), savedArg(9.days))
    }

    private fun savedArg(ago: kotlin.time.Duration) = (savedText(ago) as MyTalkText.Text).args.single()

    @Test
    fun submittedRowShowsEditDeadlineWhileOpen() {
        val row = row(Fixtures.submittedTalk)

        assertEquals(Android254Icons.Schedule, row.icon)
        assertFalse(row.opensForm)
        assertEquals(listOf(text(Android254Strings.TalksMineSubmitted)), row.overline)
        assertEquals(
            text(Android254Strings.TalksMineEditUntil, MyTalkText.Verbatim("Wed, 10 Feb")),
            row.supporting.last(),
        )
    }

    @Test
    fun submittedRowSaysEditingClosedOnceCallCloses() {
        val row = row(Fixtures.submittedTalk, callClosed = true)

        assertEquals(
            listOf(text(Android254Strings.TalksMineEditingClosed), text(Android254Strings.TalksMineDecisionAfterReview)),
            row.supporting.takeLast(2),
        )
    }

    @Test
    fun acceptedWithoutSlotAwaitsConfirmation() {
        val row = row(Fixtures.acceptedTalk)

        assertEquals(Android254Icons.CheckCircle, row.icon)
        assertEquals(listOf(text(Android254Strings.TalksMineAccepted)), row.overline)
        assertEquals(text(Android254Strings.TalksMineSlotToConfirm), row.supporting.last())
    }

    @Test
    fun acceptedWithSlotShowsEventAndTime() {
        val row = row(Fixtures.scheduledTalk)

        assertEquals(
            listOf(MyTalkText.Verbatim("Nairobi meetup: January 2027"), MyTalkText.Verbatim("Sat, 23 Jan, 10:45 am")),
            row.supporting,
        )
    }

    @Test
    fun declinedRowOffersReuse() {
        val row = row(Fixtures.declinedTalk)

        assertEquals(Android254Icons.Info, row.icon)
        assertEquals(listOf(text(Android254Strings.TalksMineDeclined)), row.overline)
        assertEquals(text(Android254Strings.TalksMineReuse), row.supporting.last())
        assertFalse(row.opensForm)
    }

    @Test
    fun queuedDraftSaysSending() {
        val row = row(Fixtures.draftTalk.copy(sync = SyncStatus.Pending))

        assertEquals(text(Android254Strings.TalksMineSending), row.overline.last())
        assertEquals(text(Android254Strings.TalksMineSendsOnline), row.supporting.last())
        assertEquals(MyTalkTone.Normal, row.tone)
    }

    @Test
    fun queuedSubmittedTalkSaysSending() {
        val row = row(Fixtures.submittedTalk.copy(sync = SyncStatus.Pending))

        assertEquals(
            listOf(text(Android254Strings.TalksMineSubmitted), text(Android254Strings.TalksMineSending)),
            row.overline,
        )
    }

    @Test
    fun rejectedSubmittedTalkIsNotSent() {
        val row = row(Fixtures.submittedTalk.copy(sync = SyncStatus.Failed(DomainError.Network)))

        assertEquals(Android254Icons.Error, row.icon)
        assertEquals(MyTalkTone.Error, row.tone)
        assertEquals(text(Android254Strings.TalksMineNotSent), row.overline.last())
        assertEquals(listOf(text(Android254Strings.TalksMineEditNotSavedBody)), row.supporting)
    }

    @Test
    fun rejectedDraftIsNotSavedAndStillOpensForm() {
        val row = row(Fixtures.draftTalk.copy(sync = SyncStatus.Failed(DomainError.Network)))

        assertEquals(MyTalkTone.Error, row.tone)
        assertEquals(text(Android254Strings.TalksMineNotSaved), row.overline.last())
        assertEquals(listOf(text(Android254Strings.TalksMineDraftNotSavedBody)), row.supporting)
        assertTrue(row.opensForm)
    }

    @Test
    fun sectionsFollowStatus() {
        assertEquals(MyTalksSection.Drafts, Fixtures.draftTalk.section())
        assertEquals(MyTalksSection.Submitted, Fixtures.submittedTalk.section())
        assertEquals(MyTalksSection.Submitted, Fixtures.submittedPanel.section())
        assertEquals(MyTalksSection.Decided, Fixtures.acceptedTalk.section())
        assertEquals(MyTalksSection.Decided, Fixtures.declinedTalk.section())
    }
}
