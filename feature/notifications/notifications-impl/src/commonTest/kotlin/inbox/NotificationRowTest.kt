package ke.kotlinke.android254.feature.notifications.impl.inbox

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class NotificationRowTest {
    private val now = Instant.parse("2027-01-20T09:00:00Z")

    @Test
    fun `just after midnight in Nairobi counts as today`() {
        assertEquals(NotificationGroup.Today, notificationGroup(Instant.parse("2027-01-19T21:00:00Z"), now))
    }

    @Test
    fun `just before midnight in Nairobi counts as earlier this week`() {
        assertEquals(NotificationGroup.EarlierThisWeek, notificationGroup(Instant.parse("2027-01-19T20:59:59Z"), now))
    }

    @Test
    fun `earlier this week covers the six days before today`() {
        assertEquals(NotificationGroup.EarlierThisWeek, notificationGroup(Instant.parse("2027-01-13T21:00:00Z"), now))
        assertEquals(NotificationGroup.Earlier, notificationGroup(Instant.parse("2027-01-13T20:59:59Z"), now))
    }

    @Test
    fun `a time slightly ahead of the phone counts as today`() {
        assertEquals(NotificationGroup.Today, notificationGroup(now + 1.days, now))
        assertEquals(NotificationAge(NotificationAgeUnit.Now), notificationAge(now + 30.seconds, now))
    }

    @Test
    fun `the age uses the largest whole unit`() {
        assertEquals(NotificationAge(NotificationAgeUnit.Now), notificationAge(now - 59.seconds, now))
        assertEquals(NotificationAge(NotificationAgeUnit.Minutes, 1), notificationAge(now - 1.minutes, now))
        assertEquals(NotificationAge(NotificationAgeUnit.Minutes, 59), notificationAge(now - 59.minutes, now))
        assertEquals(NotificationAge(NotificationAgeUnit.Hours, 1), notificationAge(now - 1.hours, now))
        assertEquals(NotificationAge(NotificationAgeUnit.Hours, 23), notificationAge(now - 23.hours, now))
        assertEquals(NotificationAge(NotificationAgeUnit.Days, 1), notificationAge(now - 1.days, now))
        assertEquals(NotificationAge(NotificationAgeUnit.Days, 6), notificationAge(now - 6.days, now))
        assertEquals(NotificationAge(NotificationAgeUnit.Weeks, 1), notificationAge(now - 7.days, now))
        assertEquals(NotificationAge(NotificationAgeUnit.Weeks, 2), notificationAge(now - 20.days, now))
    }
}
