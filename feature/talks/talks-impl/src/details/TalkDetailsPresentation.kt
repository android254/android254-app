package ke.kotlinke.android254.feature.talks.impl.details

import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkLevel
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.components.StatusTimelineStepState
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.talks.impl.mytalks.MyTalkText
import ke.kotlinke.android254.feature.talks.impl.submit.callClosesLabel
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Instant

internal data class TalkResource(
    val label: StringResource,
    val icon: DrawableResource,
    val url: String,
)

internal data class TalkBadge(
    val text: MyTalkText,
    val tone: StatusBadgeTone,
)

internal data class TalkNote(
    val title: MyTalkText?,
    val body: MyTalkText,
    val tone: InlineNoteTone,
    val icon: DrawableResource,
)

internal enum class TalkActionKind { EditTalk, DiscardChange, FixAndResend, ShareNews, ViewSession, ReuseAsDraft }

internal enum class TalkActionStyle { Filled, Outlined }

internal data class TalkAction(
    val kind: TalkActionKind,
    val style: TalkActionStyle,
)

internal fun TalkSubmission.metaLine(): List<MyTalkText> =
    listOfNotNull(
        MyTalkText.Text(formatTitle(format)),
        MyTalkText.Text(Android254Strings.TalksFormatMinutes, listOf(format.minutes)),
        level?.let { MyTalkText.Text(levelTitle(it)) },
    )

private fun formatTitle(format: TalkFormat): StringResource =
    when (format) {
        TalkFormat.Lightning -> Android254Strings.TalksFormatLightning
        TalkFormat.FullSession -> Android254Strings.TalksFormatFull
        TalkFormat.Workshop -> Android254Strings.TalksFormatWorkshop
        TalkFormat.Panel -> Android254Strings.TalksFormatPanel
    }

private fun levelTitle(level: TalkLevel): StringResource =
    when (level) {
        TalkLevel.Beginner -> Android254Strings.TalksLevelBeginner
        TalkLevel.Intermediate -> Android254Strings.TalksLevelIntermediate
        TalkLevel.Advanced -> Android254Strings.TalksLevelAdvanced
    }

private fun TalkSubmission.rejected(): Boolean = sync is SyncStatus.Failed

private fun TalkSubmission.rejectedField(): String? =
    ((sync as? SyncStatus.Failed)?.error as? DomainError.Validation)
        ?.field
        ?.replaceFirstChar { it.uppercase() }

internal fun TalkSubmission.badge(closesAt: Instant): TalkBadge =
    when (status) {
        is TalkSubmissionStatus.Draft -> {
            TalkBadge(MyTalkText.Text(Android254Strings.TalksDetailsStatusDraft), StatusBadgeTone.Neutral)
        }

        is TalkSubmissionStatus.Submitted -> {
            when {
                rejected() -> {
                    TalkBadge(MyTalkText.Text(Android254Strings.TalksYourStatusNotSent), StatusBadgeTone.Error)
                }

                sync is SyncStatus.Pending -> {
                    TalkBadge(MyTalkText.Text(Android254Strings.TalksMineSending), StatusBadgeTone.Primary)
                }

                else -> {
                    TalkBadge(
                        MyTalkText.Text(Android254Strings.TalksDetailsStatusSubmitted, listOf(callClosesLabel(closesAt))),
                        StatusBadgeTone.Primary,
                    )
                }
            }
        }

        is TalkSubmissionStatus.Accepted -> {
            TalkBadge(MyTalkText.Text(Android254Strings.TalksDetailsStatusAccepted), StatusBadgeTone.Success)
        }

        is TalkSubmissionStatus.Declined -> {
            TalkBadge(MyTalkText.Text(Android254Strings.TalksDetailsStatusDeclined), StatusBadgeTone.Neutral)
        }
    }

internal fun TalkSubmission.note(
    callClosed: Boolean,
    closesAt: Instant,
): TalkNote? =
    when (val current = status) {
        is TalkSubmissionStatus.Draft -> {
            null
        }

        is TalkSubmissionStatus.Submitted -> {
            submittedNote(callClosed, closesAt)
        }

        is TalkSubmissionStatus.Accepted -> {
            when (current.slot) {
                null -> {
                    TalkNote(
                        MyTalkText.Text(Android254Strings.TalksYourNoteAcceptedTitle),
                        MyTalkText.Text(Android254Strings.TalksYourNoteAcceptedBody),
                        InlineNoteTone.Success,
                        Android254Icons.CheckCircle,
                    )
                }

                else -> {
                    TalkNote(
                        null,
                        MyTalkText.Text(Android254Strings.TalksYourNoteScheduledBody),
                        InlineNoteTone.Neutral,
                        Android254Icons.Lock,
                    )
                }
            }
        }

        is TalkSubmissionStatus.Declined -> {
            TalkNote(
                MyTalkText.Text(Android254Strings.TalksYourNoteDeclinedTitle),
                MyTalkText.Text(Android254Strings.TalksYourNoteDeclinedBody),
                InlineNoteTone.Info,
                Android254Icons.Info,
            )
        }
    }

private fun TalkSubmission.submittedNote(
    callClosed: Boolean,
    closesAt: Instant,
): TalkNote {
    val date = MyTalkText.Verbatim(callClosesLabel(closesAt))
    val field = rejectedField()
    return when {
        rejected() -> {
            TalkNote(
                MyTalkText.Text(Android254Strings.TalksYourNoteFailedTitle),
                when (field) {
                    null -> MyTalkText.Text(Android254Strings.TalksYourNoteFailedBody)
                    else -> MyTalkText.Text(Android254Strings.TalksYourNoteFailedFieldBody, listOf(field))
                },
                InlineNoteTone.Error,
                Android254Icons.Error,
            )
        }

        callClosed -> {
            TalkNote(
                MyTalkText.Text(Android254Strings.TalksYourNoteClosedTitle, listOf(date)),
                MyTalkText.Text(Android254Strings.TalksYourNoteClosedBody),
                InlineNoteTone.Neutral,
                Android254Icons.Lock,
            )
        }

        else -> {
            TalkNote(
                MyTalkText.Text(Android254Strings.TalksYourNoteEditTitle, listOf(date)),
                MyTalkText.Text(Android254Strings.TalksYourNoteEditBody),
                InlineNoteTone.Neutral,
                Android254Icons.Edit,
            )
        }
    }
}

internal fun TalkSubmission.actions(callClosed: Boolean): List<TalkAction> =
    when (val current = status) {
        is TalkSubmissionStatus.Draft -> {
            emptyList()
        }

        is TalkSubmissionStatus.Submitted -> {
            when {
                rejected() -> {
                    listOf(
                        TalkAction(TalkActionKind.DiscardChange, TalkActionStyle.Outlined),
                        TalkAction(TalkActionKind.FixAndResend, TalkActionStyle.Filled),
                    )
                }

                callClosed -> {
                    emptyList()
                }

                else -> {
                    listOf(TalkAction(TalkActionKind.EditTalk, TalkActionStyle.Filled))
                }
            }
        }

        is TalkSubmissionStatus.Accepted -> {
            when (current.slot) {
                null -> {
                    listOf(TalkAction(TalkActionKind.ShareNews, TalkActionStyle.Filled))
                }

                else -> {
                    listOf(
                        TalkAction(TalkActionKind.ShareNews, TalkActionStyle.Outlined),
                        TalkAction(TalkActionKind.ViewSession, TalkActionStyle.Filled),
                    )
                }
            }
        }

        is TalkSubmissionStatus.Declined -> {
            listOf(TalkAction(TalkActionKind.ReuseAsDraft, TalkActionStyle.Filled))
        }
    }

internal data class TalkTimelineStep(
    val title: MyTalkText,
    val supporting: MyTalkText?,
    val state: StatusTimelineStepState,
)

private fun label(resource: StringResource) = MyTalkText.Text(resource)

internal fun TalkSubmission.timeline(
    now: Instant,
    closesAt: Instant,
): List<TalkTimelineStep> {
    val current = status
    val submittedAt =
        when (current) {
            is TalkSubmissionStatus.Draft -> return emptyList()
            is TalkSubmissionStatus.Submitted -> current.at
            is TalkSubmissionStatus.Accepted -> current.submittedAt
            is TalkSubmissionStatus.Declined -> current.submittedAt
        }
    val editedAt = (current as? TalkSubmissionStatus.Submitted)?.editedAt
    val undecided = current is TalkSubmissionStatus.Submitted
    val callOpen = undecided && now < closesAt
    val submitted =
        TalkTimelineStep(
            label(Android254Strings.TalksYourTimelineSubmitted),
            when (editedAt) {
                null -> {
                    MyTalkText.Verbatim(callClosesLabel(submittedAt))
                }

                else -> {
                    MyTalkText.Text(
                        Android254Strings.TalksYourTimelineSubmittedEdited,
                        listOf(callClosesLabel(submittedAt), callClosesLabel(editedAt)),
                    )
                }
            },
            StatusTimelineStepState.Done,
        )
    val call =
        when {
            callOpen -> {
                TalkTimelineStep(
                    label(Android254Strings.TalksYourTimelineOpenTitle),
                    MyTalkText.Text(Android254Strings.TalksYourTimelineOpenBody, listOf(callClosesLabel(closesAt))),
                    StatusTimelineStepState.Current,
                )
            }

            else -> {
                TalkTimelineStep(
                    label(Android254Strings.TalksYourTimelineCallClosed),
                    MyTalkText.Verbatim(fullDate(closesAt)),
                    StatusTimelineStepState.Done,
                )
            }
        }
    val inReview = label(Android254Strings.TalksYourTimelineInReview)
    val review =
        when {
            callOpen -> {
                TalkTimelineStep(
                    inReview,
                    label(Android254Strings.TalksYourTimelineReviewUpcoming),
                    StatusTimelineStepState.Upcoming,
                )
            }

            undecided -> {
                TalkTimelineStep(
                    inReview,
                    label(Android254Strings.TalksYourTimelineReviewCurrent),
                    StatusTimelineStepState.Current,
                )
            }

            else -> {
                TalkTimelineStep(inReview, null, StatusTimelineStepState.Done)
            }
        }
    val decisionTitle = label(Android254Strings.TalksYourTimelineDecision)
    val decision =
        when (current) {
            is TalkSubmissionStatus.Accepted -> {
                TalkTimelineStep(
                    decisionTitle,
                    label(Android254Strings.TalksYourTimelineDecisionAccepted),
                    StatusTimelineStepState.Done,
                )
            }

            is TalkSubmissionStatus.Declined -> {
                TalkTimelineStep(
                    decisionTitle,
                    label(Android254Strings.TalksYourTimelineDecisionDeclined),
                    StatusTimelineStepState.Done,
                )
            }

            else -> {
                TalkTimelineStep(
                    decisionTitle,
                    label(Android254Strings.TalksYourTimelineDecisionUpcoming),
                    StatusTimelineStepState.Upcoming,
                )
            }
        }
    val programmeTitle = label(Android254Strings.TalksYourTimelineProgramme)
    val programme =
        when (current) {
            is TalkSubmissionStatus.Accepted -> {
                when (val slot = current.slot) {
                    null -> {
                        TalkTimelineStep(
                            programmeTitle,
                            label(Android254Strings.TalksYourTimelineProgrammeFitting),
                            StatusTimelineStepState.Current,
                        )
                    }

                    else -> {
                        TalkTimelineStep(
                            programmeTitle,
                            MyTalkText.Verbatim(fullDate(slot.startsAt)),
                            StatusTimelineStepState.Done,
                        )
                    }
                }
            }

            is TalkSubmissionStatus.Declined -> {
                TalkTimelineStep(programmeTitle, null, StatusTimelineStepState.Closed)
            }

            else -> {
                TalkTimelineStep(
                    programmeTitle,
                    label(Android254Strings.TalksYourTimelineProgrammeUpcoming),
                    StatusTimelineStepState.Upcoming,
                )
            }
        }
    return listOf(submitted, call, review, decision, programme)
}

private const val EAST_AFRICA_OFFSET_MILLIS = 3 * 60 * 60 * 1000L
private const val DAY_MILLIS = 24 * 60 * 60 * 1000L

private fun fullDate(instant: Instant): String = "${callClosesLabel(instant)} ${yearOf(instant)}"

private fun yearOf(instant: Instant): Long {
    val z = (instant.toEpochMilliseconds() + EAST_AFRICA_OFFSET_MILLIS) / DAY_MILLIS + 719_468
    val era = z / 146_097
    val dayOfEra = z - era * 146_097
    val yearOfEra = (dayOfEra - dayOfEra / 1_460 + dayOfEra / 36_524 - dayOfEra / 146_096) / 365
    val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
    val monthIndex = (5 * dayOfYear + 2) / 153
    val yearStartsInMarch = (monthIndex / 10).coerceAtMost(1)
    return yearOfEra + era * 400 + yearStartsInMarch
}

private const val MINUTES_PER_HOUR = 60
private const val HALF_DAY_HOURS = 12
private const val MILLIS_PER_MINUTE = 60 * 1000L

internal fun slotLabel(startsAt: Instant): String {
    val minuteOfDay = ((startsAt.toEpochMilliseconds() + EAST_AFRICA_OFFSET_MILLIS) % DAY_MILLIS) / MILLIS_PER_MINUTE
    val hour24 = (minuteOfDay / MINUTES_PER_HOUR).toInt()
    val minute = (minuteOfDay % MINUTES_PER_HOUR).toInt()
    val hour12 =
        if (hour24 % HALF_DAY_HOURS == 0) {
            HALF_DAY_HOURS
        } else {
            hour24 % HALF_DAY_HOURS
        }
    val period =
        if (hour24 < HALF_DAY_HOURS) {
            "AM"
        } else {
            "PM"
        }
    return "${callClosesLabel(startsAt).uppercase()} · $hour12:${minute.toString().padStart(2, '0')} $period"
}
