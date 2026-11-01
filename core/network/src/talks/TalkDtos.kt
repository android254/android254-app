package ke.kotlinke.android254.core.network.talks

import ke.kotlinke.android254.core.network.people.MemberDto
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
    val status: TalkSubmissionStatusDto,
)

/** The kind of session a [TalkSubmissionDto] proposes. The names are the contract's values. */
@Serializable
enum class TalkFormat {
    TALK,
    PANEL,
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
 * `SUBMITTED` (with a [Submitted.at]), `ACCEPTED` or `DECLINED`. The organisers set `ACCEPTED` and `DECLINED`.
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
     */
    @Serializable
    @SerialName("SUBMITTED")
    data class Submitted(
        val at: Instant,
    ) : TalkSubmissionStatusDto

    /** The organisers accepted the talk. */
    @Serializable
    @SerialName("ACCEPTED")
    data object Accepted : TalkSubmissionStatusDto

    /** The organisers declined the talk. */
    @Serializable
    @SerialName("DECLINED")
    data object Declined : TalkSubmissionStatusDto
}

/**
 * An invite to join a panel, from `docs/api/contract.md` → Talks and notifications → Models. Nests the full [MemberDto].
 * Returned in the `panelists` of a [TalkSubmissionDto] and by `POST …/panelists`.
 *
 * @property member the invited member's full profile.
 * @property status where the invite stands.
 */
@Serializable
data class PanelInviteDto(
    val member: MemberDto,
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
 */
@Serializable
data class InvitePanelistRequestDto(
    val memberId: String,
)
