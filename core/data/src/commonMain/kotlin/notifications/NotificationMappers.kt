package ke.kotlinke.android254.core.data.notifications

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.NotificationId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.notifications.Notification
import ke.kotlinke.android254.core.domain.notifications.NotificationTarget
import ke.kotlinke.android254.core.domain.notifications.NotificationType
import ke.kotlinke.android254.core.domain.notifications.models.NotificationCategoryDomain
import ke.kotlinke.android254.core.domain.notifications.models.NotificationSettingsDomain
import ke.kotlinke.android254.core.domain.notifications.models.category
import ke.kotlinke.android254.core.local.notifications.NotificationEntity
import ke.kotlinke.android254.core.network.notifications.NotificationDto
import ke.kotlinke.android254.core.network.notifications.NotificationTargetDto
import ke.kotlinke.android254.core.network.notifications.models.NotificationSettingsDto
import ke.kotlinke.android254.core.network.notifications.NotificationType as NotificationTypeDto

// DTO → entity.

/**
 * Maps a notification payload to the row it is stored as. The type is stored as the domain's name, and the target is
 * flattened into its kind and identifiers.
 */
internal fun NotificationDto.toEntity(): NotificationEntity {
    val (targetType, targetId, targetEventId) = target.toColumns()
    return NotificationEntity(
        id = id,
        type = type.toDomain().name,
        title = title,
        body = body,
        createdAt = createdAt,
        isRead = isRead,
        targetType = targetType,
        targetId = targetId,
        targetEventId = targetEventId,
    )
}

/** Splits a target into the stored kind, its identifier and, for a session, the event it belongs to. */
private fun NotificationTargetDto.toColumns(): Triple<String, String?, String?> =
    when (this) {
        is NotificationTargetDto.Event -> Triple("Event", id, null)
        is NotificationTargetDto.Session -> Triple("Session", sessionId, eventId)
        is NotificationTargetDto.TalkSubmission -> Triple("TalkSubmission", id, null)
        is NotificationTargetDto.Job -> Triple("Job", id, null)
        is NotificationTargetDto.Member -> Triple("Member", id, null)
        is NotificationTargetDto.Topic -> Triple("Topic", id, null)
        is NotificationTargetDto.Rating -> Triple("Rating", id, null)
        is NotificationTargetDto.RunDay -> Triple("RunDay", id, null)
        NotificationTargetDto.None -> Triple("None", null, null)
    }

internal fun NotificationTargetDto.toDomain(): NotificationTarget =
    when (this) {
        is NotificationTargetDto.Event -> NotificationTarget.Event(EventId(id))
        is NotificationTargetDto.Session -> NotificationTarget.Session(EventId(eventId), SessionId(sessionId))
        is NotificationTargetDto.TalkSubmission -> NotificationTarget.TalkSubmission(TalkSubmissionId(id))
        is NotificationTargetDto.Job -> NotificationTarget.Job(JobId(id))
        is NotificationTargetDto.Member -> NotificationTarget.Member(MemberId(id))
        is NotificationTargetDto.Topic -> NotificationTarget.Topic(TopicId(id))
        is NotificationTargetDto.Rating -> NotificationTarget.Rating(EventId(id))
        is NotificationTargetDto.RunDay -> NotificationTarget.RunDay(EventId(id))
        NotificationTargetDto.None -> NotificationTarget.None
    }

internal fun NotificationSettingsDto.toDomain(): NotificationSettingsDomain = NotificationSettingsDomain(meetupReminders = meetupReminders, events = events, rsvps = rsvps, savedSessions = savedSessions)

internal fun NotificationSettingsDomain.toDto(): NotificationSettingsDto = NotificationSettingsDto(meetupReminders = meetupReminders, events = events, rsvps = rsvps, savedSessions = savedSessions)

internal fun NotificationTypeDto.toDomain(): NotificationType =
    when (this) {
        NotificationTypeDto.TALK_ACCEPTED -> NotificationType.TalkAccepted
        NotificationTypeDto.MEETUP_REMINDER -> NotificationType.MeetupReminder
        NotificationTypeDto.MENTOR_ASSIGNED -> NotificationType.MentorAssigned
        NotificationTypeDto.RECORDING_AVAILABLE -> NotificationType.RecordingAvailable
        NotificationTypeDto.TRENDING_TOPIC -> NotificationType.TrendingTopic
        NotificationTypeDto.WAITLIST_PROMOTED -> NotificationType.WaitlistPromoted
        NotificationTypeDto.EVENT_CANCELLED -> NotificationType.EventCancelled
        NotificationTypeDto.EVENT_ANNOUNCED -> NotificationType.EventAnnounced
        NotificationTypeDto.EVENT_UPDATE -> NotificationType.EventUpdate
        NotificationTypeDto.RSVP_RECEIVED -> NotificationType.RsvpReceived
        NotificationTypeDto.RATE_MEETUP -> NotificationType.RateMeetup
        NotificationTypeDto.TIME_ALERT -> NotificationType.TimeAlert
        NotificationTypeDto.SAVED_SESSION -> NotificationType.SavedSession
        NotificationTypeDto.CONNECTION_REQUEST -> NotificationType.ConnectionRequest
        NotificationTypeDto.GENERAL -> NotificationType.General
    }

internal fun NotificationCategoryDomain.toStoredTypes(): List<String> = NotificationType.entries.filter { it.category == this }.map { it.name }

// Entity → domain.

/** Maps a stored notification to the domain [Notification]. Throws when the stored target kind is unknown. */
internal fun NotificationEntity.toDomain(): Notification =
    Notification(
        id = NotificationId(id),
        type = NotificationType.valueOf(type),
        title = title,
        body = body,
        createdAt = createdAt,
        isRead = isRead,
        target = toTarget(),
    )

/**
 * Rebuilds the target from its stored columns.
 *
 * @throws IllegalStateException when [NotificationEntity.targetType] is not a known kind.
 */
private fun NotificationEntity.toTarget(): NotificationTarget =
    when (targetType) {
        "Event" -> NotificationTarget.Event(EventId(requireNotNull(targetId)))
        "Session" -> NotificationTarget.Session(EventId(requireNotNull(targetEventId)), SessionId(requireNotNull(targetId)))
        "TalkSubmission" -> NotificationTarget.TalkSubmission(TalkSubmissionId(requireNotNull(targetId)))
        "Job" -> NotificationTarget.Job(JobId(requireNotNull(targetId)))
        "Member" -> NotificationTarget.Member(MemberId(requireNotNull(targetId)))
        "Topic" -> NotificationTarget.Topic(TopicId(requireNotNull(targetId)))
        "Rating" -> NotificationTarget.Rating(EventId(requireNotNull(targetId)))
        "RunDay" -> NotificationTarget.RunDay(EventId(requireNotNull(targetId)))
        "None" -> NotificationTarget.None
        else -> error("Unknown notification target type: $targetType")
    }
