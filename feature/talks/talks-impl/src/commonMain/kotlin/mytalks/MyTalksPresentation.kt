package ke.kotlinke.android254.feature.talks.impl.mytalks

import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.talks.impl.submit.callClosesLabel
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

internal sealed interface MyTalkText {
    data class Verbatim(
        val value: String,
    ) : MyTalkText

    data class Text(
        val resource: StringResource,
        val args: List<Any> = emptyList(),
    ) : MyTalkText

    data class Plural(
        val resource: PluralStringResource,
        val quantity: Int,
    ) : MyTalkText
}

internal enum class MyTalkTone { Normal, Error }

internal data class MyTalkRow(
    val id: String,
    val title: String,
    val icon: DrawableResource,
    val tone: MyTalkTone,
    val overline: List<MyTalkText>,
    val supporting: List<MyTalkText>,
    val opensForm: Boolean,
)

internal enum class MyTalksSection { Drafts, Submitted, Decided }

internal fun TalkSubmission.section(): MyTalksSection =
    when (status) {
        is TalkSubmissionStatus.Draft -> MyTalksSection.Drafts
        is TalkSubmissionStatus.Submitted -> MyTalksSection.Submitted
        is TalkSubmissionStatus.Accepted, is TalkSubmissionStatus.Declined -> MyTalksSection.Decided
    }

internal fun TalkSubmission.toMyTalkRow(
    now: Instant,
    callClosed: Boolean,
    closesAt: Instant,
): MyTalkRow {
    val failed = sync is SyncStatus.Failed
    val queued = sync is SyncStatus.Pending
    val draft = status is TalkSubmissionStatus.Draft
    val overline =
        buildList {
            when (val current = status) {
                is TalkSubmissionStatus.Draft -> {
                    add(MyTalkText.Text(Android254Strings.TalksMineDraft))
                    add(MyTalkText.Text(Android254Strings.TalksMineSaved, listOf(relativeSavedTime(current.lastSavedAt, now))))
                }

                is TalkSubmissionStatus.Submitted -> {
                    add(MyTalkText.Text(Android254Strings.TalksMineSubmitted))
                }

                is TalkSubmissionStatus.Accepted -> {
                    add(MyTalkText.Text(Android254Strings.TalksMineAccepted))
                }

                is TalkSubmissionStatus.Declined -> {
                    add(MyTalkText.Text(Android254Strings.TalksMineDeclined))
                }
            }
            if (queued) {
                add(MyTalkText.Text(Android254Strings.TalksMineSending))
            }
            if (failed) {
                add(MyTalkText.Text(notDeliveredLabel(draft)))
            }
        }
    val supporting =
        if (failed) {
            listOf(MyTalkText.Text(notDeliveredBody(draft)))
        } else {
            supportingParts(queued, callClosed, closesAt)
        }
    return MyTalkRow(
        id = id.value,
        title = title,
        icon = icon(failed),
        tone = tone(failed),
        overline = overline,
        supporting = supporting,
        opensForm = draft,
    )
}

private fun notDeliveredLabel(draft: Boolean): StringResource =
    when (draft) {
        true -> Android254Strings.TalksMineNotSaved
        false -> Android254Strings.TalksMineNotSent
    }

private fun notDeliveredBody(draft: Boolean): StringResource =
    when (draft) {
        true -> Android254Strings.TalksMineDraftNotSavedBody
        false -> Android254Strings.TalksMineEditNotSavedBody
    }

private fun tone(failed: Boolean): MyTalkTone =
    when (failed) {
        true -> MyTalkTone.Error
        false -> MyTalkTone.Normal
    }

private fun TalkSubmission.icon(failed: Boolean): DrawableResource =
    when {
        failed -> Android254Icons.Error
        else -> statusIcon()
    }

private fun TalkSubmission.statusIcon(): DrawableResource =
    when (status) {
        is TalkSubmissionStatus.Draft -> {
            when (format) {
                TalkFormat.Panel -> Android254Icons.Groups
                else -> Android254Icons.Edit
            }
        }

        is TalkSubmissionStatus.Submitted -> {
            Android254Icons.Schedule
        }

        is TalkSubmissionStatus.Accepted -> {
            Android254Icons.CheckCircle
        }

        is TalkSubmissionStatus.Declined -> {
            Android254Icons.Info
        }
    }

private fun TalkSubmission.supportingParts(
    queued: Boolean,
    callClosed: Boolean,
    closesAt: Instant,
): List<MyTalkText> {
    val formatAndLength =
        listOf(
            MyTalkText.Text(formatLabel(format)),
            MyTalkText.Text(Android254Strings.TalksFormatMinutes, listOf(format.minutes)),
        )
    return when (val current = status) {
        is TalkSubmissionStatus.Draft -> {
            formatAndLength + draftDetail() + sendsOnlineNote(queued)
        }

        is TalkSubmissionStatus.Submitted -> {
            formatAndLength +
                if (callClosed) {
                    listOf(
                        MyTalkText.Text(Android254Strings.TalksMineEditingClosed),
                        MyTalkText.Text(Android254Strings.TalksMineDecisionAfterReview),
                    )
                } else {
                    listOf(MyTalkText.Text(Android254Strings.TalksMineEditUntil, listOf(MyTalkText.Verbatim(callClosesLabel(closesAt)))))
                }
        }

        is TalkSubmissionStatus.Accepted -> {
            current.slot?.let {
                listOf(MyTalkText.Verbatim(it.eventTitle), MyTalkText.Verbatim(slotDateTime(it.startsAt)))
            } ?: (formatAndLength + MyTalkText.Text(Android254Strings.TalksMineSlotToConfirm))
        }

        is TalkSubmissionStatus.Declined -> {
            formatAndLength + MyTalkText.Text(Android254Strings.TalksMineReuse)
        }
    }
}

private fun sendsOnlineNote(queued: Boolean): List<MyTalkText> =
    when (queued) {
        true -> listOf(MyTalkText.Text(Android254Strings.TalksMineSendsOnline))
        false -> emptyList()
    }

private fun TalkSubmission.draftDetail(): MyTalkText {
    val pending = panelists.count { it.status == PanelInviteStatus.Pending }
    val missing = missingFields().size
    return when {
        format == TalkFormat.Panel && pending > 0 -> MyTalkText.Plural(Android254Strings.TalksMineWaiting, pending)
        missing > 0 -> MyTalkText.Plural(Android254Strings.TalksMineFieldsLeft, missing)
        else -> MyTalkText.Text(Android254Strings.TalksMineReady)
    }
}

private fun formatLabel(format: TalkFormat): StringResource =
    when (format) {
        TalkFormat.Lightning -> Android254Strings.TalksFormatLightning
        TalkFormat.FullSession -> Android254Strings.TalksFormatFull
        TalkFormat.Workshop -> Android254Strings.TalksFormatWorkshop
        TalkFormat.Panel -> Android254Strings.TalksFormatPanel
    }

internal fun relativeSavedTime(
    savedAt: Instant,
    now: Instant,
): MyTalkText {
    val elapsed = now - savedAt
    return when {
        elapsed < 1.minutes -> MyTalkText.Text(Android254Strings.TalksMineJustNow)
        elapsed < 1.hours -> MyTalkText.Text(Android254Strings.TalksMineMinutesAgo, listOf(elapsed.inWholeMinutes.toInt()))
        elapsed < 1.days -> MyTalkText.Text(Android254Strings.TalksMineHoursAgo, listOf(elapsed.inWholeHours.toInt()))
        elapsed < 2.days -> MyTalkText.Text(Android254Strings.TalksMineYesterday)
        else -> MyTalkText.Text(Android254Strings.TalksMineDaysAgo, listOf(elapsed.inWholeDays.toInt()))
    }
}

private fun slotDateTime(instant: Instant): String {
    val minutesOfDay = ((instant + 3.hours).toEpochMilliseconds() / 60_000L % 1_440L).toInt()
    val hour24 = minutesOfDay / 60
    val minute = minutesOfDay % 60
    val hour = (hour24 % 12).takeIf { it != 0 } ?: 12
    val period =
        when {
            hour24 < 12 -> "am"
            else -> "pm"
        }
    return "${callClosesLabel(instant)}, $hour:${minute.toString().padStart(2, '0')} $period"
}
