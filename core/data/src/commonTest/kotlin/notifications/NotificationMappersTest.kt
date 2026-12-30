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
import ke.kotlinke.android254.core.local.notifications.NotificationEntity
import ke.kotlinke.android254.core.network.notifications.NotificationDto
import ke.kotlinke.android254.core.network.notifications.NotificationTargetDto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant
import ke.kotlinke.android254.core.network.notifications.NotificationType as NotificationTypeDto

class NotificationMappersTest {
    private val createdAt = Instant.parse("2026-11-02T09:00:00Z")

    @Test
    fun everyTargetTypeRoundTripsThroughTheCache() {
        val cases =
            listOf(
                NotificationTargetDto.Event("evt_2701") to NotificationTarget.Event(EventId("evt_2701")),
                NotificationTargetDto.Session("evt_2701", "ses_01") to
                    NotificationTarget.Session(EventId("evt_2701"), SessionId("ses_01")),
                NotificationTargetDto.TalkSubmission("tsb_01") to NotificationTarget.TalkSubmission(TalkSubmissionId("tsb_01")),
                NotificationTargetDto.Job("job_12") to NotificationTarget.Job(JobId("job_12")),
                NotificationTargetDto.Member("mem_07") to NotificationTarget.Member(MemberId("mem_07")),
                NotificationTargetDto.Topic("top_compose") to NotificationTarget.Topic(TopicId("top_compose")),
                NotificationTargetDto.Rating("evt_2701") to NotificationTarget.Rating(EventId("evt_2701")),
                NotificationTargetDto.RunDay("evt_2701") to NotificationTarget.RunDay(EventId("evt_2701")),
                NotificationTargetDto.None to NotificationTarget.None,
            )

        cases.forEach { (targetDto, expectedTarget) ->
            val domain = dto(target = targetDto).toEntity().toDomain()

            assertEquals(expectedTarget, domain.target)
        }
    }

    @Test
    fun aDtoMapsToItsDomainNotification() {
        val domain = dto(target = NotificationTargetDto.Job("job_12"), isRead = true).toEntity().toDomain()

        assertEquals(
            Notification(
                id = NotificationId("not_01"),
                type = NotificationType.TalkAccepted,
                title = "Title",
                body = "Body",
                createdAt = createdAt,
                isRead = true,
                target = NotificationTarget.Job(JobId("job_12")),
            ),
            domain,
        )
    }

    @Test
    fun everyTypeMapsToItsDomainName() {
        val expected =
            mapOf(
                NotificationTypeDto.TALK_ACCEPTED to NotificationType.TalkAccepted,
                NotificationTypeDto.MEETUP_REMINDER to NotificationType.MeetupReminder,
                NotificationTypeDto.MENTOR_ASSIGNED to NotificationType.MentorAssigned,
                NotificationTypeDto.RECORDING_AVAILABLE to NotificationType.RecordingAvailable,
                NotificationTypeDto.TRENDING_TOPIC to NotificationType.TrendingTopic,
                NotificationTypeDto.WAITLIST_PROMOTED to NotificationType.WaitlistPromoted,
                NotificationTypeDto.EVENT_CANCELLED to NotificationType.EventCancelled,
                NotificationTypeDto.EVENT_ANNOUNCED to NotificationType.EventAnnounced,
                NotificationTypeDto.RSVP_RECEIVED to NotificationType.RsvpReceived,
                NotificationTypeDto.EVENT_UPDATE to NotificationType.EventUpdate,
                NotificationTypeDto.RATE_MEETUP to NotificationType.RateMeetup,
                NotificationTypeDto.TIME_ALERT to NotificationType.TimeAlert,
                NotificationTypeDto.SAVED_SESSION to NotificationType.SavedSession,
                NotificationTypeDto.CONNECTION_REQUEST to NotificationType.ConnectionRequest,
                NotificationTypeDto.GENERAL to NotificationType.General,
            )

        expected.forEach { (dtoType, domainType) ->
            assertEquals(domainType, dto(type = dtoType).toEntity().toDomain().type)
        }
    }

    @Test
    fun anUnknownTargetTypeThrows() {
        val entity = entity(targetType = "Unknown")

        assertFailsWith<IllegalStateException> { entity.toDomain() }
    }

    private fun dto(
        type: NotificationTypeDto = NotificationTypeDto.TALK_ACCEPTED,
        target: NotificationTargetDto = NotificationTargetDto.None,
        isRead: Boolean = false,
    ) = NotificationDto(
        id = "not_01",
        type = type,
        title = "Title",
        body = "Body",
        createdAt = createdAt,
        isRead = isRead,
        target = target,
    )

    private fun entity(targetType: String) =
        NotificationEntity(
            id = "not_01",
            type = "General",
            title = "Title",
            body = "Body",
            createdAt = createdAt,
            isRead = false,
            targetType = targetType,
            targetId = "x",
            targetEventId = null,
        )
}
