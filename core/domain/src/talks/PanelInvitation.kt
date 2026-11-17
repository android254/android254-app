package ke.kotlinke.android254.core.domain.talks

import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.Topic
import kotlin.time.Instant

/**
 * An invitation the viewer has received to join a panel, with the rest of the panel for context.
 *
 * @property submissionId the panel submission the invitation is for.
 * @property title the panel's title.
 * @property format the kind of session, which is [TalkFormat.Panel] for an invitation.
 * @property topics the topics the panel covers.
 * @property invitedBy the member who sent the invitation.
 * @property expiresAt when the invitation runs out if the viewer hasn't answered.
 * @property myStatus where the viewer's own invitation stands.
 * @property myRole the part the viewer would play on the panel.
 * @property speakers everyone invited to the panel, the viewer included.
 */
data class PanelInvitation(
    val submissionId: TalkSubmissionId,
    val title: String,
    val format: TalkFormat,
    val topics: List<Topic>,
    val invitedBy: MemberSummary,
    val expiresAt: Instant,
    val myStatus: PanelInviteStatus,
    val myRole: PanelRole,
    val speakers: List<PanelSpeaker>,
)

/**
 * One member on a panel and where their invitation stands.
 *
 * @property member the member, shown as a summary.
 * @property role the part the member plays on the panel.
 * @property status where the member's invitation stands.
 */
data class PanelSpeaker(
    val member: MemberSummary,
    val role: PanelRole,
    val status: PanelInviteStatus,
)
