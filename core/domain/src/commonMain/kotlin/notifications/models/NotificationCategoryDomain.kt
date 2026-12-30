package ke.kotlinke.android254.core.domain.notifications.models

import ke.kotlinke.android254.core.domain.notifications.NotificationType

enum class NotificationCategoryDomain {
    Events,
    Talks,
    Mentorship,
    Content,
    Community,
}

val NotificationType.category: NotificationCategoryDomain
    get() =
        when (this) {
            NotificationType.MeetupReminder,
            NotificationType.WaitlistPromoted,
            NotificationType.EventCancelled,
            NotificationType.EventAnnounced,
            NotificationType.EventUpdate,
            NotificationType.RsvpReceived,
            NotificationType.RateMeetup,
            NotificationType.TimeAlert,
            NotificationType.SavedSession,
            -> NotificationCategoryDomain.Events

            NotificationType.TalkAccepted -> NotificationCategoryDomain.Talks

            NotificationType.MentorAssigned -> NotificationCategoryDomain.Mentorship

            NotificationType.RecordingAvailable -> NotificationCategoryDomain.Content

            NotificationType.TrendingTopic,
            NotificationType.ConnectionRequest,
            NotificationType.General,
            -> NotificationCategoryDomain.Community
        }
