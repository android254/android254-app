package ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeCheckInRepository
import ke.kotlinke.android254.core.testing.fakes.FakeEventRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class CheckInScannerViewModelTest {
    private val clock = MutableClock()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the count loads and rises after a check in`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            assertEquals(0, viewModel.state.value.checkedIn)
            assertEquals(Fixtures.meetup.attendees.totalCount, viewModel.state.value.totalAttendees)

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            assertEquals(1, viewModel.state.value.checkedIn)
        }

    @Test
    fun `a count the viewer may not read stays unknown`() =
        runTest {
            val viewModel = viewModel(session = FakeSession(AuthDomain.Guest))
            runCurrent()

            assertNull(viewModel.state.value.checkedIn)
        }

    @Test
    fun `the demo QR gives checked in`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            val result = assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.result)
            assertEquals(Fixtures.meTicket.attendeeName, result.attendeeName)
            assertEquals(Fixtures.meTicket.entryType, result.entryType)
            assertEquals(Instant.parse("2027-01-23T06:15:00Z"), result.checkedInAt)
            assertEquals(false, viewModel.state.value.isChecking)
        }

    @Test
    fun `the outcome carries the attendee avatar`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()
            val checkedIn = assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.result)
            viewModel.onEvent(CheckInScannerEvent.ResultDismissed)
            clock.advance(3.seconds)
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()
            val already = assertIs<CheckInOutcome.AlreadyCheckedIn>(viewModel.state.value.result)

            assertEquals(Fixtures.me.avatarUrl, checkedIn.attendeeAvatarUrl)
            assertEquals(Fixtures.me.avatarUrl, already.attendeeAvatarUrl)
        }

    @Test
    fun `a second scan after dismissing gives already checked in`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.ResultDismissed)
            assertNull(viewModel.state.value.result)
            clock.advance(3.seconds)

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            val result = assertIs<CheckInOutcome.AlreadyCheckedIn>(viewModel.state.value.result)
            assertEquals(Fixtures.meTicket.attendeeName, result.attendeeName)
        }

    @Test
    fun `an unknown payload gives not on the list`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.QrScanned("kke254:ticket:unknown-ZZ99ZZ"))
            runCurrent()

            assertIs<CheckInOutcome.NotOnList>(viewModel.state.value.result)
        }

    @Test
    fun `a scan while a result is showing changes nothing`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()
            val showing = viewModel.state.value

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.brianTicket.qrPayload))
            runCurrent()

            assertEquals(showing, viewModel.state.value)
        }

    @Test
    fun `a failed check in shows a failure and a dismiss lets the next scan through`() =
        runTest {
            val viewModel = viewModel(session = FakeSession(AuthDomain.Guest))
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            assertTrue(viewModel.state.value.checkInFailed)
            assertNull(viewModel.state.value.result)
            assertFalse(viewModel.state.value.isChecking)

            viewModel.onEvent(CheckInScannerEvent.FailureDismissed)
            assertFalse(viewModel.state.value.checkInFailed)
        }

    @Test
    fun `a ticket still in view after the result is dismissed is not read again`() =
        runTest {
            val viewModel = viewModel()
            scanAndDismiss(viewModel, Fixtures.meTicket.qrPayload)

            repeat(4) {
                clock.advance(2.seconds)
                viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
                runCurrent()

                assertNull(viewModel.state.value.result)
            }

            clock.advance(3.seconds)
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            assertIs<CheckInOutcome.AlreadyCheckedIn>(viewModel.state.value.result)
        }

    @Test
    fun `a different ticket is accepted as soon as the result is dismissed`() =
        runTest {
            val viewModel = viewModel()
            scanAndDismiss(viewModel, Fixtures.meTicket.qrPayload)

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.brianTicket.qrPayload))
            runCurrent()

            val result = assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.result)
            assertEquals(Fixtures.brianTicket.attendeeName, result.attendeeName)
        }

    @Test
    fun `a ticket that is not on the list is not read again while in view`() =
        runTest {
            val viewModel = viewModel()
            scanAndDismiss(viewModel, "kke254:ticket:unknown-ZZ99ZZ")

            clock.advance(2.seconds)
            viewModel.onEvent(CheckInScannerEvent.QrScanned("kke254:ticket:unknown-ZZ99ZZ"))
            runCurrent()

            assertNull(viewModel.state.value.result)
        }

    @Test
    fun `a ticket whose check in failed can be scanned again at once`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Network))
            val viewModel = viewModel(checkInConditions = conditions)
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()
            assertTrue(viewModel.state.value.checkInFailed)

            viewModel.onEvent(CheckInScannerEvent.FailureDismissed)
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            assertTrue(viewModel.state.value.checkInFailed)
        }

    @Test
    fun `an event that fails to load says the count failed, and a retry loads it`() =
        runTest {
            var attempts = 0
            val events = FakeEventRepository()
            val viewModel =
                viewModel(
                    eventRepository =
                        eventRepository {
                            if (attempts++ == 0) {
                                flowOf(DomainResult.Failure(DomainError.Network))
                            } else {
                                events.observeEvent(it)
                            }
                        },
                )
            runCurrent()
            assertTrue(viewModel.state.value.countFailed)
            assertNull(viewModel.state.value.totalAttendees)

            viewModel.onEvent(CheckInScannerEvent.CountRetried)
            runCurrent()

            assertFalse(viewModel.state.value.countFailed)
            assertEquals(Fixtures.meetup.attendees.totalCount, viewModel.state.value.totalAttendees)
        }

    @Test
    fun `a summary that fails to load says the count failed`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val viewModel = viewModel(checkInConditions = conditions)
            runCurrent()

            assertTrue(viewModel.state.value.countFailed)
            assertNull(viewModel.state.value.checkedIn)
        }

    @Test
    fun `an event flow that throws says the count failed`() =
        runTest {
            val viewModel = viewModel(eventRepository = eventRepository { flow { error("boom") } })
            runCurrent()

            assertTrue(viewModel.state.value.countFailed)
        }

    @Test
    fun `a count already shown is kept when a later read fails`() =
        runTest {
            val events = MutableStateFlow<DomainResult<Event>>(DomainResult.Success(Fixtures.meetup))
            val viewModel = viewModel(eventRepository = eventRepository { events })
            runCurrent()

            events.value = DomainResult.Failure(DomainError.Network)
            runCurrent()

            assertFalse(viewModel.state.value.countFailed)
            assertEquals(Fixtures.meetup.attendees.totalCount, viewModel.state.value.totalAttendees)
        }

    private fun TestScope.scanAndDismiss(
        viewModel: CheckInScannerViewModel,
        payload: String,
    ) {
        runCurrent()
        viewModel.onEvent(CheckInScannerEvent.QrScanned(payload))
        runCurrent()
        viewModel.onEvent(CheckInScannerEvent.ResultDismissed)
    }

    private fun eventRepository(observe: (EventId) -> Flow<DomainResult<Event>>): EventRepository =
        object : EventRepository by FakeEventRepository() {
            override fun observeEvent(id: EventId): Flow<DomainResult<Event>> = observe(id)
        }

    private fun viewModel(
        session: FakeSession = FakeSession(),
        eventRepository: EventRepository = FakeEventRepository(),
        checkInConditions: FakeConditions = FakeConditions(),
    ): CheckInScannerViewModel =
        CheckInScannerViewModel(
            eventId = Fixtures.meetup.id,
            eventRepository = eventRepository,
            checkInRepository = FakeCheckInRepository(session = session, conditions = checkInConditions),
            clock = clock,
        )

    private class MutableClock : Clock {
        private var current = Instant.parse("2027-01-23T06:00:00Z")

        override fun now(): Instant = current

        fun advance(duration: Duration) {
            current += duration
        }
    }
}
