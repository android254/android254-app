package ke.kotlinke.android254.core.data.talks

import ke.kotlinke.android254.core.data.people.MemberGraph
import ke.kotlinke.android254.core.data.people.toDomain
import ke.kotlinke.android254.core.data.people.toEntities
import ke.kotlinke.android254.core.data.people.toSummaryEntity
import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.talks.PanelInvitation
import ke.kotlinke.android254.core.domain.talks.PanelInvite
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.domain.talks.PanelSpeaker
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkLevel
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.domain.talks.models.TalkSlotDomain
import ke.kotlinke.android254.core.local.events.MemberSummaryEntity
import ke.kotlinke.android254.core.local.people.TopicEntity
import ke.kotlinke.android254.core.local.talks.PanelistEntity
import ke.kotlinke.android254.core.local.talks.PanelistWithMember
import ke.kotlinke.android254.core.local.talks.TalkSubmissionEntity
import ke.kotlinke.android254.core.local.talks.TalkSubmissionGraph
import ke.kotlinke.android254.core.local.talks.TalkSubmissionWithRelations
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import ke.kotlinke.android254.core.network.talks.PanelInvitationDto
import ke.kotlinke.android254.core.network.talks.PanelRoleDto
import ke.kotlinke.android254.core.network.talks.PanelSpeakerDto
import ke.kotlinke.android254.core.network.talks.TalkSlotDto
import ke.kotlinke.android254.core.network.talks.TalkSubmissionDto
import ke.kotlinke.android254.core.network.talks.TalkSubmissionStatusDto
import kotlinx.datetime.YearMonth
import kotlin.time.Instant
import ke.kotlinke.android254.core.network.talks.PanelInviteStatus as PanelInviteStatusDto
import ke.kotlinke.android254.core.network.talks.TalkFormat as TalkFormatDto
import ke.kotlinke.android254.core.network.talks.TalkLevel as TalkLevelDto

// DTO → rows.

/**
 * The rows one talk payload is stored as: the submission graph, plus the panel members' profile rows and summaries. The
 * members are written with the submission, so each panelist row has a summary to join.
 *
 * @property graph the submission, its topic links and its panelist rows.
 * @property members the profile rows of each panelist, in panelist order.
 * @property summaries the summary of each panelist, in panelist order.
 */
internal data class TalkSubmissionRows(
    val graph: TalkSubmissionGraph,
    val members: List<MemberGraph>,
    val summaries: List<MemberSummaryEntity>,
)

/**
 * Maps a talk submission payload to the rows it is stored as. The row is synced, with no queued operation. [position] is
 * the submission's index in the author's list, which the caller works out. Enums are stored by their domain names.
 */
internal fun TalkSubmissionDto.toEntities(position: Int): TalkSubmissionRows {
    val statusType = status.toStatusName()
    val entity =
        TalkSubmissionEntity(
            id = id,
            title = title,
            format = format.toDomain().name,
            abstractText = abstract,
            outline = outline,
            level = level?.toDomain()?.name,
            priorSpeaking = priorSpeaking,
            isFirstTimeSpeaker = isFirstTimeSpeaker,
            materialLinks = materialLinks.joinToString(separator = LINK_SEPARATOR),
            ownRole = ownRole.toDomain().name,
            preferredMonth = preferredMonth?.toString(),
            statusType = statusType,
            statusAt = status.statusAt(),
            editedAt = (status as? TalkSubmissionStatusDto.Submitted)?.editedAt,
            slotEventId = status.slot()?.eventId,
            slotSessionId = status.slot()?.sessionId,
            slotEventTitle = status.slot()?.eventTitle,
            slotStartsAt = status.slot()?.startsAt,
            slotVenueName = status.slot()?.venueName,
            synced = true,
            pendingOp = null,
            idempotencyKey = null,
            failedErrorType = null,
            failedErrorField = null,
            failedErrorMessage = null,
            lastSyncedStatusType = statusType,
            lastSyncedStatusAt = status.statusAt(),
            position = position,
        )
    val panelistRows =
        panelists.mapIndexed { index, invite ->
            PanelistEntity(
                submissionId = id,
                memberId = invite.member.id,
                role = invite.role.toDomain().name,
                status = invite.status.toDomain().name,
                expiresAt = invite.expiresAt,
                position = index,
                pendingInviteKey = null,
                failedErrorType = null,
                failedErrorField = null,
                failedErrorMessage = null,
            )
        }
    return TalkSubmissionRows(
        graph = TalkSubmissionGraph(submission = entity, topicIds = topicIds, panelists = panelistRows),
        members = panelists.map { invite -> invite.member.toEntities() },
        summaries = panelists.map { invite -> invite.member.toSummaryEntity() },
    )
}

// Rows → domain.

/**
 * Maps a submission read with its topics and panelists to the domain [TalkSubmission]. [topics] holds the cached topics by
 * ID. A topic that isn't cached is left out, as it is for member profiles.
 */
internal fun TalkSubmissionWithRelations.toDomain(topics: Map<String, TopicEntity>): TalkSubmission =
    TalkSubmission(
        id = TalkSubmissionId(submission.id),
        title = submission.title,
        format = TalkFormat.valueOf(submission.format),
        abstract = submission.abstractText,
        outline = submission.outline,
        level = submission.level?.let { TalkLevel.valueOf(it) },
        topics = topicIds.mapNotNull { topics[it]?.toDomain() },
        priorSpeaking = submission.priorSpeaking,
        isFirstTimeSpeaker = submission.isFirstTimeSpeaker,
        materialLinks = submission.materialLinks.toLinks(),
        panelists = panelists.map { it.toDomain() },
        ownRole = PanelRole.valueOf(submission.ownRole),
        preferredMonth = submission.preferredMonth?.let(YearMonth::parse),
        status = toStatus(),
        sync = toSyncStatus(),
    )

/**
 * Maps a panelist row with its member's summary to the domain [PanelInvite]. A stored failure wins, so an invite the server
 * rejected shows [SyncStatus.Failed]. Otherwise an invite still queued with a key shows [SyncStatus.Pending], and any other
 * invite is [SyncStatus.Synced].
 */
internal fun PanelistWithMember.toDomain(): PanelInvite =
    PanelInvite(
        member = member.toDomain(),
        status = PanelInviteStatus.valueOf(panelist.status),
        role = PanelRole.valueOf(panelist.role),
        expiresAt = panelist.expiresAt ?: UNDATED_INVITE_EXPIRY,
        sync = toSyncStatus(),
    )

/** The invite's sync state from its failure columns and queued key. */
private fun PanelistWithMember.toSyncStatus(): SyncStatus {
    val type = panelist.failedErrorType
    if (type != null) {
        val columns = FailedErrorColumns(type, panelist.failedErrorField, panelist.failedErrorMessage)
        return SyncStatus.Failed(columns.toDomainError())
    }
    return if (panelist.pendingInviteKey != null) {
        SyncStatus.Pending
    } else {
        SyncStatus.Synced
    }
}

/** The submission's life-cycle status, rebuilt from its flattened columns. */
private fun TalkSubmissionWithRelations.toStatus(): TalkSubmissionStatus {
    val at = submission.statusAt
    return when (submission.statusType) {
        STATUS_DRAFT -> {
            TalkSubmissionStatus.Draft(lastSavedAt = checkNotNull(at) { "A draft has no lastSavedAt" })
        }

        STATUS_SUBMITTED -> {
            TalkSubmissionStatus.Submitted(
                at = checkNotNull(at) { "A submission has no time" },
                editedAt = submission.editedAt,
            )
        }

        STATUS_ACCEPTED -> {
            TalkSubmissionStatus.Accepted(
                submittedAt = checkNotNull(at) { "An accepted talk has no submission time" },
                slot = submission.toSlot(),
            )
        }

        STATUS_DECLINED -> {
            TalkSubmissionStatus.Declined(submittedAt = checkNotNull(at) { "A declined talk has no submission time" })
        }

        else -> {
            error("Unknown talk status ${submission.statusType}")
        }
    }
}

private fun TalkSubmissionEntity.toSlot(): TalkSlotDomain? {
    val eventId = slotEventId ?: return null
    return TalkSlotDomain(
        eventId = EventId(eventId),
        sessionId = SessionId(checkNotNull(slotSessionId) { "A slot has no session" }),
        eventTitle = checkNotNull(slotEventTitle) { "A slot has no event title" },
        startsAt = checkNotNull(slotStartsAt) { "A slot has no start" },
        venueName = checkNotNull(slotVenueName) { "A slot has no venue" },
    )
}

/**
 * The submission's sync state. A stored failure wins, so a queued change the server rejected shows [SyncStatus.Failed].
 * Otherwise the row is [SyncStatus.Synced] or [SyncStatus.Pending] by its `synced` flag.
 */
private fun TalkSubmissionWithRelations.toSyncStatus(): SyncStatus {
    val type = submission.failedErrorType
    if (type != null) {
        val columns = FailedErrorColumns(type, submission.failedErrorField, submission.failedErrorMessage)
        return SyncStatus.Failed(columns.toDomainError())
    }
    return if (submission.synced) {
        SyncStatus.Synced
    } else {
        SyncStatus.Pending
    }
}

// Domain → DTO.

/**
 * Maps the domain submission to the `PUT /v1/me/talk-submissions/{id}` body, with status `DRAFT` or the status it has.
 *
 * Panelists are sent empty. The contract's request examples carry `"panelists": []`, invitations go through their own
 * endpoint, and a domain panelist holds only a [ke.kotlinke.android254.core.domain.people.MemberSummary], not the full
 * member the DTO needs.
 */
internal fun TalkSubmission.toDto(): TalkSubmissionDto =
    TalkSubmissionDto(
        id = id.value,
        title = title,
        format = format.toDto(),
        abstract = abstract,
        outline = outline,
        level = level?.toDto(),
        topicIds = topics.map { it.id.value },
        priorSpeaking = priorSpeaking,
        isFirstTimeSpeaker = isFirstTimeSpeaker,
        materialLinks = materialLinks,
        panelists = emptyList(),
        ownRole = ownRole.toDto(),
        preferredMonth = preferredMonth,
        status = status.toDto(),
    )

/**
 * Maps a draft the app is saving to the rows it is stored as. The row is a `Draft` saved at [savedAt], unsynced, with the
 * pending operation `SAVE` and no failure. [position] is the row's place in the list and [stored] is the row already
 * cached, or null for a new draft. The cached panelists are kept, since a draft save doesn't change them.
 */
internal fun TalkSubmission.toLocalDraftRow(
    position: Int,
    stored: TalkSubmissionWithRelations?,
    savedAt: Instant,
): TalkSubmissionGraph =
    TalkSubmissionGraph(
        submission =
            TalkSubmissionEntity(
                id = id.value,
                title = title,
                format = format.name,
                abstractText = abstract,
                outline = outline,
                level = level?.name,
                priorSpeaking = priorSpeaking,
                isFirstTimeSpeaker = isFirstTimeSpeaker,
                materialLinks = materialLinks.joinToString(separator = LINK_SEPARATOR),
                ownRole = ownRole.name,
                preferredMonth = preferredMonth?.toString(),
                statusType = STATUS_DRAFT,
                statusAt = savedAt,
                synced = false,
                pendingOp = PENDING_SAVE,
                idempotencyKey = null,
                failedErrorType = null,
                failedErrorField = null,
                failedErrorMessage = null,
                lastSyncedStatusType = stored?.submission?.lastSyncedStatusType,
                lastSyncedStatusAt = stored?.submission?.lastSyncedStatusAt,
                position = position,
            ),
        topicIds = topics.map { it.id.value },
        panelists = stored?.panelists?.map { it.panelist } ?: emptyList(),
    )

internal fun TalkSubmission.toLocalEditRow(
    stored: TalkSubmissionWithRelations,
    editedAt: Instant,
): TalkSubmissionGraph =
    TalkSubmissionGraph(
        submission =
            stored.submission.copy(
                title = title,
                format = format.name,
                abstractText = abstract,
                outline = outline,
                level = level?.name,
                priorSpeaking = priorSpeaking,
                isFirstTimeSpeaker = isFirstTimeSpeaker,
                materialLinks = materialLinks.joinToString(separator = LINK_SEPARATOR),
                preferredMonth = preferredMonth?.toString(),
                editedAt = editedAt,
                synced = false,
                pendingOp = PENDING_EDIT,
                idempotencyKey = null,
                failedErrorType = null,
                failedErrorField = null,
                failedErrorMessage = null,
            ),
        topicIds = topics.map { it.id.value },
        panelists = stored.panelists.map { it.panelist },
    )

// Failed sync errors.

/**
 * A [DomainError] flattened into the `failedError*` columns: [type] is the case name, [field] is set for `Validation`, and
 * [message] is the reason for `Validation` and `Conflict`, or the message of `Unknown`.
 */
internal data class FailedErrorColumns(
    val type: String,
    val field: String?,
    val message: String?,
)

/** Flattens the error into the columns that store a failed queued change. */
internal fun DomainError.toColumns(): FailedErrorColumns =
    when (this) {
        DomainError.Network -> FailedErrorColumns(ERROR_NETWORK, null, null)
        DomainError.Unauthorized -> FailedErrorColumns(ERROR_UNAUTHORIZED, null, null)
        DomainError.Forbidden -> FailedErrorColumns(ERROR_FORBIDDEN, null, null)
        DomainError.NotFound -> FailedErrorColumns(ERROR_NOT_FOUND, null, null)
        is DomainError.Conflict -> FailedErrorColumns(ERROR_CONFLICT, null, reason)
        is DomainError.Validation -> FailedErrorColumns(ERROR_VALIDATION, field, reason)
        is DomainError.Unknown -> FailedErrorColumns(ERROR_UNKNOWN, null, message)
    }

/** Rebuilds the [DomainError] from its columns. An unrecognised type becomes `Unknown` with no message. */
internal fun FailedErrorColumns.toDomainError(): DomainError =
    when (type) {
        ERROR_NETWORK -> DomainError.Network
        ERROR_UNAUTHORIZED -> DomainError.Unauthorized
        ERROR_FORBIDDEN -> DomainError.Forbidden
        ERROR_NOT_FOUND -> DomainError.NotFound
        ERROR_CONFLICT -> DomainError.Conflict(message)
        ERROR_VALIDATION -> DomainError.Validation(field, message ?: "")
        else -> DomainError.Unknown(message)
    }

// Enum and status helpers.

private fun TalkSubmissionStatusDto.toStatusName(): String =
    when (this) {
        is TalkSubmissionStatusDto.Draft -> STATUS_DRAFT
        is TalkSubmissionStatusDto.Submitted -> STATUS_SUBMITTED
        is TalkSubmissionStatusDto.Accepted -> STATUS_ACCEPTED
        is TalkSubmissionStatusDto.Declined -> STATUS_DECLINED
    }

private fun TalkSubmissionStatusDto.statusAt(): Instant? =
    when (this) {
        is TalkSubmissionStatusDto.Draft -> lastSavedAt
        is TalkSubmissionStatusDto.Submitted -> at
        is TalkSubmissionStatusDto.Accepted -> submittedAt
        is TalkSubmissionStatusDto.Declined -> submittedAt
    }

private fun TalkSubmissionStatusDto.slot(): TalkSlotDto? = (this as? TalkSubmissionStatusDto.Accepted)?.slot

private fun TalkSubmissionStatus.toDto(): TalkSubmissionStatusDto =
    when (this) {
        is TalkSubmissionStatus.Draft -> TalkSubmissionStatusDto.Draft(lastSavedAt)
        is TalkSubmissionStatus.Submitted -> TalkSubmissionStatusDto.Submitted(at, editedAt)
        is TalkSubmissionStatus.Accepted -> TalkSubmissionStatusDto.Accepted(submittedAt, slot?.toDto())
        is TalkSubmissionStatus.Declined -> TalkSubmissionStatusDto.Declined(submittedAt)
    }

private fun TalkSlotDomain.toDto(): TalkSlotDto = TalkSlotDto(eventId = eventId.value, sessionId = sessionId.value, eventTitle = eventTitle, startsAt = startsAt, venueName = venueName)

private fun TalkFormatDto.toDomain(): TalkFormat =
    when (this) {
        TalkFormatDto.LIGHTNING -> TalkFormat.Lightning
        TalkFormatDto.FULL_SESSION -> TalkFormat.FullSession
        TalkFormatDto.WORKSHOP -> TalkFormat.Workshop
        TalkFormatDto.PANEL -> TalkFormat.Panel
    }

private fun TalkFormat.toDto(): TalkFormatDto =
    when (this) {
        TalkFormat.Lightning -> TalkFormatDto.LIGHTNING
        TalkFormat.FullSession -> TalkFormatDto.FULL_SESSION
        TalkFormat.Workshop -> TalkFormatDto.WORKSHOP
        TalkFormat.Panel -> TalkFormatDto.PANEL
    }

/** Maps the domain panel role to its DTO value. */
internal fun PanelRole.toDto(): PanelRoleDto =
    when (this) {
        PanelRole.Moderator -> PanelRoleDto.MODERATOR
        PanelRole.Panelist -> PanelRoleDto.PANELIST
    }

private fun TalkLevelDto.toDomain(): TalkLevel =
    when (this) {
        TalkLevelDto.BEGINNER -> TalkLevel.Beginner
        TalkLevelDto.INTERMEDIATE -> TalkLevel.Intermediate
        TalkLevelDto.ADVANCED -> TalkLevel.Advanced
    }

private fun TalkLevel.toDto(): TalkLevelDto =
    when (this) {
        TalkLevel.Beginner -> TalkLevelDto.BEGINNER
        TalkLevel.Intermediate -> TalkLevelDto.INTERMEDIATE
        TalkLevel.Advanced -> TalkLevelDto.ADVANCED
    }

/** Maps the DTO panel role to the domain role. */
internal fun PanelRoleDto.toDomain(): PanelRole =
    when (this) {
        PanelRoleDto.MODERATOR -> PanelRole.Moderator
        PanelRoleDto.PANELIST -> PanelRole.Panelist
    }

/**
 * Maps the viewer's invitation to the domain [PanelInvitation]. [topics] holds the cached topics by ID; a topic that isn't
 * cached is left out, as it is for submissions.
 */
internal fun PanelInvitationDto.toDomain(topics: Map<String, TopicEntity>): PanelInvitation =
    PanelInvitation(
        submissionId = TalkSubmissionId(submissionId),
        title = title,
        format = format.toDomain(),
        topics = topicIds.mapNotNull { topics[it]?.toDomain() },
        invitedBy = invitedBy.toDomain(),
        expiresAt = expiresAt,
        myStatus = myStatus.toDomain(),
        myRole = myRole.toDomain(),
        speakers = speakers.map { it.toDomain() },
    )

private fun PanelSpeakerDto.toDomain(): PanelSpeaker = PanelSpeaker(member = member.toDomain(), role = role.toDomain(), status = status.toDomain())

/** Maps a member's preview from a payload to the domain [MemberSummary]. */
internal fun MemberSummaryDto.toDomain(): MemberSummary = MemberSummary(id = MemberId(id), displayName = displayName, githubHandle = githubHandle, avatarUrl = avatarUrl, tags = tags.map { it.toDomain() })

internal fun PanelInviteStatusDto.toDomain(): PanelInviteStatus =
    when (this) {
        PanelInviteStatusDto.PENDING -> PanelInviteStatus.Pending
        PanelInviteStatusDto.ACCEPTED -> PanelInviteStatus.Accepted
        PanelInviteStatusDto.DECLINED -> PanelInviteStatus.Declined
        PanelInviteStatusDto.EXPIRED -> PanelInviteStatus.Expired
    }

/** Splits the stored text back into links. A blank value means no links. */
private fun String.toLinks(): List<String> =
    if (isBlank()) {
        emptyList()
    } else {
        split(LINK_SEPARATOR)
    }

private const val LINK_SEPARATOR = "\n"

/**
 * The expiry of an invite the server hasn't dated yet: an invite queued on this device and not yet sent. The domain
 * `expiresAt` isn't nullable, and a far-future date keeps such an invite from reading as already expired.
 */
internal val UNDATED_INVITE_EXPIRY: Instant = Instant.fromEpochSeconds(UNDATED_INVITE_EXPIRY_EPOCH_SECONDS)
private const val UNDATED_INVITE_EXPIRY_EPOCH_SECONDS = 253_402_300_799L // 9999-12-31T23:59:59Z
internal const val STATUS_DRAFT = "Draft"
internal const val STATUS_SUBMITTED = "Submitted"
private const val STATUS_ACCEPTED = "Accepted"
private const val STATUS_DECLINED = "Declined"
internal const val PENDING_SAVE = "SAVE"
internal const val PENDING_SUBMIT = "SUBMIT"

internal const val PENDING_EDIT = "EDIT"

/** A submit queued after an unsynced save, so the save is sent first when the submit is re-sent. */
internal const val PENDING_SAVE_THEN_SUBMIT = "SAVE_SUBMIT"
private const val ERROR_NETWORK = "Network"
private const val ERROR_UNAUTHORIZED = "Unauthorized"
private const val ERROR_FORBIDDEN = "Forbidden"
private const val ERROR_NOT_FOUND = "NotFound"
private const val ERROR_CONFLICT = "Conflict"
private const val ERROR_VALIDATION = "Validation"
private const val ERROR_UNKNOWN = "Unknown"
