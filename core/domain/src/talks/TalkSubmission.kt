package ke.kotlinke.android254.core.domain.talks

import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.Topic
import kotlin.time.Instant

/**
 * A talk or panel a member proposes to give at a meetup.
 *
 * @property id the submission's identifier.
 * @property title the proposed title. Blank while the draft has none.
 * @property format whether this is a single talk or a panel.
 * @property abstract the summary shown to organisers and attendees. Blank while the draft has none.
 * @property outline how the talk or panel is structured. Blank while the draft has none.
 * @property level the audience level the talk is pitched at. Null in a draft until the author picks one, and
 *   [missingFields] reports [TalkField.Level] while it is null.
 * @property topics the topics the talk covers, in full because the form edits them. Empty while the draft has none.
 * @property priorSpeaking what the author has spoken about before, or blank when nothing.
 * @property isFirstTimeSpeaker whether the author has never spoken at a meetup.
 * @property materialLinks links to slides or other material, in the order the author added them.
 * @property panelists the members invited to a panel. Empty for a single talk.
 * @property status where the submission is in its life cycle.
 * @property sync whether the latest change has reached the server. [SyncStatus.Pending] while a queued change waits to be
 *   sent, and [SyncStatus.Failed] when the server rejected a queued change. Defaults to [SyncStatus.Synced].
 */
data class TalkSubmission(
    val id: TalkSubmissionId,
    val title: String,
    val format: TalkFormat,
    val abstract: String,
    val outline: String,
    val level: TalkLevel?,
    val topics: List<Topic>,
    val priorSpeaking: String,
    val isFirstTimeSpeaker: Boolean,
    val materialLinks: List<String>,
    val panelists: List<PanelInvite>,
    val status: TalkSubmissionStatus,
    val sync: SyncStatus = SyncStatus.Synced,
) {
    /**
     * The fields that must be filled in before this submission can be submitted.
     * A blank string counts as missing. A [TalkFormat.Panel] also needs at least one panelist.
     *
     * @return the missing fields, in the order they appear in [TalkField]; empty when the submission is complete.
     */
    fun missingFields(): Set<TalkField> =
        buildSet {
            if (title.isBlank()) {
                add(TalkField.Title)
            }
            if (abstract.isBlank()) {
                add(TalkField.Abstract)
            }
            if (outline.isBlank()) {
                add(TalkField.Outline)
            }
            if (level == null) {
                add(TalkField.Level)
            }
            if (topics.isEmpty()) {
                add(TalkField.Topics)
            }
            if (format == TalkFormat.Panel && panelists.isEmpty()) {
                add(TalkField.Panelists)
            }
        }
}

/** The kind of a [TalkSubmission]. */
enum class TalkFormat {
    /** A single speaker presenting. */
    Talk,

    /** Several speakers discussing a subject. */
    Panel,
}

/** The audience level a [TalkSubmission] is pitched at. */
enum class TalkLevel {
    /** For people new to the subject. */
    Beginner,

    /** For people with some experience. */
    Intermediate,

    /** For people with deep experience. */
    Advanced,
}

/** A field of a [TalkSubmission] that must be filled in before it can be submitted. */
enum class TalkField {
    /** The title. */
    Title,

    /** The abstract. */
    Abstract,

    /** The outline. */
    Outline,

    /** The audience level. */
    Level,

    /** At least one topic. */
    Topics,

    /** At least one panelist, for a panel. */
    Panelists,
}

/**
 * An invitation to a member to join a panel.
 *
 * @property member the invited member, shown as a summary.
 * @property status where the invitation stands.
 * @property sync whether the invite has reached the server. [SyncStatus.Pending] while the invite is queued, and
 *   [SyncStatus.Failed] when the server rejected it. Defaults to [SyncStatus.Synced].
 */
data class PanelInvite(
    val member: MemberSummary,
    val status: PanelInviteStatus,
    val sync: SyncStatus = SyncStatus.Synced,
)

/** Where a [PanelInvite] stands. */
enum class PanelInviteStatus {
    /** The member has not answered yet. */
    Pending,

    /** The member has joined the panel. */
    Accepted,

    /** The member has turned the invitation down. */
    Declined,

    /** The invitation ran out before the member answered. */
    Expired,
}

/** Where a [TalkSubmission] is in its life cycle. */
sealed interface TalkSubmissionStatus {
    /**
     * The author is still working on the submission.
     *
     * @property lastSavedAt when the draft was last saved.
     */
    data class Draft(
        val lastSavedAt: Instant,
    ) : TalkSubmissionStatus

    /**
     * The author has submitted the talk for review.
     *
     * @property at when the submission was sent.
     */
    data class Submitted(
        val at: Instant,
    ) : TalkSubmissionStatus

    /** The organisers have accepted the talk. */
    data object Accepted : TalkSubmissionStatus

    /** The organisers have declined the talk. */
    data object Declined : TalkSubmissionStatus
}
