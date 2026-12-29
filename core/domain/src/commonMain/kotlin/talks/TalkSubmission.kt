package ke.kotlinke.android254.core.domain.talks

import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.talks.models.TalkSlotDomain
import kotlinx.datetime.YearMonth
import kotlin.time.Instant

/**
 * A talk or panel a member proposes to give at a meetup.
 *
 * @property id the submission's identifier.
 * @property title the proposed title. Blank while the draft has none.
 * @property format the kind of session proposed, which sets its length.
 * @property abstract the summary shown to organisers and attendees. Blank while the draft has none.
 * @property outline how the talk or panel is structured. Blank while the draft has none.
 * @property level the audience level the talk is pitched at. Null in a draft until the author picks one, and
 *   [missingFields] reports [TalkField.Level] while it is null.
 * @property topics the topics the talk covers, in full because the form edits them. Empty while the draft has none.
 * @property priorSpeaking what the author has spoken about before, or blank when nothing.
 * @property isFirstTimeSpeaker whether the author has never spoken at a meetup.
 * @property materialLinks links to slides or other material, in the order the author added them.
 * @property panelists the members invited to a panel. Empty for a single talk.
 * @property ownRole the part the author plays on a panel. Defaults to [PanelRole.Panelist].
 * @property preferredMonth the month the author would like to speak, or null for any month.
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
    val ownRole: PanelRole = PanelRole.Panelist,
    val preferredMonth: YearMonth? = null,
    val status: TalkSubmissionStatus,
    val sync: SyncStatus = SyncStatus.Synced,
) {
    /**
     * The fields that must be filled in before this submission can be submitted.
     * A blank string counts as missing. A [TalkFormat.Panel] also needs two to four active panelists (see [PanelInvite]
     * for what counts as active) and exactly one moderator, who is either the author or an active panelist.
     * Other formats never report [TalkField.Panelists] or [TalkField.Moderator].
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
            if (format == TalkFormat.Panel) {
                val active = panelists.filter { it.isActive() }
                if (active.size !in MIN_PANELISTS..MAX_PANELISTS) {
                    add(TalkField.Panelists)
                }
                val moderators = (active.map { it.role } + ownRole).count { it == PanelRole.Moderator }
                if (moderators != 1) {
                    add(TalkField.Moderator)
                }
            }
        }

    private fun PanelInvite.isActive(): Boolean = status == PanelInviteStatus.Pending || status == PanelInviteStatus.Accepted

    private companion object {
        /** The fewest active panelists a panel may have. */
        const val MIN_PANELISTS = 2

        /** The most active panelists a panel may have. */
        const val MAX_PANELISTS = 4
    }
}

/** The kind of a [TalkSubmission], which sets how long the session runs. */
enum class TalkFormat(
    /** How long the session runs, in minutes. */
    val minutes: Int,
) {
    /** A short talk of 15 minutes. */
    Lightning(15),

    /** A full talk of 35 minutes. */
    FullSession(35),

    /** A hands-on workshop of 60 minutes. */
    Workshop(60),

    /** Several speakers discussing a subject, for 45 minutes. */
    Panel(45),
}

/** The part a person plays on a panel. */
enum class PanelRole {
    /** Runs the panel. A panel has exactly one moderator. */
    Moderator,

    /** Speaks on the panel. */
    Panelist,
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

/** A field of a [TalkSubmission] that can stop it from being submitted. All but [PreferredMonth] must be filled in. */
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

    /** Two to four active panelists, for a panel. */
    Panelists,

    /** Exactly one moderator, the author or an active panelist, for a panel. */
    Moderator,

    PreferredMonth,
}

/**
 * An invitation to a member to join a panel.
 *
 * @property member the invited member, shown as a summary.
 * @property status where the invitation stands. [PanelInviteStatus.Pending] and [PanelInviteStatus.Accepted] are active.
 * @property role the part the invited member would play on the panel.
 * @property expiresAt when the invitation runs out if the member hasn't answered. Set by the server.
 * @property sync whether the invite has reached the server. [SyncStatus.Pending] while the invite is queued, and
 *   [SyncStatus.Failed] when the server rejected it. Defaults to [SyncStatus.Synced].
 */
data class PanelInvite(
    val member: MemberSummary,
    val status: PanelInviteStatus,
    val role: PanelRole,
    val expiresAt: Instant,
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
     * @property editedAt when the author last changed the submitted talk, or null when it hasn't been changed.
     */
    data class Submitted(
        val at: Instant,
        val editedAt: Instant? = null,
    ) : TalkSubmissionStatus

    /**
     * The organisers have accepted the talk.
     *
     * @property submittedAt when the submission was sent.
     * @property slot where and when the talk is scheduled, or null until the organisers place it.
     */
    data class Accepted(
        val submittedAt: Instant,
        val slot: TalkSlotDomain? = null,
    ) : TalkSubmissionStatus

    /**
     * The organisers have declined the talk.
     *
     * @property submittedAt when the submission was sent.
     */
    data class Declined(
        val submittedAt: Instant,
    ) : TalkSubmissionStatus
}
