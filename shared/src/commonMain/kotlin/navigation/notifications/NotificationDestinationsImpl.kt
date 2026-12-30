package ke.kotlinke.android254.navigation.notifications

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.domain.notifications.NotificationTarget
import ke.kotlinke.android254.feature.events.api.EventDetailKey
import ke.kotlinke.android254.feature.events.api.SessionDetailKey
import ke.kotlinke.android254.feature.jobs.api.JobDetailKey
import ke.kotlinke.android254.feature.notifications.api.NotificationDestinations
import ke.kotlinke.android254.feature.organise.api.MeetupAgendaKey
import ke.kotlinke.android254.feature.people.api.MemberProfileKey
import ke.kotlinke.android254.feature.ratings.api.RateMeetupKey
import ke.kotlinke.android254.feature.talks.api.TalkDetailsKey

internal class NotificationDestinationsImpl : NotificationDestinations {
    override fun keyFor(target: NotificationTarget): NavKey? =
        when (target) {
            is NotificationTarget.Event -> EventDetailKey(target.id.value)
            is NotificationTarget.Session -> SessionDetailKey(target.sessionId.value)
            is NotificationTarget.TalkSubmission -> TalkDetailsKey(target.id.value)
            is NotificationTarget.Job -> JobDetailKey(target.id.value)
            is NotificationTarget.Member -> MemberProfileKey(target.id.value)
            is NotificationTarget.Rating -> RateMeetupKey(target.eventId.value)
            is NotificationTarget.RunDay -> MeetupAgendaKey(target.eventId.value)
            is NotificationTarget.Topic -> null
            NotificationTarget.None -> null
        }
}
