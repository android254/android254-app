package ke.kotlinke.android254.core.testing.fixtures

import ke.kotlinke.android254.core.domain.community.JobPlacement
import ke.kotlinke.android254.core.domain.community.JobStatus
import ke.kotlinke.android254.core.domain.notifications.NotificationTarget
import ke.kotlinke.android254.core.domain.rules.jobStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class CommunityFixturesTest {
    @Test
    fun `the closed job is closed once the reference date has passed`() {
        assertEquals(JobStatus.Closed, jobStatus(Fixtures.closedJob, Instant.parse("2027-01-01T00:00:00Z")))
    }

    @Test
    fun `exactly two jobs are featured, and the jobs mix work modes`() {
        assertEquals(2, Fixtures.jobs.count { it.placement is JobPlacement.Featured })
        assertTrue(
            Fixtures.jobs
                .map { it.workMode }
                .toSet()
                .size >= 2,
        )
    }

    @Test
    fun `the draft talk is missing fields and the submitted panel is complete`() {
        assertTrue(Fixtures.draftTalk.missingFields().isNotEmpty())
        assertTrue(Fixtures.submittedPanel.missingFields().isEmpty())
    }

    @Test
    fun `every notification target refers to a fixture`() {
        val eventIds = Fixtures.events.map { it.id }.toSet()
        val talkIds = Fixtures.talkSubmissions.map { it.id }.toSet()
        val memberIds = Fixtures.members.map { it.id }.toSet()

        Fixtures.notifications.forEach { notification ->
            when (val target = notification.target) {
                is NotificationTarget.Event -> assertTrue(target.id in eventIds)
                is NotificationTarget.TalkSubmission -> assertTrue(target.id in talkIds)
                is NotificationTarget.Member -> assertTrue(target.id in memberIds)
                else -> error("Unexpected target in fixtures: $target")
            }
        }
    }

    @Test
    fun `notifications are newest first and include both read and unread`() {
        val createdAt = Fixtures.notifications.map { it.createdAt }

        assertEquals(createdAt.sortedDescending(), createdAt)
        assertTrue(Fixtures.notifications.count { !it.isRead } >= 2)
        assertTrue(Fixtures.notifications.any { it.isRead })
    }

    @Test
    fun `every connection is with a fixture member`() {
        val memberIds = Fixtures.members.map { it.id }.toSet()

        assertTrue(Fixtures.connections.size >= 2)
        assertTrue(Fixtures.connections.all { it.member.id in memberIds })
    }

    @Test
    fun `the signed-in member's QR payload is in the member codes`() {
        assertEquals(Fixtures.meCode, Fixtures.memberCodes[Fixtures.me.id])
    }

    @Test
    fun `job, talk and notification IDs are unique`() {
        assertEquals(
            Fixtures.jobs.size,
            Fixtures.jobs
                .map { it.id }
                .toSet()
                .size,
        )
        assertEquals(
            Fixtures.talkSubmissions.size,
            Fixtures.talkSubmissions
                .map { it.id }
                .toSet()
                .size,
        )
        assertEquals(
            Fixtures.notifications.size,
            Fixtures.notifications
                .map { it.id }
                .toSet()
                .size,
        )
    }
}
