package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.map
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.conditions.RsvpScenario
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FakeRsvpRepositoryTest {
    @Test
    fun `rsvp makes the observed RSVP going`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())

            repository.rsvp(Fixtures.openEvent.id)

            assertEquals(RsvpStatus.Going, repository.observeRsvp(Fixtures.openEvent.id).first().status)
        }

    @Test
    fun `cancelRsvp makes the observed RSVP cancelled`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())

            repository.cancelRsvp(Fixtures.meetup.id)

            assertEquals(RsvpStatus.Cancelled, repository.observeRsvp(Fixtures.meetup.id).first().status)
        }

    @Test
    fun `refreshRsvp returns the current server status`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())

            assertEquals(DomainResult.Success(repository.observeRsvp(Fixtures.meetup.id).first()), repository.refreshRsvp(Fixtures.meetup.id))
        }

    @Test
    fun `timeout with success commits going before the delayed response`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(rsvpScenario = ke.kotlinke.android254.core.testing.conditions.RsvpScenario.TimeoutWithSuccess))
            val repository = FakeRsvpRepository(FakeSession(), conditions = conditions)
            val job = backgroundScope.launch { repository.rsvp(Fixtures.openEvent.id) }
            runCurrent()
            testScheduler.advanceTimeBy(10_001)

            assertEquals(RsvpStatus.NotResponded, repository.observeRsvp(Fixtures.openEvent.id).first().status)
            assertEquals(RsvpStatus.Going, repository.refreshRsvp(Fixtures.openEvent.id).let { (it as DomainResult.Success).value.status })
            assertEquals(RsvpStatus.Going, repository.observeRsvp(Fixtures.openEvent.id).first().status)
            job.cancel()
        }

    @Test
    fun `unresolved status refresh fails without changing the cached RSVP`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(rsvpScenario = RsvpScenario.UnresolvedStatus))
            val repository = FakeRsvpRepository(FakeSession(), conditions = conditions)

            assertEquals(DomainResult.Failure(DomainError.Network), repository.refreshRsvp(Fixtures.meetup.id))
            conditions.set(FakeConditionsState())
            assertEquals(RsvpStatus.Going, repository.observeRsvp(Fixtures.meetup.id).first().status)
        }

    @Test
    fun `rsvp fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession(AuthDomain.Guest))

            assertEquals(
                DomainResult.Failure(DomainError.Unauthorized),
                repository.rsvp(Fixtures.openEvent.id),
            )
        }

    @Test
    fun `rsvp fails with Conflict when the viewer is already going`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())

            assertEquals(
                DomainResult.Failure(DomainError.Conflict(reason = "The viewer has already RSVP'd")),
                repository.rsvp(Fixtures.meetup.id),
            )
        }

    @Test
    fun `rsvp fails with Validation for a cancelled event`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())

            assertEquals(
                DomainResult.Failure(DomainError.Validation(field = null, reason = "The event is cancelled")),
                repository.rsvp(Fixtures.cancelledEvent.id),
            )
        }

    @Test
    fun `cancelled event race reports validation and marks the event as cancelled`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(rsvpScenario = RsvpScenario.CancelledEventRace))
            val repository = FakeRsvpRepository(FakeSession(), conditions = conditions)

            assertEquals(
                DomainResult.Failure(DomainError.Validation(field = null, reason = "The event is cancelled")),
                repository.rsvp(Fixtures.openEvent.id),
            )
            assertEquals(Fixtures.openEvent.id, conditions.state.value.eventCancelledDuringWrite)
        }

    @Test
    fun `rsvp succeeds again after the viewer cancelled`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())
            repository.cancelRsvp(Fixtures.meetup.id)

            repository.rsvp(Fixtures.meetup.id)

            assertEquals(RsvpStatus.Going, repository.observeRsvp(Fixtures.meetup.id).first().status)
        }

    @Test
    fun `observeTicket issues a ticket once the viewer RSVPs to an in-person event`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())

            repository.rsvp(Fixtures.openEvent.id)

            val ticket = (repository.observeTicket(Fixtures.openEvent.id).first() as DomainResult.Success).value
            assertEquals(Fixtures.openEvent.id, ticket.eventId)
            assertEquals(Fixtures.me.displayName, ticket.attendeeName)
            assertTrue(Regex("[A-Z0-9]{6}").matches(ticket.shortCode))
        }

    @Test
    fun `observeTicket emits the ticket for an in-person event the viewer is going to`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())

            assertEquals(DomainResult.Success(Fixtures.meTicket), repository.observeTicket(Fixtures.meetup.id).first())
        }

    @Test
    fun `observeTicket fails with NotFound for an online event after an RSVP`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())

            repository.rsvp(Fixtures.onlineEvent.id)

            assertEquals(
                DomainResult.Failure(DomainError.NotFound),
                repository.observeTicket(Fixtures.onlineEvent.id).first(),
            )
        }

    @Test
    fun `rsvp on a full event joins the waiting list at position 1`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())

            assertEquals(
                DomainResult.Success(RsvpStatus.Waitlisted(position = 1)),
                repository.rsvp(Fixtures.fullEvent.id).map { it.status },
            )
            assertEquals(
                RsvpStatus.Waitlisted(position = 1),
                repository.observeRsvp(Fixtures.fullEvent.id).first().status,
            )
        }

    @Test
    fun `observeTicket fails with NotFound for a full event after joining the waiting list`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())

            repository.rsvp(Fixtures.fullEvent.id)

            assertEquals(
                DomainResult.Failure(DomainError.NotFound),
                repository.observeTicket(Fixtures.fullEvent.id).first(),
            )
        }

    @Test
    fun `rsvp fails with Conflict for a full event when the viewer is already waitlisted`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())
            repository.rsvp(Fixtures.fullEvent.id)

            assertEquals(
                DomainResult.Failure(DomainError.Conflict(reason = "The viewer has already RSVP'd")),
                repository.rsvp(Fixtures.fullEvent.id),
            )
        }

    @Test
    fun `cancelRsvp makes a waitlisted RSVP cancelled`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())
            repository.rsvp(Fixtures.fullEvent.id)

            assertEquals(
                DomainResult.Success(RsvpStatus.Cancelled),
                repository.cancelRsvp(Fixtures.fullEvent.id).map { it.status },
            )
        }

    @Test
    fun `rsvp on an event with seats still gives going and a ticket`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())

            assertEquals(
                DomainResult.Success(RsvpStatus.Going),
                repository.rsvp(Fixtures.openEvent.id).map { it.status },
            )
            assertTrue(repository.observeTicket(Fixtures.openEvent.id).first() is DomainResult.Success)
        }

    @Test
    fun `observeRsvp emits NotResponded and observeTicket fails while a read failure is set`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val repository = FakeRsvpRepository(FakeSession(), conditions = conditions)

            assertEquals(RsvpStatus.NotResponded, repository.observeRsvp(Fixtures.meetup.id).first().status)
            assertEquals(
                DomainResult.Failure(DomainError.Network),
                repository.observeTicket(Fixtures.meetup.id).first(),
            )
        }

    @Test
    fun `rsvp fails with the write failure and leaves the RSVP unchanged`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Forbidden))
            val repository = FakeRsvpRepository(FakeSession(), conditions = conditions)

            assertEquals(DomainResult.Failure(DomainError.Forbidden), repository.rsvp(Fixtures.openEvent.id))
            assertEquals(RsvpStatus.NotResponded, repository.observeRsvp(Fixtures.openEvent.id).first().status)
        }

    @Test
    fun `rsvp fails with Network while offline and leaves the RSVP unchanged`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val repository = FakeRsvpRepository(FakeSession(), conditions = conditions)

            assertEquals(DomainResult.Failure(DomainError.Network), repository.rsvp(Fixtures.openEvent.id))
            assertEquals(RsvpStatus.NotResponded, repository.observeRsvp(Fixtures.openEvent.id).first().status)
        }

    @Test
    fun `waitlist promoted scenario keeps the RSVP waitlisted until a refresh`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(rsvpScenario = RsvpScenario.WaitlistPromoted))
            val repository = FakeRsvpRepository(FakeSession(), conditions = conditions)

            assertEquals(
                DomainResult.Success(RsvpStatus.Waitlisted(position = 1)),
                repository.rsvp(Fixtures.fullEvent.id).map { it.status },
            )
            assertEquals(RsvpStatus.Waitlisted(position = 1), repository.observeRsvp(Fixtures.fullEvent.id).first().status)
        }

    @Test
    fun `refresh after a waitlist promotion returns going, with observed RSVP and ticket going`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(rsvpScenario = RsvpScenario.WaitlistPromoted))
            val repository = FakeRsvpRepository(FakeSession(), conditions = conditions)
            repository.rsvp(Fixtures.fullEvent.id)

            assertEquals(
                DomainResult.Success(RsvpStatus.Going),
                repository.refreshRsvp(Fixtures.fullEvent.id).map { it.status },
            )
            assertEquals(RsvpStatus.Going, repository.observeRsvp(Fixtures.fullEvent.id).first().status)
            val ticket = (repository.observeTicket(Fixtures.fullEvent.id).first() as DomainResult.Success).value
            assertEquals(Fixtures.fullEvent.id, ticket.eventId)
        }

    @Test
    fun `second refresh after a waitlist promotion still returns going`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(rsvpScenario = RsvpScenario.WaitlistPromoted))
            val repository = FakeRsvpRepository(FakeSession(), conditions = conditions)
            repository.rsvp(Fixtures.fullEvent.id)
            repository.refreshRsvp(Fixtures.fullEvent.id)

            assertEquals(
                DomainResult.Success(RsvpStatus.Going),
                repository.refreshRsvp(Fixtures.fullEvent.id).map { it.status },
            )
        }

    @Test
    fun `refresh while offline fails with Network and leaves the RSVP waitlisted`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(rsvpScenario = RsvpScenario.WaitlistPromoted))
            val repository = FakeRsvpRepository(FakeSession(), conditions = conditions)
            repository.rsvp(Fixtures.fullEvent.id)
            conditions.set(FakeConditionsState(rsvpScenario = RsvpScenario.WaitlistPromoted, offline = true))

            assertEquals(DomainResult.Failure(DomainError.Network), repository.refreshRsvp(Fixtures.fullEvent.id))
            assertEquals(RsvpStatus.Waitlisted(position = 1), repository.observeRsvp(Fixtures.fullEvent.id).first().status)
        }
}
