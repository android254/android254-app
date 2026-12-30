package ke.kotlinke.android254.navigation.notifications

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.notifications.NotificationTarget
import ke.kotlinke.android254.feature.events.api.EventDetailKey
import ke.kotlinke.android254.feature.events.api.SessionDetailKey
import ke.kotlinke.android254.feature.jobs.api.JobDetailKey
import ke.kotlinke.android254.feature.organise.api.MeetupAgendaKey
import ke.kotlinke.android254.feature.people.api.MemberProfileKey
import ke.kotlinke.android254.feature.ratings.api.RateMeetupKey
import ke.kotlinke.android254.feature.talks.api.TalkDetailsKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NotificationDestinationsImplTest {
    private val destinations = NotificationDestinationsImpl()

    @Test
    fun `a target opens its own screen`() {
        assertEquals(EventDetailKey("event"), destinations.keyFor(NotificationTarget.Event(EventId("event"))))
        assertEquals(
            SessionDetailKey("session"),
            destinations.keyFor(NotificationTarget.Session(EventId("event"), SessionId("session"))),
        )
        assertEquals(TalkDetailsKey("talk"), destinations.keyFor(NotificationTarget.TalkSubmission(TalkSubmissionId("talk"))))
        assertEquals(JobDetailKey("job"), destinations.keyFor(NotificationTarget.Job(JobId("job"))))
        assertEquals(MemberProfileKey("member"), destinations.keyFor(NotificationTarget.Member(MemberId("member"))))
        assertEquals(RateMeetupKey("event"), destinations.keyFor(NotificationTarget.Rating(EventId("event"))))
        assertEquals(MeetupAgendaKey("event"), destinations.keyFor(NotificationTarget.RunDay(EventId("event"))))
    }

    @Test
    fun `a target with no screen opens nothing`() {
        assertNull(destinations.keyFor(NotificationTarget.Topic(TopicId("kmp"))))
        assertNull(destinations.keyFor(NotificationTarget.None))
    }
}
