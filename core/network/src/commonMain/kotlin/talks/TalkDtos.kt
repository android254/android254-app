package ke.kotlinke.android254.core.network.talks

import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import kotlinx.datetime.YearMonth
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * A talk or panel a member submits to the community, from `docs/api/contract.md` → Talks and notifications → Models.
 * Returned by `GET /v1/me/talk-submissions` (inside the page), `GET` and `PUT` and `POST …/submit` on one submission.
 *
 * @property id the submission's ID, for example `tsb_01`. The app generates it for a new draft.
 * @property title the talk's title.
 * @property format whether the submission is a talk or a panel.
 * @property abstract the summary shown to the organisers.
 * @property outline the rough plan of the talk.
 * @property level the audience level, or null until the author picks one.
 * @property topicIds the IDs of the topics the talk covers.
 * @property priorSpeaking what the author has spoken about before.
 * @property isFirstTimeSpeaker whether this is the author's first talk.
 * @property materialLinks links to slides or other material.
 * @property panelists the panel invites on this submission. Empty for a talk.
 * @property ownRole the part the author plays on a panel, `PANELIST` by default.
 * @property preferredMonth the month the author would like to speak, or null for any month.
 * @property status where the submission stands.
 */
@Serializable
data class TalkSubmissionDto(
    val id: String,
    val title: String,
    val format: TalkFormat,
    val abstract: String,
    val outline: String,
    val level: TalkLevel?,
    val topicIds: List<String>,
    val priorSpeaking: String,
    val isFirstTimeSpeaker: Boolean,
    val materialLinks: List<String>,
    val panelists: List<PanelInviteDto>,
    val ownRole: PanelRoleDto,
    val preferredMonth: YearMonth? = null,
    val status: TalkSubmissionStatusDto,
)

@Serializable
data class TalkMonthsDto(
    val items: List<YearMonth>,
)

/** The kind of session a [TalkSubmissionDto] proposes. The names are the contract's values. */
@Serializable
enum class TalkFormat {
    LIGHTNING,
    FULL_SESSION,
    WORKSHOP,
    PANEL,
}

/** The part a member plays on a panel. The names are the contract's values. */
@Serializable
enum class PanelRoleDto {
    MODERATOR,
    PANELIST,
}

/** The audience level of a [TalkSubmissionDto]. The names are the contract's values. */
@Serializable
enum class TalkLevel {
    BEGINNER,
    INTERMEDIATE,
    ADVANCED,
}

/**
 * Where a [TalkSubmissionDto] stands. The `type` discriminator picks the case: `DRAFT` (with a [Draft.lastSavedAt]),
 * `SUBMITTED` (with a [Submitted.at] and an optional [Submitted.editedAt]), `ACCEPTED` (with a [Accepted.submittedAt] and an optional [Accepted.slot]) or `DECLINED` (with a [Declined.submittedAt]). The organisers set `ACCEPTED` and `DECLINED`.
 */
@Serializable
sealed interface TalkSubmissionStatusDto {
    /**
     * The submission is a draft the author can still edit.
     *
     * @property lastSavedAt when the draft was last saved.
     */
    @Serializable
    @SerialName("DRAFT")
    data class Draft(
        val lastSavedAt: Instant,
    ) : TalkSubmissionStatusDto

    /**
     * The author submitted the talk.
     *
     * @property at when the talk was submitted.
     * @property editedAt when the submitted talk was last changed, or null when it hasn't been.
     */
    @Serializable
    @SerialName("SUBMITTED")
    data class Submitted(
        val at: Instant,
        val editedAt: Instant? = null,
    ) : TalkSubmissionStatusDto

    /**
     * The organisers accepted the talk.
     *
     * @property submittedAt when the talk was submitted.
     * @property slot where and when the talk is scheduled, or null until the organisers place it.
     */
    @Serializable
    @SerialName("ACCEPTED")
    data class Accepted(
        val submittedAt: Instant,
        val slot: TalkSlotDto? = null,
    ) : TalkSubmissionStatusDto

    /**
     * The organisers declined the talk.
     *
     * @property submittedAt when the talk was submitted.
     */
    @Serializable
    @SerialName("DECLINED")
    data class Declined(
        val submittedAt: Instant,
    ) : TalkSubmissionStatusDto
}

@Serializable
data class TalkSlotDto(
    val eventId: String,
    val sessionId: String,
    val eventTitle: String,
    val startsAt: Instant,
    val venueName: String,
)

/**
 * An invite to join a panel, from `docs/api/contract.md` → Talks and notifications → Models. Nests the full [MemberDto].
 * Returned in the `panelists` of a [TalkSubmissionDto] and by `POST …/panelists`.
 *
 * @property member the invited member's full profile.
 * @property role the part the invited member plays on the panel.
 * @property expiresAt when the invite runs out if it isn't answered.
 * @property status where the invite stands.
 */
@Serializable
data class PanelInviteDto(
    val member: MemberDto,
    val role: PanelRoleDto,
    val expiresAt: Instant,
    val status: PanelInviteStatus,
)

/**
 * The viewer's own invitation to a panel, from `docs/api/contract.md` → Talks and notifications → Models. Returned by
 * `GET /v1/me/panel-invites/{submissionId}` and by `POST …/response`. Nests [MemberSummaryDto] values.
 *
 * @property submissionId the panel submission the invitation is for.
 * @property title the panel's title.
 * @property format the kind of session, `PANEL` for an invitation.
 * @property topicIds the IDs of the topics the panel covers.
 * @property invitedBy the member who sent the invitation.
 * @property expiresAt when the invitation runs out if the viewer hasn't answered.
 * @property myStatus where the viewer's own invitation stands.
 * @property myRole the part the viewer would play on the panel.
 * @property speakers everyone on the panel, the submitter first.
 */
@Serializable
data class PanelInvitationDto(
    val submissionId: String,
    val title: String,
    val format: TalkFormat,
    val topicIds: List<String>,
    val invitedBy: MemberSummaryDto,
    val expiresAt: Instant,
    val myStatus: PanelInviteStatus,
    val myRole: PanelRoleDto,
    val speakers: List<PanelSpeakerDto>,
)

/**
 * One member on a panel and where their invitation stands, as in [PanelInvitationDto.speakers].
 *
 * @property member the member, as a summary.
 * @property role the part the member plays on the panel.
 * @property status where the member's invitation stands.
 */
@Serializable
data class PanelSpeakerDto(
    val member: MemberSummaryDto,
    val role: PanelRoleDto,
    val status: PanelInviteStatus,
)

/** Where a [PanelInviteDto] stands. The names are the contract's values. */
@Serializable
enum class PanelInviteStatus {
    PENDING,
    ACCEPTED,
    DECLINED,
    EXPIRED,
}

/**
 * The body of `POST /v1/me/talk-submissions/{id}/panelists`: the member to invite, by ID only.
 *
 * @property memberId the ID of the member to invite, for example `mem_07`.
 * @property role the part the invited member will play, `MODERATOR` or `PANELIST`.
 */
@Serializable
data class InvitePanelistRequestDto(
    val memberId: String,
    val role: PanelRoleDto,
)

/**
 * The body of `POST /v1/me/panel-invites/{submissionId}/response`.
 *
 * @property accept true to join the panel, false to decline it.
 */
@Serializable
data class RespondToPanelInviteRequestDto(
    val accept: Boolean,
)
