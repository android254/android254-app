package ke.kotlinke.android254.core.domain.talks

/**
 * What the viewer gets when they start a submission: the draft to continue, and whether they have spoken before.
 *
 * @property draft the newest draft, or a new draft prefilled from the viewer's latest submission.
 * @property isReturningSpeaker true when the viewer has any submission that is not a draft.
 */
data class SubmissionStart(
    val draft: TalkSubmission,
    val isReturningSpeaker: Boolean,
)
